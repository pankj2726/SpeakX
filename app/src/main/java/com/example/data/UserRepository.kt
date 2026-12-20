package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import org.json.JSONObject
import org.json.JSONArray
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Firestore access for the one document SpeakX keeps per learner: `users/{uid}/journals/v1`.
 * Firestore's offline cache makes reads and writes work without a connection.
 */
class UserRepository(context: Context) {

    private val prefs = context.getSharedPreferences("journal_v1", Context.MODE_PRIVATE)
    private val db by lazy {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }

    fun localProfile(): UserProfile {
        val raw = prefs.getString("profile", null) ?: return UserProfile(userId = LOCAL)
        return runCatching { fromMap(LOCAL, unpack(JSONObject(raw)) as Map<*, *>) }
            .getOrDefault(UserProfile(userId = LOCAL))
    }

    private fun unpack(value: Any): Any = when (value) {
        is JSONObject -> value.keys().asSequence().associateWith { unpack(value.get(it)) }
        is JSONArray -> List(value.length()) { unpack(value.get(it)) }
        else -> value
    }

    suspend fun erase(uid: String) {
        doc(uid).delete().await()
    }

    fun clearLocal() = prefs.edit().remove("profile").apply()

    private fun doc(uid: String) = db.collection("users").document(uid).collection("journals").document("v1")

    sealed interface ProfileEvent {
        data class Loaded(val profile: UserProfile) : ProfileEvent
        data object Missing : ProfileEvent
        data class Failed(val message: String) : ProfileEvent
    }

    fun observe(uid: String): Flow<ProfileEvent> = if (uid == LOCAL) flowOf(ProfileEvent.Loaded(localProfile())) else callbackFlow {
        val registration = doc(uid).addSnapshotListener(com.google.firebase.firestore.MetadataChanges.INCLUDE) { snapshot, error ->
            when {
                error != null -> trySend(ProfileEvent.Failed(error.localizedMessage ?: "Could not load your profile."))
                snapshot != null && snapshot.exists() -> trySend(ProfileEvent.Loaded(fromMap(uid, snapshot.data.orEmpty())))
                snapshot != null && !snapshot.metadata.isFromCache -> trySend(ProfileEvent.Missing)
            }
        }
        awaitClose { registration.remove() }
    }

    suspend fun create(user: FirebaseUser): UserProfile {
        val profile = UserProfile(
            userId = user.uid,
            displayName = user.displayName?.trim()?.take(100)?.ifBlank { null } ?: "Learner",
            email = user.email.orEmpty().take(200),
            isGuest = user.isAnonymous
        )
        val data = toMap(profile).toMutableMap()
        data["createdAt"] = FieldValue.serverTimestamp()
        data["updatedAt"] = FieldValue.serverTimestamp()
        // A retry or a second device must never overwrite a journal that already exists.
        return db.runTransaction { tx ->
            val target = doc(user.uid)
            val current = tx.get(target)
            if (current.exists()) fromMap(user.uid, current.data.orEmpty())
            else {
                tx.set(target, data)
                profile
            }
        }.await()
    }

    /** Writes every mutable field. `createdAt` and `userId` are never changed after creation. */
    fun save(profile: UserProfile, onFailure: () -> Unit) {
        if (profile.userId == LOCAL) {
            prefs.edit().putString("profile", JSONObject(toMap(profile)).toString()).apply()
            return
        }
        val data = toMap(profile).toMutableMap()
        data.remove("userId")
        data["updatedAt"] = FieldValue.serverTimestamp()
        // Not awaited on purpose: Firestore applies the write locally at once and syncs later.
        doc(profile.userId).update(data).addOnFailureListener { onFailure() }
    }

    companion object {
        const val LOCAL = "local-only-guest"
        fun toMap(p: UserProfile): Map<String, Any> = mapOf(
            "userId" to p.userId,
            "displayName" to p.displayName,
            "email" to p.email,
            "isGuest" to p.isGuest,
            "avatarId" to p.avatarId,
            "anchorLanguage" to p.anchorLanguage.name,
            "goals" to p.goals.map { it.name },
            "dailyMinutes" to p.dailyMinutes,
            "cefrLevel" to p.cefrLevel,
            "onboardingCompleted" to p.onboardingCompleted,
            "streakDays" to p.streakDays,
            "lastActiveDate" to p.lastActiveDate,
            "totalSeconds" to p.totalSeconds,
            "totalSessions" to p.totalSessions,
            "daily" to p.daily,
            "skills" to mapOf(
                "speaking" to p.speaking,
                "grammar" to p.grammar,
                "vocabulary" to p.vocabulary
            ),
            "weekKey" to p.weekKey,
            "weekStartScore" to p.weekStartScore,
            "completedLessons" to p.completedLessons,
            "slowSpeech" to p.slowSpeech,
            "reducedMotion" to p.reducedMotion
        )

        private fun Any?.asInt(default: Int = 0): Int = (this as? Number)?.toInt() ?: default

        fun fromMap(uid: String, s: Map<*, *>): UserProfile {
            val skills = s.get("skills") as? Map<*, *> ?: emptyMap<String, Any>()
            val daily = (s.get("daily") as? Map<*, *>).orEmpty()
                .mapNotNull { (k, v) -> (k as? String)?.let { it to v.asInt() } }
                .toMap()
            return UserProfile(
                userId = uid,
                displayName = (s["displayName"] as? String)?.ifBlank { null } ?: "Learner",
                email = (s["email"] as? String).orEmpty(),
                isGuest = (s["isGuest"] as? Boolean) ?: true,
                avatarId = s.get("avatarId").asInt(4).coerceIn(1, AvatarCount),
                anchorLanguage = AnchorLanguage.parse((s["anchorLanguage"] as? String)),
                goals = (s.get("goals") as? List<*>).orEmpty().mapNotNull { Goal.parse(it as? String) }.toSet(),
                dailyMinutes = s.get("dailyMinutes").asInt(15).coerceIn(5, 120),
                cefrLevel = (s["cefrLevel"] as? String)?.takeIf { it in CefrLevels } ?: "A1",
                onboardingCompleted = (s["onboardingCompleted"] as? Boolean) ?: false,
                streakDays = s.get("streakDays").asInt(),
                lastActiveDate = (s["lastActiveDate"] as? String).orEmpty(),
                totalSeconds = s.get("totalSeconds").asInt(),
                totalSessions = s.get("totalSessions").asInt(),
                daily = daily,
                speaking = skills["speaking"].asInt().coerceIn(0, 100),
                grammar = skills["grammar"].asInt().coerceIn(0, 100),
                vocabulary = skills["vocabulary"].asInt().coerceIn(0, 100),
                weekKey = (s["weekKey"] as? String).orEmpty(),
                weekStartScore = s.get("weekStartScore").asInt().coerceIn(0, 100),
                completedLessons = (s.get("completedLessons") as? List<*>).orEmpty().filterIsInstance<String>(),
                slowSpeech = (s["slowSpeech"] as? Boolean) ?: false,
                reducedMotion = (s["reducedMotion"] as? Boolean) ?: false,
                createdAtMs = (s.get("createdAt") as? Timestamp)?.toDate()?.time ?: 0L
            )
        }
    }
}
