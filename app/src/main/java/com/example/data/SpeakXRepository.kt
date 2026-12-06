package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CefrLevel
import com.example.model.ChapterProgressRecord
import com.example.model.DailyTaskItem
import com.example.model.DailyTaskSet
import com.example.model.FeedbackReport
import com.example.model.LiveChatTurn
import com.example.model.SavedWordItem
import com.example.model.SkillProgress
import com.example.model.SrsQuality
import com.example.model.SrsReviewCard
import com.example.model.TutorSession
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class SpeakXRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun todayDateKey(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date())
    }

    private fun yesterdayDateKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(cal.time)
    }

    fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeProgress(): Flow<List<SkillProgress>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/progress"
        emitAll(
            db.collection("users").document(uid).collection("progress")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SkillProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTodayTasks(dateKey: String = todayDateKey()): Flow<DailyTaskSet?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/dailyTasks/$dateKey"
        emitAll(
            db.collection("users").document(uid).collection("dailyTasks").document(dateKey)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(DailyTaskSet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeSessions(): Flow<List<TutorSession>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/sessions"
        emitAll(
            db.collection("users").document(uid).collection("sessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TutorSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFeedbackReports(): Flow<List<FeedbackReport>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/feedback"
        emitAll(
            db.collection("users").document(uid).collection("feedback")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FeedbackReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfileExists(): Result<UserProfile> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("User must be signed in with Google.")
            val uid = user.uid
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(userId = uid)
                return Result.success(existing)
            }
            val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Learner").take(100)
            val safeEmail = (user.email ?: "").take(200)
            val payload = mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "email" to safeEmail,
                "cefrLevel" to CefrLevel.B1.name,
                "goal" to "JOB",
                "dailyMinutes" to 15,
                "totalXp" to 0,
                "streakDays" to 1,
                "lastActiveDate" to todayDateKey(),
                "weakAreas" to listOf("Formal Register", "Article Usage", "Indianisms to Global"),
                "voiceId" to "Kore",
                "accentTarget" to "INDIAN_ENGLISH",
                "speakingSpeed" to 1.0,
                "voiceWarmth" to 0.7,
                "voiceFormality" to 0.5,
                "persona" to "FRIENDLY_COACH",
                "correctionIntensity" to "NORMAL",
                "humorLevel" to "BALANCED",
                "explanationLanguage" to "HINGLISH",
                "coreConsentAccepted" to false,
                "storeTranscripts" to false,
                "analyticsOptIn" to false,
                "ageConfirmed" to false,
                "onboardingCompleted" to false,
                "placementCompleted" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            val created = docRef.get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(userId = uid, displayName = safeName, email = safeEmail)
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(fields: Map<String, Any>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val sanitized = fields.toMutableMap()
            sanitized["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("users").document(uid).update(sanitized).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun awardXpAndUpdateStreak(
        currentProfile: UserProfile,
        xpDelta: Int,
        newWeakAreas: List<String>? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val today = todayDateKey()
            val yesterday = yesterdayDateKey()
            val newStreak = when (currentProfile.lastActiveDate) {
                today -> maxOf(1, currentProfile.streakDays)
                yesterday -> currentProfile.streakDays + 1
                else -> 1
            }
            val newXp = (currentProfile.totalXp + xpDelta.coerceAtLeast(0)).coerceAtMost(10_000_000)
            val newCefr = CefrLevel.fromXp(newXp, currentProfile.cefrEnum())
            val updates = mutableMapOf<String, Any>(
                "totalXp" to newXp,
                "streakDays" to newStreak,
                "lastActiveDate" to today,
                "cefrLevel" to newCefr.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!newWeakAreas.isNullOrEmpty()) {
                updates["weakAreas"] = newWeakAreas.take(5)
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordSkillProgress(
        register: String,
        skill: String,
        score: Int
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/progress"
        return try {
            val uid = requireUserId()
            val skillId = "${register}_${skill}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            val ref = db.collection("users").document(uid).collection("progress").document(skillId)
            docPath = ref.path
            val snap = ref.get().await()
            val boundedScore = score.coerceIn(0, 100)
            if (snap.exists()) {
                val oldScore = (snap.get("masteryScore") as? Number)?.toInt() ?: 0
                val oldAttempts = (snap.get("attempts") as? Number)?.toInt() ?: 0
                val blended = ((oldScore * 0.6) + (boundedScore * 0.4)).toInt().coerceIn(0, 100)
                ref.update(
                    mapOf(
                        "masteryScore" to maxOf(oldScore, blended),
                        "attempts" to (oldAttempts + 1).coerceAtMost(100_000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "register" to register.take(50),
                        "skill" to skill.take(50),
                        "masteryScore" to boundedScore,
                        "attempts" to 1,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveDailyTasks(dateKey: String, tasks: List<DailyTaskItem>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/dailyTasks/$dateKey"
        return try {
            val uid = requireUserId()
            val safeDate = dateKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "-").take(20)
            val ref = db.collection("users").document(uid).collection("dailyTasks").document(safeDate)
            docPath = ref.path
            val taskMaps = tasks.take(6).map { t ->
                mapOf(
                    "taskId" to t.taskId.take(40),
                    "title" to t.title.take(100),
                    "subtitle" to t.subtitle.take(180),
                    "taskType" to t.taskType.take(24),
                    "register" to t.register.take(40),
                    "xpReward" to t.xpReward.coerceIn(10, 500),
                    "targetId" to t.targetId.take(80)
                )
            }
            require(taskMaps.isNotEmpty()) { "Daily tasks cannot be empty" }
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "tasks" to taskMaps,
                        "completedIds" to emptyList<String>(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to safeDate,
                        "tasks" to taskMaps,
                        "completedIds" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markDailyTaskCompleted(dateKey: String, taskId: String, currentCompleted: List<String>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/dailyTasks/$dateKey"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("dailyTasks").document(dateKey)
            docPath = ref.path
            val updated = (currentCompleted + taskId).distinct().take(8)
            ref.update(
                mapOf(
                    "completedIds" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveSessionAndFeedback(
        sessionType: String,
        title: String,
        register: String,
        durationSeconds: Int,
        rollingSummary: String,
        turns: List<LiveChatTurn>,
        storeTranscripts: Boolean,
        xpEarned: Int,
        feedback: FeedbackReport?
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            val sessRef = userDoc.collection("sessions").document()
            docPath = sessRef.path
            val overallScore = feedback?.let {
                ((it.fluencyScore + it.grammarScore + it.intelligibilityScore + it.registerScore) / 4).coerceIn(0, 100)
            } ?: 80

            val batch = db.batch()
            batch.set(
                sessRef,
                mapOf(
                    "userId" to uid,
                    "sessionType" to sessionType,
                    "title" to title.ifBlank { "Practice Session" }.take(120),
                    "register" to register.take(50),
                    "durationSeconds" to durationSeconds.coerceIn(0, 86400),
                    "rollingSummary" to rollingSummary.take(4000),
                    "turnCount" to turns.size.coerceIn(0, 2000),
                    "xpEarned" to xpEarned.coerceIn(0, 10000),
                    "overallScore" to overallScore,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Respect DPDPA opt-in consent: only persist raw conversation turns if user opted in
            if (storeTranscripts) {
                turns.take(40).forEachIndexed { idx, turn ->
                    if (turn.text.isNotBlank()) {
                        val turnRef = sessRef.collection("turns").document("turn_$idx")
                        batch.set(
                            turnRef,
                            mapOf(
                                "userId" to uid,
                                "speaker" to if (turn.speaker == "USER") "USER" else "TUTOR",
                                "text" to turn.text.take(4000),
                                "explanation" to turn.coachTip.take(2000),
                                "turnIndex" to idx,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }

            if (feedback != null) {
                val fbRef = userDoc.collection("feedback").document()
                batch.set(
                    fbRef,
                    mapOf(
                        "userId" to uid,
                        "sessionId" to sessRef.id,
                        "sessionTitle" to title.ifBlank { "Voice Session" }.take(120),
                        "fluencyScore" to feedback.fluencyScore.coerceIn(0, 100),
                        "grammarScore" to feedback.grammarScore.coerceIn(0, 100),
                        "intelligibilityScore" to feedback.intelligibilityScore.coerceIn(0, 100),
                        "registerScore" to feedback.registerScore.coerceIn(0, 100),
                        "summary" to feedback.summary.ifBlank { "Solid session completed." }.take(2000),
                        "priorityFixes" to feedback.priorityFixes.take(5),
                        "strengths" to feedback.strengths.take(5),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(sessRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeChapterProgress(): Flow<List<ChapterProgressRecord>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/chapterProgress"
        emitAll(
            db.collection("users").document(uid)
                .collection("chapterProgress")
                .snapshots()
                .map { qs ->
                    qs.documents.mapNotNull { doc ->
                        doc.toObject(ChapterProgressRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                }
                .catch { e ->
                    val fsErr = generateSequence(e) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && e is CancellationException) throw e
                    handleFirestoreError(fsErr ?: (e as Exception), OperationType.LIST, path)
                    throw (fsErr ?: e)
                }
        )
    }

    suspend fun recordChapterLessonCompleted(
        chapterId: String,
        lessonId: String,
        score: Int,
        confidenceGain: Int = 5
    ): Result<Unit> {
        val safeChapterId = chapterId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/chapterProgress/$safeChapterId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("chapterProgress").document(safeChapterId)
            docPath = ref.path
            val snap = ref.get().await()
            val boundedScore = score.coerceIn(0, 100)
            if (snap.exists()) {
                val existingIds = (snap.get("completedLessonIds") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                val updatedIds = (existingIds + lessonId).distinct().take(32)
                val prevBest = (snap.get("bestScore") as? Number)?.toInt() ?: 0
                val prevGain = (snap.get("confidenceGain") as? Number)?.toInt() ?: 0
                ref.update(
                    mapOf(
                        "completedLessonIds" to updatedIds,
                        "bestScore" to maxOf(prevBest, boundedScore),
                        "confidenceGain" to (prevGain + confidenceGain).coerceIn(0, 100),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "chapterId" to safeChapterId,
                        "completedLessonIds" to listOf(lessonId),
                        "bestScore" to boundedScore,
                        "confidenceGain" to confidenceGain.coerceIn(0, 100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeSavedWords(): Flow<List<SavedWordItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/savedWords"
        emitAll(
            db.collection("users").document(uid)
                .collection("savedWords")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { qs ->
                    qs.documents.mapNotNull { doc ->
                        doc.toObject(SavedWordItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                }
                .catch { e ->
                    val fsErr = generateSequence(e) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && e is CancellationException) throw e
                    handleFirestoreError(fsErr ?: (e as Exception), OperationType.LIST, path)
                    throw (fsErr ?: e)
                }
        )
    }

    suspend fun saveWordToWordbook(
        wordId: String,
        term: String,
        category: String,
        phonetic: String,
        meaning: String,
        example: String
    ): Result<Unit> {
        val safeId = wordId.lowercase()
            .replace(Regex("[^a-z0-9_\\-]"), "_")
            .trim('_')
            .ifBlank { "word_${System.currentTimeMillis()}" }
            .take(100)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savedWords/$safeId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("savedWords").document(safeId)
            docPath = ref.path
            val validCat = if (category in listOf("WORD", "IDIOM", "SLANG", "TENSE")) category else "WORD"
            ref.set(
                mapOf(
                    "userId" to uid,
                    "term" to term.trim().ifBlank { "Expression" }.take(160),
                    "category" to validCat,
                    "phonetic" to phonetic.trim().take(120),
                    "meaning" to meaning.trim().ifBlank { term.trim() }.take(600),
                    "example" to example.trim().take(600),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeSavedWord(wordId: String): Result<Unit> {
        val safeId = wordId.lowercase()
            .replace(Regex("[^a-z0-9_\\-]"), "_")
            .trim('_')
            .take(100)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savedWords/$safeId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("savedWords").document(safeId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- SM-2 Spaced Repetition Review Deck ---

    fun observeSrsCards(): Flow<List<SrsReviewCard>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/srsCards"
        emitAll(
            db.collection("users").document(uid)
                .collection("srsCards")
                .orderBy("dueEpochMs", Query.Direction.ASCENDING)
                .limit(200)
                .snapshots()
                .map { qs ->
                    qs.documents.mapNotNull { doc ->
                        doc.toObject(SrsReviewCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                }
                .catch { e ->
                    val fsErr = generateSequence(e) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && e is CancellationException) throw e
                    handleFirestoreError(fsErr ?: (e as Exception), OperationType.LIST, path)
                    throw (fsErr ?: e)
                }
        )
    }

    suspend fun upsertSrsCard(
        cardId: String,
        prompt: String,
        answer: String,
        explanation: String,
        sourceType: String,
        dueNow: Boolean = true
    ): Result<Unit> {
        val safeId = cardId.lowercase()
            .replace(Regex("[^a-z0-9_\\-]"), "_")
            .trim('_')
            .ifBlank { "srs_${System.currentTimeMillis()}" }
            .take(100)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/srsCards/$safeId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("srsCards").document(safeId)
            docPath = ref.path
            val validSource = if (sourceType in listOf("LESSON", "WORDBOOK", "MISTAKE", "STORY")) sourceType else "LESSON"
            val nowMs = System.currentTimeMillis()
            val dueMs = if (dueNow) nowMs else nowMs + 86_400_000L
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "prompt" to prompt.trim().ifBlank { "Practice expression" }.take(500),
                        "answer" to answer.trim().ifBlank { prompt.trim() }.take(500),
                        "explanation" to explanation.trim().take(1000),
                        "dueEpochMs" to dueMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "prompt" to prompt.trim().ifBlank { "Practice expression" }.take(500),
                        "answer" to answer.trim().ifBlank { prompt.trim() }.take(500),
                        "explanation" to explanation.trim().take(1000),
                        "sourceType" to validSource,
                        "intervalDays" to 1,
                        "easeFactor" to 2.5,
                        "repetitions" to 0,
                        "dueEpochMs" to dueMs,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reviewSrsCard(card: SrsReviewCard, quality: SrsQuality): Result<Int> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/srsCards/${card.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("srsCards").document(card.id)
            docPath = ref.path

            val q = quality.qualityValue
            var reps = card.repetitions
            var ease = card.easeFactor.coerceIn(1.3, 3.5)
            val newIntervalDays: Int
            val nextDueMs: Long
            val nowMs = System.currentTimeMillis()

            if (quality == SrsQuality.AGAIN) {
                reps = 0
                newIntervalDays = 1
                ease = (ease - 0.2).coerceAtLeast(1.3)
                nextDueMs = nowMs + 600_000L // revisit in 10 minutes
            } else {
                ease = (ease + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02))).coerceIn(1.3, 3.5)
                newIntervalDays = when (quality) {
                    SrsQuality.HARD -> if (reps == 0) 1 else (card.intervalDays * 1.2).toInt().coerceAtLeast(1)
                    SrsQuality.GOOD -> when (reps) {
                        0 -> 1
                        1 -> 3
                        2 -> 7
                        else -> (card.intervalDays * ease).toInt().coerceAtLeast(card.intervalDays + 1)
                    }
                    SrsQuality.EASY -> when (reps) {
                        0 -> 4
                        1 -> 7
                        else -> (card.intervalDays * ease * 1.3).toInt().coerceAtLeast(card.intervalDays + 2)
                    }
                    SrsQuality.AGAIN -> 1
                }.coerceIn(1, 3650)
                reps = (reps + 1).coerceAtMost(10_000)
                nextDueMs = nowMs + newIntervalDays.toLong() * 86_400_000L
            }

            ref.update(
                mapOf(
                    "intervalDays" to newIntervalDays,
                    "easeFactor" to ease,
                    "repetitions" to reps,
                    "dueEpochMs" to nextDueMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(newIntervalDays)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSrsCard(cardId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/srsCards/$cardId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("srsCards").document(cardId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun exportUserDataJson(): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userDoc = db.collection("users").document(uid)
            val profileSnap = userDoc.get().await()
            val progressSnaps = userDoc.collection("progress").get().await()
            val chapterSnaps = userDoc.collection("chapterProgress").get().await()
            val savedWordSnaps = userDoc.collection("savedWords").get().await()
            val srsSnaps = userDoc.collection("srsCards").get().await()
            val sessionsSnaps = userDoc.collection("sessions").get().await()
            val feedbackSnaps = userDoc.collection("feedback").get().await()

            val root = JSONObject().apply {
                put("exportedAt", Date().toString())
                put("app", "SpeakX")
                put("profile", JSONObject(profileSnap.data ?: emptyMap<String, Any>()))
                put("progressCount", progressSnaps.size())
                put("chaptersStartedCount", chapterSnaps.size())
                put("savedWordbookCount", savedWordSnaps.size())
                put("srsReviewCardsCount", srsSnaps.size())
                put("sessionsCount", sessionsSnaps.size())
                put("feedbackReports", JSONArray().apply {
                    feedbackSnaps.documents.forEach { d ->
                        put(JSONObject().apply {
                            put("sessionTitle", d.getString("sessionTitle") ?: "")
                            put("fluencyScore", (d.get("fluencyScore") as? Number)?.toInt() ?: 0)
                            put("grammarScore", (d.get("grammarScore") as? Number)?.toInt() ?: 0)
                            put("intelligibilityScore", (d.get("intelligibilityScore") as? Number)?.toInt() ?: 0)
                            put("registerScore", (d.get("registerScore") as? Number)?.toInt() ?: 0)
                            put("summary", d.getString("summary") ?: "")
                        })
                    }
                })
            }
            Result.success(root.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userDoc = db.collection("users").document(uid)

            val sessions = userDoc.collection("sessions").get().await()
            for (sess in sessions.documents) {
                val turns = sess.reference.collection("turns").get().await()
                for (turn in turns.documents) {
                    turn.reference.delete().await()
                }
                sess.reference.delete().await()
            }

            for (sub in listOf("progress", "chapterProgress", "savedWords", "srsCards", "dailyTasks", "feedback")) {
                val docs = userDoc.collection(sub).get().await()
                for (d in docs.documents) {
                    d.reference.delete().await()
                }
            }

            userDoc.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
