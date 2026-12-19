package com.example.data

import android.content.Context
import com.example.R
import com.example.billing.BillingEntitlements
import com.example.billing.UserEntitlement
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
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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

    private companion object {
        /** Firestore caps a WriteBatch at 500 ops; 400 leaves headroom. */
        const val WRITE_BATCH_LIMIT = 400
    }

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
                "avatarId" to "owl",
                "email" to safeEmail,
                "cefrLevel" to CefrLevel.B1.name,
                "goal" to "JOB",
                "dailyMinutes" to 15,
                "totalXp" to 0,
                "streakDays" to 1,
                "lastActiveDate" to todayDateKey(),
                "dailyXpDateKey" to todayDateKey(),
                "dailyXpEarned" to 0,
                "streakFreezeWeekKey" to "",
                "sessionsAtCurrentLevel" to 0,
                "weakAreas" to listOf("Formal Register", "Article Usage", "Indianisms to Global"),
                "voiceId" to "Kore",
                "preferredAiModel" to "gemini-4-hydrogen",
                "themeMode" to "system",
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
                "isMinor" to false,
                "onboardingCompleted" to false,
                "placementCompleted" to false,
                "reducedMotion" to false,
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

    suspend fun updateProfileFields(
        fields: Map<String, Any>,
        enforceMinorSafety: Boolean = false
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val sanitized = fields.toMutableMap()
            if ((sanitized["isMinor"] as? Boolean) == true || enforceMinorSafety) {
                sanitized["storeTranscripts"] = false
                sanitized["analyticsOptIn"] = false
            }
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

    suspend fun recordConsentLog(
        consentVersion: String = "v1.0",
        coreAccepted: Boolean,
        isMinor: Boolean,
        storeTranscripts: Boolean,
        analyticsOptIn: Boolean,
        ageConfirmed: Boolean,
        uiLanguage: String,
        action: String = "ONBOARDING"
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/consents"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("consents").document()
            docPath = ref.path
            val safeLang = if (uiLanguage.equals("hi", ignoreCase = true)) "hi" else "en"
            val safeAction = if (action in listOf("ONBOARDING", "PRIVACY_UPDATE")) action else "PRIVACY_UPDATE"
            ref.set(
                mapOf(
                    "userId" to uid,
                    "consentVersion" to consentVersion.trim().ifBlank { "v1.0" }.take(24),
                    "coreAccepted" to coreAccepted,
                    "isMinor" to isMinor,
                    "storeTranscripts" to (storeTranscripts && !isMinor),
                    "analyticsOptIn" to (analyticsOptIn && !isMinor),
                    "ageConfirmed" to ageConfirmed,
                    "uiLanguage" to safeLang,
                    "action" to safeAction,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun awardXpAndUpdateStreak(
        currentProfile: UserProfile,
        xpDelta: Int,
        newWeakAreas: List<String>? = null,
        completedSpeakingSession: Boolean = true
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val progress = ProgressRulesEngine.applySessionCompletion(
                profile = currentProfile,
                rawXp = xpDelta,
                completedSpeakingSession = completedSpeakingSession
            )
            val next = progress.updatedProfile
            val updates = mutableMapOf<String, Any>(
                "totalXp" to next.totalXp.coerceIn(0, 10_000_000),
                "streakDays" to next.streakDays.coerceIn(0, 10_000),
                "lastActiveDate" to next.lastActiveDate,
                "dailyXpDateKey" to next.dailyXpDateKey,
                "dailyXpEarned" to next.dailyXpEarned.coerceIn(0, 300),
                "streakFreezeWeekKey" to next.streakFreezeWeekKey,
                "sessionsAtCurrentLevel" to next.sessionsAtCurrentLevel.coerceIn(0, 10_000),
                "cefrLevel" to next.cefrLevel,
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

    fun observeUserEntitlement(): Flow<UserEntitlement> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(UserEntitlement())
            return@flow
        }
        emitAll(
            db.collection("users").document(uid)
                .collection("entitlements").document("current")
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) UserEntitlement()
                    else BillingEntitlements.fromFirestoreMap(snap.data)
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(UserEntitlement())
                }
        )
    }

    suspend fun deleteSessionAndTurns(sessionId: String): Result<Unit> {
        val safeId = sessionId.trim()
        if (safeId.isBlank()) return Result.failure(IllegalArgumentException("Missing session ID"))
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/$safeId"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            val sessRef = userDoc.collection("sessions").document(safeId)
            docPath = sessRef.path

            val turnRefs = sessRef.collection("turns").get().await().documents.map { it.reference }
            val feedbackRefs = userDoc.collection("feedback")
                .whereEqualTo("sessionId", safeId)
                .get().await().documents.map { it.reference }

            val batch = db.batch()
            (turnRefs + feedbackRefs).take(400).forEach { batch.delete(it) }
            batch.delete(sessRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Records one graded attempt against a skill's mastery score.
     *
     * ## Refactor note (correctness)
     * The previous implementation performed a **non-atomic read-modify-write**:
     * `ref.get().await()` → compute `attempts + 1` → `ref.update(...)`. Two concurrent graders
     * (the chapter-lesson flow calls this three times back-to-back alongside
     * `recordChapterLessonCompleted` and `awardXpAndUpdateStreak`, and a rapid double-tap can
     * start two `submitChapterLessonPractice` coroutines) both read `attempts = N` and both
     * write `N + 1`, so one attempt is silently lost and the blended mastery score is computed
     * from a stale base.
     *
     * A `runTransaction` re-reads inside the transaction and retries on contention, so the
     * increment is serialisable. Field sets are unchanged, keeping the write fully
     * compliant with `firestore.rules` (`progress` `create`/`update` key allow-lists).
     */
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
            val boundedScore = score.coerceIn(0, 100)

            db.runTransaction { txn ->
                val snap = txn.get(ref)
                if (snap.exists()) {
                    val oldScore = (snap.get("masteryScore") as? Number)?.toInt() ?: 0
                    val oldAttempts = (snap.get("attempts") as? Number)?.toInt() ?: 0
                    val blended = ((oldScore * 0.6) + (boundedScore * 0.4)).toInt().coerceIn(0, 100)
                    txn.update(
                        ref,
                        mapOf(
                            "masteryScore" to maxOf(oldScore, blended),
                            "attempts" to (oldAttempts + 1).coerceAtMost(100_000),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    txn.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "register" to register.take(50),
                            "skill" to skill.take(50),
                            "masteryScore" to boundedScore,
                            "attempts" to 1,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()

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
        feedback: FeedbackReport?,
        isMinor: Boolean = false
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

            // Respect DPDPA opt-in consent and under-18 lock: never persist turns if isMinor is true
            if (storeTranscripts && !isMinor) {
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
        val safeLessonId = lessonId.take(64)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/chapterProgress/$safeChapterId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("chapterProgress").document(safeChapterId)
            docPath = ref.path
            val boundedScore = score.coerceIn(0, 100)
            val boundedGain = confidenceGain.coerceIn(0, 100)

            // Was a non-atomic `get()` -> compute -> `update()`. Two concurrent completions
            // (double-tap, or the lesson flow racing a re-entry) both read the same
            // `completedLessonIds` and one lesson silently vanished from the chapter, which in
            // turn made `confidenceIndex` and the roadmap under-report progress. The transaction
            // re-reads under contention and retries, so the union is serialisable.
            db.runTransaction { txn ->
                val snap = txn.get(ref)
                if (snap.exists()) {
                    val existingIds = (snap.get("completedLessonIds") as? List<*>)
                        ?.filterIsInstance<String>()
                        .orEmpty()
                    val updatedIds = (existingIds + safeLessonId).distinct().take(32)
                    val prevBest = (snap.get("bestScore") as? Number)?.toInt() ?: 0
                    val prevGain = (snap.get("confidenceGain") as? Number)?.toInt() ?: 0
                    txn.update(
                        ref,
                        mapOf(
                            "completedLessonIds" to updatedIds,
                            "bestScore" to maxOf(prevBest, boundedScore),
                            "confidenceGain" to (prevGain + boundedGain).coerceIn(0, 100),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    txn.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "chapterId" to safeChapterId,
                            "completedLessonIds" to listOf(safeLessonId),
                            "bestScore" to boundedScore,
                            "confidenceGain" to boundedGain,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()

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
            val safePrompt = prompt.trim().ifBlank { "Practice expression" }.take(500)
            val safeAnswer = answer.trim().ifBlank { prompt.trim() }.take(500)
            val safeExplanation = explanation.trim().take(1000)

            // Same read-modify-write race as the progress writes. Two sources can legitimately
            // target one card (a lesson pattern enrolled by both "studied" and "graded", or a
            // tapped word saved from the wordbook while the story flow saves the same term), and
            // a `get()` -> `set()` interleaving produced a duplicate create or a lost update to
            // `dueEpochMs`. The transaction makes create-or-update atomic.
            db.runTransaction { txn ->
                val existing = txn.get(ref)
                if (existing.exists()) {
                    // NB: `sourceType`, `createdAt`, `intervalDays`, `easeFactor` and
                    // `repetitions` are deliberately untouched here — `firestore.rules` pins
                    // `sourceType`/`createdAt`, and clobbering the SM-2 fields would reset the
                    // learner's review schedule every time they re-opened the same lesson.
                    txn.update(
                        ref,
                        mapOf(
                            "prompt" to safePrompt,
                            "answer" to safeAnswer,
                            "explanation" to safeExplanation,
                            "dueEpochMs" to dueMs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    txn.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "prompt" to safePrompt,
                            "answer" to safeAnswer,
                            "explanation" to safeExplanation,
                            "sourceType" to validSource,
                            "intervalDays" to 1,
                            "easeFactor" to 2.5,
                            "repetitions" to 0,
                            "dueEpochMs" to dueMs,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Reviews a card and persists the next SM-2 schedule.
     *
     * ## Refactor note (correctness + testability)
     * The scheduling arithmetic used to be inlined here and drifted from the values the security
     * rules accept: `easeFactor` was clamped to `3.5` locally while `firestore.rules` allows up to
     * `4.0`, and `intervalDays` had no upper clamp at all despite the rules enforcing `<= 3650`.
     * The maths now lives in [SrsScheduler], a pure function with its own unit tests, and the
     * bounds it returns are guaranteed to satisfy `isValidSrsCard`.
     */
    suspend fun reviewSrsCard(card: SrsReviewCard, quality: SrsQuality): Result<Int> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/srsCards/${card.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("srsCards").document(card.id)
            docPath = ref.path

            val next = SrsScheduler.schedule(
                current = SrsSchedule(
                    intervalDays = card.intervalDays,
                    easeFactor = card.easeFactor,
                    repetitions = card.repetitions,
                    dueEpochMs = card.dueEpochMs
                ),
                quality = quality,
                nowMs = System.currentTimeMillis()
            )

            ref.update(
                mapOf(
                    "intervalDays" to next.intervalDays,
                    "easeFactor" to next.easeFactor,
                    "repetitions" to next.repetitions,
                    "dueEpochMs" to next.dueEpochMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(next.intervalDays)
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

    /**
     * Serialises the user's Firestore data to JSON for the in-app data export.
     *
     * ## Refactor note (latency)
     * The six collection reads used to run strictly sequentially — seven serial round-trips on
     * a mobile connection, which on a 150 ms RTT link is over a second of dead time before the
     * sheet can even start rendering. They are independent, so they now fan out with
     * `coroutineScope { async { … } }` and join, collapsing wall-clock time to roughly the
     * slowest single read. Failures still propagate: `async` inside `coroutineScope` cancels
     * siblings and rethrows, preserving the existing `Result.failure` contract.
     */
    suspend fun exportUserDataJson(): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userDoc = db.collection("users").document(uid)

            val snaps = coroutineScope {
                val profile = async { userDoc.get().await() }
                val progress = async { userDoc.collection("progress").get().await() }
                val chapters = async { userDoc.collection("chapterProgress").get().await() }
                val savedWords = async { userDoc.collection("savedWords").get().await() }
                val srs = async { userDoc.collection("srsCards").get().await() }
                val sessions = async { userDoc.collection("sessions").get().await() }
                val feedback = async { userDoc.collection("feedback").get().await() }
                val consents = async { userDoc.collection("consents").get().await() }
                ExportSnapshots(
                    profile = profile.await(),
                    progress = progress.await(),
                    chapters = chapters.await(),
                    savedWords = savedWords.await(),
                    srs = srs.await(),
                    sessions = sessions.await(),
                    feedback = feedback.await(),
                    consents = consents.await()
                )
            }

            val profileSnap = snaps.profile
            val progressSnaps = snaps.progress
            val chapterSnaps = snaps.chapters
            val savedWordSnaps = snaps.savedWords
            val srsSnaps = snaps.srs
            val sessionsSnaps = snaps.sessions
            val feedbackSnaps = snaps.feedback
            val consentSnaps = snaps.consents

            val root = JSONObject().apply {
                put("exportedAt", Date().toString())
                put("app", "SpeakX")
                put("profile", JSONObject(profileSnap.data ?: emptyMap<String, Any>()))
                put("progressCount", progressSnaps.size())
                put("chaptersStartedCount", chapterSnaps.size())
                put("savedWordbookCount", savedWordSnaps.size())
                put("srsReviewCardsCount", srsSnaps.size())
                put("sessionsCount", sessionsSnaps.size())
                put("consents", JSONArray().apply {
                    consentSnaps.documents.forEach { d ->
                        put(JSONObject().apply {
                            put("consentVersion", d.getString("consentVersion") ?: "v1.0")
                            put("action", d.getString("action") ?: "")
                            put("isMinor", d.getBoolean("isMinor") ?: false)
                            put("storeTranscripts", d.getBoolean("storeTranscripts") ?: false)
                            put("analyticsOptIn", d.getBoolean("analyticsOptIn") ?: false)
                            put("uiLanguage", d.getString("uiLanguage") ?: "en")
                        })
                    }
                })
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

    private data class ExportSnapshots(
        val profile: DocumentSnapshot,
        val progress: QuerySnapshot,
        val chapters: QuerySnapshot,
        val savedWords: QuerySnapshot,
        val srs: QuerySnapshot,
        val sessions: QuerySnapshot,
        val feedback: QuerySnapshot,
        val consents: QuerySnapshot
    )

    suspend fun deleteAllUserData(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userDoc = db.collection("users").document(uid)

            // Was one sequential round-trip per document, nested sessions -> turns. A learner
            // with 60 sessions x 40 turns issued ~2,460 serial deletes before the root doc was
            // removed — several minutes on mobile data, and if the user backgrounded the app the
            // account was left half-deleted (some sessions gone, root still present), which the
            // in-app "delete my data" flow would then report as a failure.
            //
            // Firestore allows 500 operations per WriteBatch, so deletions are chunked at 400
            // (headroom for the root delete) and committed in parallel. A store with 2,460 docs
            // becomes 7 concurrent commits instead of 2,460 serial round-trips.
            val sessionDocs = userDoc.collection("sessions").get().await().documents

            // Turns live one level deeper; gather their references concurrently.
            val turnRefs = coroutineScope {
                sessionDocs.map { sess ->
                    async { sess.reference.collection("turns").get().await().documents.map { it.reference } }
                }.awaitAll().flatten()
            }

            val subDocRefs = coroutineScope {
                listOf("progress", "chapterProgress", "savedWords", "srsCards", "dailyTasks", "feedback", "consents")
                    .map { sub ->
                        async { userDoc.collection(sub).get().await().documents.map { it.reference } }
                    }.awaitAll().flatten()
            }

            val allRefs = turnRefs + sessionDocs.map { it.reference } + subDocRefs

            // Commit chunks concurrently, then delete the root document last so a partial run
            // never leaves orphaned subcollection data under a deleted parent.
            coroutineScope {
                allRefs.chunked(WRITE_BATCH_LIMIT).map { chunk ->
                    async {
                        val batch = db.batch()
                        chunk.forEach { batch.delete(it) }
                        batch.commit().await()
                    }
                }.awaitAll()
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
