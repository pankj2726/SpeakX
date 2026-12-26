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
    private val metaPrefs = context.getSharedPreferences("journal_v1_meta", Context.MODE_PRIVATE)
    private val libraryPrefs = context.getSharedPreferences("journal_v1_library", Context.MODE_PRIVATE)
    private val db by lazy {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }

    fun loadGender(uid: String): UserGender =
        UserGender.parse(metaPrefs.getString("gender_$uid", null))

    fun loadNickname(uid: String): String =
        metaPrefs.getString("nickname_$uid", null).orEmpty()

    fun loadAge(uid: String): Int =
        metaPrefs.getInt("age_$uid", 0)

    fun loadPhone(uid: String): String =
        metaPrefs.getString("phone_$uid", null).orEmpty()

    fun saveMeta(
        uid: String,
        gender: UserGender? = null,
        nickname: String? = null,
        age: Int? = null,
        phoneNumber: String? = null,
        onFailure: (() -> Unit)? = null
    ) {
        val cleanNick = nickname?.trim()?.take(60)
        val cleanAge = age?.coerceIn(0, 120)
        val cleanPhone = phoneNumber?.trim()?.take(24)
        val editor = metaPrefs.edit()
        if (gender != null) editor.putString("gender_$uid", gender.name)
        if (cleanNick != null) editor.putString("nickname_$uid", cleanNick)
        if (cleanAge != null) editor.putInt("age_$uid", cleanAge)
        if (cleanPhone != null) editor.putString("phone_$uid", cleanPhone)
        editor.apply()
        if (uid != LOCAL) {
            runCatching {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "gender" to (gender ?: loadGender(uid)).name,
                    "nickname" to (cleanNick ?: loadNickname(uid)).trim().take(60),
                    "age" to (cleanAge ?: loadAge(uid)).coerceIn(0, 120),
                    "phoneNumber" to (cleanPhone ?: loadPhone(uid)).trim().take(24),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("users").document(uid)
                    .collection("preferences").document("v1")
                    .set(payload)
                    .addOnFailureListener { onFailure?.invoke() }
            }.onFailure { onFailure?.invoke() }
        }
    }

    fun saveGender(uid: String, gender: UserGender) = saveMeta(uid, gender = gender)

    fun loadSavedWords(uid: String): List<SavedWord> {
        val raw = libraryPrefs.getString("words_$uid", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val word = o.optString("word").trim()
                if (word.isEmpty()) return@mapNotNull null
                SavedWord(
                    id = o.optString("id").ifBlank { word.lowercase() },
                    word = word,
                    ipa = o.optString("ipa"),
                    partOfSpeech = o.optString("partOfSpeech"),
                    definition = o.optString("definition"),
                    translation = o.optString("translation"),
                    targetLanguage = o.optString("targetLanguage", "Hindi"),
                    example = o.optString("example"),
                    sourceTitle = o.optString("sourceTitle"),
                    savedAtMs = o.optLong("savedAtMs", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun persistSavedWordsLocal(uid: String, words: List<SavedWord>) {
        val arr = JSONArray()
        words.forEach { w ->
            arr.put(
                JSONObject()
                    .put("id", w.id)
                    .put("word", w.word)
                    .put("ipa", w.ipa)
                    .put("partOfSpeech", w.partOfSpeech)
                    .put("definition", w.definition)
                    .put("translation", w.translation)
                    .put("targetLanguage", w.targetLanguage)
                    .put("example", w.example)
                    .put("sourceTitle", w.sourceTitle)
                    .put("savedAtMs", w.savedAtMs)
            )
        }
        libraryPrefs.edit().putString("words_$uid", arr.toString()).apply()
    }

    fun saveWordToLibrary(uid: String, word: SavedWord): List<SavedWord> {
        val current = loadSavedWords(uid).filterNot { it.id.equals(word.id, ignoreCase = true) }
        val updated = listOf(word) + current
        persistSavedWordsLocal(uid, updated)
        if (uid != LOCAL) {
            runCatching {
                db.collection("users").document(uid)
                    .collection("library").document(word.id)
                    .set(
                        mapOf(
                            "userId" to uid,
                            "word" to word.word,
                            "ipa" to word.ipa,
                            "partOfSpeech" to word.partOfSpeech,
                            "definition" to word.definition,
                            "translation" to word.translation,
                            "targetLanguage" to word.targetLanguage,
                            "example" to word.example,
                            "sourceTitle" to word.sourceTitle,
                            "savedAtMs" to word.savedAtMs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
            }
        }
        return updated
    }

    fun removeWordFromLibrary(uid: String, wordId: String): List<SavedWord> {
        val updated = loadSavedWords(uid).filterNot { it.id.equals(wordId, ignoreCase = true) }
        persistSavedWordsLocal(uid, updated)
        if (uid != LOCAL) {
            runCatching {
                db.collection("users").document(uid)
                    .collection("library").document(wordId)
                    .delete()
            }
        }
        return updated
    }

    private fun hydrateMeta(uid: String, base: UserProfile): UserProfile = base.copy(
        gender = loadGender(uid),
        nickname = loadNickname(uid),
        age = loadAge(uid),
        phoneNumber = loadPhone(uid)
    )

    fun localProfile(): UserProfile {
        val raw = prefs.getString("profile", null) ?: return hydrateMeta(LOCAL, UserProfile(userId = LOCAL))
        return runCatching {
            hydrateMeta(LOCAL, fromMap(LOCAL, unpack(JSONObject(raw)) as Map<*, *>))
        }.getOrDefault(hydrateMeta(LOCAL, UserProfile(userId = LOCAL)))
    }

    private fun unpack(value: Any): Any = when (value) {
        is JSONObject -> value.keys().asSequence().associateWith { unpack(value.get(it)) }
        is JSONArray -> List(value.length()) { unpack(value.get(it)) }
        else -> value
    }

    suspend fun erase(uid: String) {
        doc(uid).delete().await()
        runCatching { prefsDoc(uid).delete().await() }
        metaPrefs.edit()
            .remove("gender_$uid")
            .remove("nickname_$uid")
            .remove("age_$uid")
            .remove("phone_$uid")
            .apply()
    }

    fun clearLocal() {
        prefs.edit().remove("profile").apply()
        metaPrefs.edit()
            .remove("gender_$LOCAL")
            .remove("nickname_$LOCAL")
            .remove("age_$LOCAL")
            .remove("phone_$LOCAL")
            .apply()
        libraryPrefs.edit().remove("words_$LOCAL").apply()
    }

    private fun doc(uid: String) = db.collection("users").document(uid).collection("journals").document("v1")
    private fun prefsDoc(uid: String) = db.collection("users").document(uid).collection("preferences").document("v1")

    sealed interface ProfileEvent {
        data class Loaded(val profile: UserProfile) : ProfileEvent
        data object Missing : ProfileEvent
        data class Failed(val message: String) : ProfileEvent
    }

    fun observe(uid: String): Flow<ProfileEvent> = if (uid == LOCAL) flowOf(ProfileEvent.Loaded(localProfile())) else callbackFlow {
        var latestProfile: UserProfile? = null
        val registration = doc(uid).addSnapshotListener(com.google.firebase.firestore.MetadataChanges.INCLUDE) { snapshot, error ->
            when {
                error != null -> trySend(ProfileEvent.Failed(error.localizedMessage ?: "Could not load your profile."))
                snapshot != null && snapshot.exists() -> {
                    val p = hydrateMeta(uid, fromMap(uid, snapshot.data.orEmpty()))
                    latestProfile = p
                    trySend(ProfileEvent.Loaded(p))
                }
                snapshot != null && !snapshot.metadata.isFromCache -> trySend(ProfileEvent.Missing)
            }
        }
        // Bidirectional offline-first sync for preferences/v1 (missing doc never blocks journal load)
        val prefsReg = prefsDoc(uid).addSnapshotListener(com.google.firebase.firestore.MetadataChanges.INCLUDE) { snapshot, _ ->
            if (snapshot != null && snapshot.exists()) {
                val data = snapshot.data.orEmpty()
                val editor = metaPrefs.edit()
                (data["gender"] as? String)?.let { editor.putString("gender_$uid", UserGender.parse(it).name) }
                (data["nickname"] as? String)?.let { editor.putString("nickname_$uid", it.trim().take(60)) }
                (data["age"] as? Number)?.let { editor.putInt("age_$uid", it.toInt().coerceIn(0, 120)) }
                (data["phoneNumber"] as? String)?.let { editor.putString("phone_$uid", it.trim().take(24)) }
                editor.apply()
                latestProfile?.let { trySend(ProfileEvent.Loaded(hydrateMeta(uid, it))) }
            }
        }
        awaitClose {
            registration.remove()
            prefsReg.remove()
        }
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
        val data = toMap(profile).toMutableMap()
        if (profile.userId == LOCAL) {
            saveMeta(LOCAL, profile.gender, profile.nickname, profile.age, profile.phoneNumber)
            prefs.edit().putString("profile", JSONObject(data).toString()).apply()
            return
        }
        saveMeta(profile.userId, profile.gender, profile.nickname, profile.age, profile.phoneNumber)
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
