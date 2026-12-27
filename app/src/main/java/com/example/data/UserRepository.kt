package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import org.json.JSONObject
import org.json.JSONArray
import com.google.firebase.firestore.DocumentSnapshot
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

    private fun isActiveSignedInUser(uid: String): Boolean =
        uid != LOCAL && uid.isNotBlank() && runCatching { Firebase.auth.currentUser?.uid == uid }.getOrDefault(false)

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
        if (isActiveSignedInUser(uid)) {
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
        if (isActiveSignedInUser(uid)) {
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
        if (isActiveSignedInUser(uid)) {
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

    /** Builds an instant local-first profile seeded from FirebaseAuth user — NEVER hangs! */
    fun buildLocalSeedProfile(user: FirebaseUser): UserProfile = hydrateMeta(
        user.uid,
        UserProfile(
            userId = user.uid,
            displayName = user.displayName?.trim()?.take(100)?.ifBlank { null } ?: "Learner",
            email = user.email.orEmpty().take(200),
            isGuest = user.isAnonymous
        )
    )

    fun loadCachedOrSeedProfile(uid: String, user: FirebaseUser?): UserProfile =
        loadCachedProfile(uid) ?: if (user != null) {
            buildLocalSeedProfile(user).also { saveCachedProfile(uid, it, dirty = false) }
        } else {
            hydrateMeta(uid, UserProfile(userId = uid))
        }

    suspend fun erase(uid: String) {
        runCatching { doc(uid).delete().await() }
        runCatching { prefsDoc(uid).delete().await() }
        prefs.edit().remove("profile_$uid").remove("dirty_$uid").apply()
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

    fun observe(uid: String): Flow<ProfileEvent> = when {
        uid == LOCAL -> flowOf(ProfileEvent.Loaded(localProfile()))
        !isActiveSignedInUser(uid) -> flowOf(ProfileEvent.Failed("Please sign in with Google to open your journal."))
        else -> callbackFlow {
            var latestProfile: UserProfile? = null
            val registration = doc(uid).addSnapshotListener(com.google.firebase.firestore.MetadataChanges.INCLUDE) { snapshot, error ->
                when {
                    error != null -> {
                        if (isActiveSignedInUser(uid)) {
                            trySend(ProfileEvent.Failed(error.localizedMessage ?: "Could not load your profile."))
                        }
                    }
                    snapshot != null && snapshot.exists() -> {
                        val p = hydrateMeta(
                            uid,
                            fromMap(uid, snapshot.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).orEmpty())
                        )
                        latestProfile = p
                        trySend(ProfileEvent.Loaded(p))
                    }
                    snapshot != null && !snapshot.metadata.isFromCache -> trySend(ProfileEvent.Missing)
                }
            }
            // Bidirectional offline-first sync for preferences/v1 (missing doc never blocks journal load)
            val prefsReg = prefsDoc(uid).addSnapshotListener(com.google.firebase.firestore.MetadataChanges.INCLUDE) { snapshot, _ ->
                if (snapshot != null && snapshot.exists()) {
                    val data = snapshot.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).orEmpty()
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
    }

    suspend fun create(user: FirebaseUser): UserProfile {
        val localSeed = loadCachedOrSeedProfile(user.uid, user)
        val data = toMap(localSeed).toMutableMap()
        // Firestore rules require daily.size() == 0 on initial create
        data["daily"] = emptyMap<String, Int>()
        data["createdAt"] = FieldValue.serverTimestamp()
        data["updatedAt"] = FieldValue.serverTimestamp()
        return runCatching {
            val existing = doc(user.uid).get().await()
            if (existing.exists()) {
                val remote = hydrateMeta(user.uid, fromMap(user.uid, existing.data.orEmpty()))
                saveCachedProfile(user.uid, remote, dirty = false)
                remote
            } else {
                doc(user.uid).set(data).await()
                saveCachedProfile(user.uid, localSeed, dirty = false)
                localSeed
            }
        }.getOrElse {
            // Never block Google sign-in behind a slow or unreachable Firestore DB!
            saveCachedProfile(user.uid, localSeed, dirty = true)
            localSeed
        }
    }

    /** Writes locally immediately (per-uid cache) and syncs to Firestore in the background. */
    fun save(profile: UserProfile, onFailure: () -> Unit) {
        val data = toMap(profile).toMutableMap()
        if (profile.userId == LOCAL) {
            saveMeta(LOCAL, profile.gender, profile.nickname, profile.age, profile.phoneNumber)
            prefs.edit().putString("profile", JSONObject(data).toString()).apply()
            return
        }
        saveMeta(profile.userId, profile.gender, profile.nickname, profile.age, profile.phoneNumber)
        saveCachedProfile(profile.userId, profile, dirty = true)
        if (!isActiveSignedInUser(profile.userId)) return
        data.remove("userId")
        data["updatedAt"] = FieldValue.serverTimestamp()
        doc(profile.userId).update(data)
            .addOnSuccessListener { prefs.edit().putBoolean("dirty_${profile.userId}", false).apply() }
            .addOnFailureListener {
                // If doc doesn't exist yet on Firestore (fresh Google signup), try rules-compliant create
                val createData = toMap(profile).toMutableMap().apply {
                    this["daily"] = emptyMap<String, Int>()
                    this["createdAt"] = FieldValue.serverTimestamp()
                    this["updatedAt"] = FieldValue.serverTimestamp()
                }
                doc(profile.userId).set(createData)
                    .addOnSuccessListener { prefs.edit().putBoolean("dirty_${profile.userId}", false).apply() }
                    .addOnFailureListener { onFailure() }
            }
    }

    companion object {
        const val LOCAL = "local-only-guest"
        fun toMap(p: UserProfile): Map<String, Any> = mapOf(
            "userId" to p.userId,
            "displayName" to p.displayName,
            "email" to p.email,
            "isGuest" to p.isGuest,
            // Existing deployed firestore.rules bounds avatarId to 1..16; full 1..64 portrait lives in SpeakXStore.
            "avatarId" to (((p.avatarId - 1).coerceAtLeast(0)) % 16) + 1,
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
