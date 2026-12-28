package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "UserRepository"

/**
 * Firestore repository for the strict 5-field learner profile at `users/{uid}`:
 *   `name`, `email`, `photoUrl`, `createdAt`, `level` (defaults to `"beginner"` on first sign-in).
 *
 * Nothing else is written to Firestore. All quiz, writing, vocabulary, and practice state stays
 * strictly on-device in SharedPreferences so offline practice continues seamlessly.
 */
class UserRepository(context: Context) {

    private val prefs = context.getSharedPreferences("journal_v1", Context.MODE_PRIVATE)
    private val metaPrefs = context.getSharedPreferences("journal_v1_meta", Context.MODE_PRIVATE)
    private val libraryPrefs = context.getSharedPreferences("journal_v1_library", Context.MODE_PRIVATE)
    private val primaryDbId: String by lazy {
        context.getString(R.string.firestore_database_id).trim()
    }
    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(primaryDbId)
    }

    private fun requireActiveUid(expectedUid: String): String {
        val current = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        check(current != null && current.isNotBlank() && current == expectedUid && expectedUid != LOCAL) {
            "Authentication required for profile access."
        }
        return current
    }

    private fun isActiveSignedInUser(uid: String): Boolean =
        uid != LOCAL && uid.isNotBlank() && runCatching { Firebase.auth.currentUser?.uid == uid }.getOrDefault(false)

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // ---- On-device only learner metadata & vocabulary (never synced to Firestore) ------------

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
        @Suppress("UNUSED_PARAMETER") onFailure: (() -> Unit)? = null
    ) {
        val editor = metaPrefs.edit()
        if (gender != null) editor.putString("gender_$uid", gender.name)
        if (nickname != null) editor.putString("nickname_$uid", nickname.trim().take(60))
        if (age != null) editor.putInt("age_$uid", age.coerceIn(0, 120))
        if (phoneNumber != null) editor.putString("phone_$uid", phoneNumber.trim().take(24))
        editor.apply()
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
        return updated
    }

    fun removeWordFromLibrary(uid: String, wordId: String): List<SavedWord> {
        val updated = loadSavedWords(uid).filterNot { it.id.equals(wordId, ignoreCase = true) }
        persistSavedWordsLocal(uid, updated)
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

    private fun saveCachedProfile(uid: String, profile: UserProfile, dirty: Boolean) {
        val data = toMap(profile).toMutableMap()
        prefs.edit()
            .putString("profile_$uid", JSONObject(data).toString())
            .putBoolean("dirty_$uid", dirty)
            .apply()
    }

    fun loadCachedProfile(uid: String): UserProfile? {
        if (uid == LOCAL) return localProfile()
        val raw = prefs.getString("profile_$uid", null) ?: return null
        return runCatching {
            hydrateMeta(uid, fromMap(uid, unpack(JSONObject(raw)) as Map<*, *>))
        }.getOrNull()
    }

    fun isProfileDirty(uid: String): Boolean = prefs.getBoolean("dirty_$uid", false)

    fun buildLocalSeedProfile(user: FirebaseUser): UserProfile = hydrateMeta(
        user.uid,
        UserProfile(
            userId = user.uid,
            displayName = user.displayName?.trim()?.take(120)?.ifBlank { null } ?: "Learner",
            email = user.email.orEmpty().take(200),
            photoUrl = user.photoUrl?.toString().orEmpty().take(2048),
            isGuest = false,
            cefrLevel = profileLevelToCefr(DEFAULT_LEVEL)
        )
    )

    fun loadCachedOrSeedProfile(uid: String, user: FirebaseUser?): UserProfile =
        loadCachedProfile(uid) ?: if (user != null) {
            buildLocalSeedProfile(user).also { saveCachedProfile(uid, it, dirty = false) }
        } else {
            hydrateMeta(uid, UserProfile(userId = uid))
        }

    suspend fun erase(uid: String) {
        if (isActiveSignedInUser(uid)) {
            try {
                userDoc(requireActiveUid(uid)).delete().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Profile delete failed: ${e.javaClass.simpleName}")
                throw e
            }
        }
        prefs.edit().remove("profile_$uid").remove("dirty_$uid").apply()
        metaPrefs.edit()
            .remove("gender_$uid")
            .remove("nickname_$uid")
            .remove("age_$uid")
            .remove("phone_$uid")
            .apply()
        libraryPrefs.edit().remove("words_$uid").apply()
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

    sealed interface ProfileEvent {
        data class Loaded(val profile: UserProfile) : ProfileEvent
        data object Missing : ProfileEvent
        data class Failed(val message: String) : ProfileEvent
    }

    fun observe(uid: String): Flow<ProfileEvent> = when {
        uid == LOCAL -> flowOf(ProfileEvent.Loaded(localProfile()))
        !isActiveSignedInUser(uid) -> flowOf(ProfileEvent.Failed("Please sign in with Google to use the AI tutor."))
        else -> callbackFlow {
            val registration = userDoc(uid).addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                when {
                    error != null -> {
                        if (isActiveSignedInUser(uid)) {
                            Log.w(TAG, "Profile observe failed: ${error.code}")
                            trySend(ProfileEvent.Failed("Could not load your profile. Check your connection and try again."))
                        }
                    }
                    snapshot != null && snapshot.exists() -> {
                        val merged = mergeCloudIdentity(
                            uid,
                            snapshot.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).orEmpty()
                        )
                        saveCachedProfile(uid, merged, dirty = false)
                        trySend(ProfileEvent.Loaded(merged))
                    }
                    snapshot != null && !snapshot.metadata.isFromCache -> {
                        trySend(ProfileEvent.Missing)
                    }
                }
            }
            awaitClose { registration.remove() }
        }
    }

    private fun mergeCloudIdentity(uid: String, data: Map<String, Any?>): UserProfile {
        val base = loadCachedProfile(uid) ?: hydrateMeta(uid, UserProfile(userId = uid, isGuest = false))
        val name = (data["name"] as? String)?.trim()?.take(120)?.ifBlank { null } ?: base.displayName
        val email = (data["email"] as? String)?.trim()?.take(200) ?: base.email
        val photoUrl = (data["photoUrl"] as? String)?.trim()?.take(2048) ?: base.photoUrl
        val level = (data["level"] as? String)?.trim()?.takeIf { it in VALID_LEVELS } ?: DEFAULT_LEVEL
        val createdAtMs = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: base.createdAtMs
        return base.copy(
            userId = uid,
            displayName = name,
            email = email,
            photoUrl = photoUrl,
            isGuest = false,
            cefrLevel = profileLevelToCefr(level),
            createdAtMs = createdAtMs
        )
    }

    private fun strictCreatePayload(user: FirebaseUser): Map<String, Any> = mapOf(
        "name" to (user.displayName?.trim()?.take(120)?.ifBlank { null } ?: "Learner"),
        "email" to user.email.orEmpty().trim().take(200),
        "photoUrl" to user.photoUrl?.toString().orEmpty().trim().take(2048),
        "createdAt" to FieldValue.serverTimestamp(),
        "level" to DEFAULT_LEVEL
    )

    private fun strictUpdatePayload(profile: UserProfile, existingCreatedAt: Timestamp): Map<String, Any> = mapOf(
        "name" to profile.displayName.trim().take(120).ifBlank { "Learner" },
        "email" to profile.email.trim().take(200),
        "photoUrl" to profile.photoUrl.trim().take(2048),
        "createdAt" to existingCreatedAt,
        "level" to cefrToProfileLevel(profile.cefrLevel)
    )

    /** Creates the strict 5-field `users/{uid}` document on first sign-in if it does not exist yet. */
    suspend fun create(user: FirebaseUser): UserProfile {
        requireActiveUid(user.uid)
        val localSeed = loadCachedOrSeedProfile(user.uid, user)
        return try {
            val existing = userDoc(user.uid).get().await()
            if (existing.exists()) {
                val merged = mergeCloudIdentity(user.uid, existing.data.orEmpty())
                saveCachedProfile(user.uid, merged, dirty = false)
                merged
            } else {
                val payload = strictCreatePayload(user)
                userDoc(user.uid).set(payload).await()
                val created = localSeed.copy(
                    displayName = payload["name"] as String,
                    email = payload["email"] as String,
                    photoUrl = payload["photoUrl"] as String,
                    isGuest = false,
                    cefrLevel = profileLevelToCefr(DEFAULT_LEVEL)
                )
                saveCachedProfile(user.uid, created, dirty = false)
                created
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Profile create failed: ${e.javaClass.simpleName}")
            saveCachedProfile(user.uid, localSeed, dirty = true)
            localSeed
        }
    }

    /**
     * Always persists full practice state locally. When signed in, updates strictly the allowed
     * 5-field `users/{uid}` document (preserving `createdAt`) without sending any extra fields.
     */
    fun save(profile: UserProfile, onFailure: () -> Unit) {
        val data = toMap(profile).toMutableMap()
        if (profile.userId == LOCAL) {
            saveMeta(LOCAL, profile.gender, profile.nickname, profile.age, profile.phoneNumber)
            prefs.edit().putString("profile", JSONObject(data).toString()).apply()
            return
        }
        val previous = loadCachedProfile(profile.userId)
        saveMeta(profile.userId, profile.gender, profile.nickname, profile.age, profile.phoneNumber)
        val identityChanged = previous == null ||
            previous.displayName != profile.displayName ||
            previous.email != profile.email ||
            previous.photoUrl != profile.photoUrl ||
            cefrToProfileLevel(previous.cefrLevel) != cefrToProfileLevel(profile.cefrLevel)
        saveCachedProfile(profile.userId, profile, dirty = identityChanged)
        if (!identityChanged || !isActiveSignedInUser(profile.userId)) return

        val docRef = userDoc(profile.userId)
        docRef.get()
            .addOnSuccessListener { snap ->
                if (!isActiveSignedInUser(profile.userId)) return@addOnSuccessListener
                val createdAt = snap.getTimestamp("createdAt")
                if (snap.exists() && createdAt != null) {
                    docRef.set(strictUpdatePayload(profile, createdAt))
                        .addOnSuccessListener {
                            prefs.edit().putBoolean("dirty_${profile.userId}", false).apply()
                        }
                        .addOnFailureListener { e ->
                            Log.w(TAG, "Profile update failed: ${e.javaClass.simpleName}")
                            onFailure()
                        }
                } else {
                    val user = runCatching { Firebase.auth.currentUser }.getOrNull() ?: return@addOnSuccessListener
                    if (user.uid != profile.userId) return@addOnSuccessListener
                    docRef.set(strictCreatePayload(user))
                        .addOnSuccessListener {
                            prefs.edit().putBoolean("dirty_${profile.userId}", false).apply()
                        }
                        .addOnFailureListener { e ->
                            Log.w(TAG, "Profile create-on-save failed: ${e.javaClass.simpleName}")
                            onFailure()
                        }
                }
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "Profile fetch before save failed: ${e.javaClass.simpleName}")
                onFailure()
            }
    }

    companion object {
        const val LOCAL = "local-only-guest"
        const val DEFAULT_LEVEL = "beginner"
        val VALID_LEVELS = setOf("beginner", "elementary", "intermediate", "upper_intermediate", "advanced")

        fun cefrToProfileLevel(cefr: String): String = when (cefr.uppercase()) {
            "A1" -> "beginner"
            "A2" -> "elementary"
            "B1" -> "intermediate"
            "B2" -> "upper_intermediate"
            "C1", "C2" -> "advanced"
            else -> DEFAULT_LEVEL
        }

        fun profileLevelToCefr(level: String): String = when (level.lowercase()) {
            "beginner" -> "A1"
            "elementary" -> "A2"
            "intermediate" -> "B1"
            "upper_intermediate" -> "B2"
            "advanced" -> "C1"
            else -> "A1"
        }

        fun toMap(p: UserProfile): Map<String, Any> = mapOf(
            "userId" to p.userId,
            "displayName" to p.displayName,
            "email" to p.email,
            "photoUrl" to p.photoUrl,
            "isGuest" to p.isGuest,
            "avatarId" to p.avatarId.coerceIn(1, AvatarCount),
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
            "reducedMotion" to p.reducedMotion,
            "createdAtMs" to p.createdAtMs
        )

        private fun Any?.asInt(default: Int = 0): Int = (this as? Number)?.toInt() ?: default

        fun fromMap(uid: String, s: Map<*, *>): UserProfile {
            val skills = s["skills"] as? Map<*, *> ?: emptyMap<String, Any>()
            val daily = (s["daily"] as? Map<*, *>).orEmpty()
                .mapNotNull { (k, v) -> (k as? String)?.let { it to v.asInt() } }
                .toMap()
            return UserProfile(
                userId = uid,
                displayName = (s["displayName"] as? String)?.ifBlank { null } ?: "Learner",
                email = (s["email"] as? String).orEmpty(),
                photoUrl = (s["photoUrl"] as? String).orEmpty(),
                isGuest = (s["isGuest"] as? Boolean) ?: (uid == LOCAL),
                avatarId = s["avatarId"].asInt(4).coerceIn(1, AvatarCount),
                anchorLanguage = AnchorLanguage.parse(s["anchorLanguage"] as? String),
                goals = (s["goals"] as? List<*>).orEmpty().mapNotNull { Goal.parse(it as? String) }.toSet(),
                dailyMinutes = s["dailyMinutes"].asInt(15).coerceIn(5, 120),
                cefrLevel = (s["cefrLevel"] as? String)?.takeIf { it in CefrLevels } ?: "A1",
                onboardingCompleted = (s["onboardingCompleted"] as? Boolean) ?: false,
                streakDays = s["streakDays"].asInt(),
                lastActiveDate = (s["lastActiveDate"] as? String).orEmpty(),
                totalSeconds = s["totalSeconds"].asInt(),
                totalSessions = s["totalSessions"].asInt(),
                daily = daily,
                speaking = skills["speaking"].asInt().coerceIn(0, 100),
                grammar = skills["grammar"].asInt().coerceIn(0, 100),
                vocabulary = skills["vocabulary"].asInt().coerceIn(0, 100),
                weekKey = (s["weekKey"] as? String).orEmpty(),
                weekStartScore = s["weekStartScore"].asInt().coerceIn(0, 100),
                completedLessons = (s["completedLessons"] as? List<*>).orEmpty().filterIsInstance<String>(),
                slowSpeech = (s["slowSpeech"] as? Boolean) ?: false,
                reducedMotion = (s["reducedMotion"] as? Boolean) ?: false,
                createdAtMs = (s["createdAt"] as? Timestamp)?.toDate()?.time
                    ?: (s["createdAtMs"] as? Number)?.toLong() ?: 0L
            )
        }
    }
}
