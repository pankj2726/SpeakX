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
import com.example.model.SavedWordItem
import com.example.model.SkillProgress
import com.example.model.SrsQuality
import com.example.model.SrsReviewCard
import com.example.model.TutorSession
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Transaction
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
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    fun todayDateKey(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date())
    }

    // --- Real-Time Bounded Observers & Cursor Pagination ---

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
                .catch { error -> propagateFirestoreError(error, uid, OperationType.GET, path) }
        )
    }

    fun observeProgress(limit: Int = FirestoreLimits.PROGRESS_LIMIT): Flow<List<SkillProgress>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/progress"
        emitAll(
            db.collection("users").document(uid).collection("progress")
                .limit(limit.coerceIn(1, 200).toLong())
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SkillProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> propagateFirestoreError(error, uid, OperationType.LIST, path) }
        )
    }

    fun observeChapterProgress(
        limit: Int = FirestoreLimits.CHAPTER_PROGRESS_LIMIT
    ): Flow<List<ChapterProgressRecord>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/chapterProgress"
        emitAll(
            db.collection("users").document(uid)
                .collection("chapterProgress")
                .limit(limit.coerceIn(1, 100).toLong())
                .snapshots()
                .map { qs ->
                    qs.documents.mapNotNull { doc ->
                        doc.toObject(ChapterProgressRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                }
                .catch { e -> propagateFirestoreError(e, uid, OperationType.LIST, path) }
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
                .catch { error -> propagateFirestoreError(error, uid, OperationType.GET, path) }
        )
    }

    fun observeSavedWordsPage(
        categoryFilter: String? = null,
        pageSize: Int = FirestoreLimits.SAVED_WORDS_PAGE_SIZE
    ): Flow<FirestorePage<SavedWordItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(FirestorePage())
            return@flow
        }
        val path = "users/$uid/savedWords"
        val boundedSize = pageSize.coerceIn(1, 50)
        val query = buildSavedWordsQuery(uid, categoryFilter)
            .limit(boundedSize.toLong() + 1L)
        emitAll(
            query.snapshots()
                .map { qs ->
                    val pageDocs = qs.documents.take(boundedSize)
                    val items = pageDocs.mapNotNull { doc ->
                        doc.toObject(SavedWordItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                    FirestorePage(
                        items = items,
                        lastSnapshot = pageDocs.lastOrNull(),
                        hasMore = qs.documents.size > boundedSize
                    )
                }
                .catch { e -> propagateFirestoreError(e, uid, OperationType.LIST, path) }
        )
    }

    suspend fun fetchSavedWordsNextPage(
        afterSnapshot: DocumentSnapshot,
        categoryFilter: String? = null,
        pageSize: Int = FirestoreLimits.SAVED_WORDS_PAGE_SIZE
    ): Result<FirestorePage<SavedWordItem>> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savedWords"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/savedWords"
            val boundedSize = pageSize.coerceIn(1, 50)
            val qs = buildSavedWordsQuery(uid, categoryFilter)
                .startAfter(afterSnapshot)
                .limit(boundedSize.toLong() + 1L)
                .get()
                .await()
            val pageDocs = qs.documents.take(boundedSize)
            Result.success(
                FirestorePage(
                    items = pageDocs.mapNotNull {
                        it.toObject(SavedWordItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    },
                    lastSnapshot = pageDocs.lastOrNull(),
                    hasMore = qs.documents.size > boundedSize
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, docPath)
            Result.failure(e)
        }
    }

    suspend fun isWordSaved(wordId: String): Result<Boolean> {
        val safeId = sanitizeDocId(wordId, fallbackPrefix = "word")
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savedWords/$safeId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("savedWords").document(safeId)
            docPath = ref.path
            Result.success(ref.get().await().exists())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    fun observeSessionsPage(
        sessionTypeFilter: String? = null,
        pageSize: Int = FirestoreLimits.SESSIONS_PAGE_SIZE
    ): Flow<FirestorePage<TutorSession>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/sessions"
        val boundedSize = pageSize.coerceIn(1, 50)
        emitAll(
            buildSessionsQuery(uid, sessionTypeFilter)
                .limit(boundedSize.toLong() + 1L)
                .snapshots()
                .map { snapshot ->
                    val pageDocs = snapshot.documents.take(boundedSize)
                    FirestorePage(
                        items = pageDocs.mapNotNull {
                            it.toObject(TutorSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        },
                        lastSnapshot = pageDocs.lastOrNull(),
                        hasMore = snapshot.documents.size > boundedSize
                    )
                }
                .catch { error -> propagateFirestoreError(error, uid, OperationType.LIST, path) }
        )
    }

    suspend fun fetchSessionsNextPage(
        afterSnapshot: DocumentSnapshot,
        sessionTypeFilter: String? = null,
        pageSize: Int = FirestoreLimits.SESSIONS_PAGE_SIZE
    ): Result<FirestorePage<TutorSession>> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/sessions"
            val boundedSize = pageSize.coerceIn(1, 50)
            val qs = buildSessionsQuery(uid, sessionTypeFilter)
                .startAfter(afterSnapshot)
                .limit(boundedSize.toLong() + 1L)
                .get()
                .await()
            val pageDocs = qs.documents.take(boundedSize)
            Result.success(
                FirestorePage(
                    items = pageDocs.mapNotNull {
                        it.toObject(TutorSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    },
                    lastSnapshot = pageDocs.lastOrNull(),
                    hasMore = qs.documents.size > boundedSize
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, docPath)
            Result.failure(e)
        }
    }

    fun observeFeedbackReportsPage(
        pageSize: Int = FirestoreLimits.FEEDBACK_PAGE_SIZE
    ): Flow<FirestorePage<FeedbackReport>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/feedback"
        val boundedSize = pageSize.coerceIn(1, 50)
        emitAll(
            db.collection("users").document(uid).collection("feedback")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(boundedSize.toLong() + 1L)
                .snapshots()
                .map { snapshot ->
                    val pageDocs = snapshot.documents.take(boundedSize)
                    FirestorePage(
                        items = pageDocs.mapNotNull {
                            it.toObject(FeedbackReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        },
                        lastSnapshot = pageDocs.lastOrNull(),
                        hasMore = snapshot.documents.size > boundedSize
                    )
                }
                .catch { error -> propagateFirestoreError(error, uid, OperationType.LIST, path) }
        )
    }

    suspend fun fetchFeedbackReportsNextPage(
        afterSnapshot: DocumentSnapshot,
        pageSize: Int = FirestoreLimits.FEEDBACK_PAGE_SIZE
    ): Result<FirestorePage<FeedbackReport>> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/feedback"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/feedback"
            val boundedSize = pageSize.coerceIn(1, 50)
            val qs = db.collection("users").document(uid).collection("feedback")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(afterSnapshot)
                .limit(boundedSize.toLong() + 1L)
                .get()
                .await()
            val pageDocs = qs.documents.take(boundedSize)
            Result.success(
                FirestorePage(
                    items = pageDocs.mapNotNull {
                        it.toObject(FeedbackReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    },
                    lastSnapshot = pageDocs.lastOrNull(),
                    hasMore = qs.documents.size > boundedSize
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchFeedbackForSession(
        sessionId: String,
        limit: Int = 10
    ): Result<List<FeedbackReport>> {
        val safeId = sessionId.trim()
        if (safeId.isBlank()) return Result.success(emptyList())
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/feedback"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/feedback"
            val qs = db.collection("users").document(uid).collection("feedback")
                .whereEqualTo("sessionId", safeId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1, 25).toLong())
                .get()
                .await()
            Result.success(
                qs.documents.mapNotNull {
                    it.toObject(FeedbackReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, docPath)
            Result.failure(e)
        }
    }

    fun observeDueSrsCards(
        dueCutoffEpochMs: Long,
        limit: Int = FirestoreLimits.SRS_DUE_LIMIT
    ): Flow<List<SrsReviewCard>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/srsCards"
        emitAll(
            db.collection("users").document(uid)
                .collection("srsCards")
                .whereLessThanOrEqualTo("dueEpochMs", dueCutoffEpochMs)
                .orderBy("dueEpochMs", Query.Direction.ASCENDING)
                .limit(limit.coerceIn(1, 100).toLong())
                .snapshots()
                .map { qs ->
                    qs.documents.mapNotNull { doc ->
                        doc.toObject(SrsReviewCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                }
                .catch { e -> propagateFirestoreError(e, uid, OperationType.LIST, path) }
        )
    }

    suspend fun fetchSrsDeckPage(
        sourceTypeFilter: String? = null,
        afterSnapshot: DocumentSnapshot? = null,
        pageSize: Int = FirestoreLimits.SRS_DECK_PAGE_SIZE
    ): Result<FirestorePage<SrsReviewCard>> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/srsCards"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/srsCards"
            val boundedSize = pageSize.coerceIn(1, 50)
            var query: Query = db.collection("users").document(uid).collection("srsCards")
            val validSource = sourceTypeFilter?.takeIf { it in listOf("LESSON", "WORDBOOK", "MISTAKE", "STORY") }
            if (validSource != null) {
                query = query.whereEqualTo("sourceType", validSource)
            }
            query = query.orderBy("dueEpochMs", Query.Direction.ASCENDING)
            if (afterSnapshot != null) {
                query = query.startAfter(afterSnapshot)
            }
            val qs = query.limit(boundedSize.toLong() + 1L).get().await()
            val pageDocs = qs.documents.take(boundedSize)
            Result.success(
                FirestorePage(
                    items = pageDocs.mapNotNull {
                        it.toObject(SrsReviewCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    },
                    lastSnapshot = pageDocs.lastOrNull(),
                    hasMore = qs.documents.size > boundedSize
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, docPath)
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

    // --- Profile Bootstrap, Onboarding, Placement & Privacy Batches ---

    suspend fun ensureUserProfileExists(): Result<UserProfile> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("User must be signed in before creating a profile.")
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
                "avatarId" to "avatar_neutral_1",
                "gender" to "prefer_not_to_say",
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
                "voiceId" to "kore",
                "preferredAiModel" to "gemini-4-hydrogen",
                "themeMode" to "light",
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
            val sanitized = sanitizeProfileUpdates(fields, enforceMinorSafety)
            db.collection("users").document(uid).update(sanitized).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Atomically saves onboarding preferences, optional pre-sign-in placement calibration + XP,
     * and the immutable DPDPA consent audit entry in a single commit.
     */
    suspend fun completeOnboardingBatch(
        fields: Map<String, Any>,
        enforceMinorSafety: Boolean,
        fallbackProfile: UserProfile,
        pendingXpReward: Int?,
        pendingWeakAreas: List<String>?,
        consentVersion: String = "v1.0",
        coreAccepted: Boolean,
        isMinor: Boolean,
        storeTranscripts: Boolean,
        analyticsOptIn: Boolean,
        ageConfirmed: Boolean,
        uiLanguage: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val consentRef = userRef.collection("consents").document()
            docPath = userRef.path

            val sanitizedProfile = sanitizeProfileUpdates(fields, enforceMinorSafety)
            val consentPayload = FirestorePayloadMapper.consentLogPayload(
                uid = uid,
                consentVersion = consentVersion,
                coreAccepted = coreAccepted,
                isMinor = isMinor,
                storeTranscripts = storeTranscripts,
                analyticsOptIn = analyticsOptIn,
                ageConfirmed = ageConfirmed,
                uiLanguage = uiLanguage,
                action = "ONBOARDING"
            )

            if (pendingXpReward != null && pendingXpReward > 0) {
                db.runTransaction { txn ->
                    val fresh = readFreshUserProfile(txn, userRef, fallbackProfile)
                    val xpProgress = ProgressRulesEngine.applySessionCompletion(
                        profile = fresh,
                        rawXp = pendingXpReward,
                        completedSpeakingSession = true
                    )
                    val merged = sanitizedProfile.toMutableMap()
                    merged.putAll(
                        FirestorePayloadMapper.xpProgressFields(
                            nextProfile = xpProgress.updatedProfile,
                            newWeakAreas = pendingWeakAreas?.take(10)
                        )
                    )
                    // Preserve the explicit placement CEFR level chosen during pre-sign-in test
                    sanitizedProfile["cefrLevel"]?.let { merged["cefrLevel"] = it }
                    txn.update(userRef, merged)
                    txn.set(consentRef, consentPayload)
                    null
                }.await()
            } else {
                val batch = db.batch()
                batch.update(userRef, sanitizedProfile)
                batch.set(consentRef, consentPayload)
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Atomically updates privacy preferences on `users/{uid}` and appends an immutable
     * `consents/{id}` audit record in a single WriteBatch.
     */
    suspend fun updatePrivacyPreferencesWithConsent(
        fields: Map<String, Any>,
        enforceMinorSafety: Boolean,
        consentVersion: String = "v1.0",
        coreAccepted: Boolean,
        isMinor: Boolean,
        storeTranscripts: Boolean,
        analyticsOptIn: Boolean,
        ageConfirmed: Boolean,
        uiLanguage: String = "en"
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val consentRef = userRef.collection("consents").document()
            docPath = userRef.path

            val sanitized = sanitizeProfileUpdates(fields, enforceMinorSafety)
            val consentPayload = FirestorePayloadMapper.consentLogPayload(
                uid = uid,
                consentVersion = consentVersion,
                coreAccepted = coreAccepted,
                isMinor = isMinor,
                storeTranscripts = storeTranscripts,
                analyticsOptIn = analyticsOptIn,
                ageConfirmed = ageConfirmed,
                uiLanguage = uiLanguage,
                action = "PRIVACY_UPDATE"
            )

            val batch = db.batch()
            batch.update(userRef, sanitized)
            batch.set(consentRef, consentPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Atomically calibrates CEFR level, weak areas, `placementCompleted`, and initial placement XP
     * inside a single transaction on `users/{uid}`.
     */
    suspend fun completePlacementTransaction(
        fallbackProfile: UserProfile,
        cefrLevel: CefrLevel,
        weakAreas: List<String>,
        xpReward: Int = 100
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val safeAreas = weakAreas.ifEmpty { fallbackProfile.weakAreas }.take(10)

            db.runTransaction { txn ->
                val fresh = readFreshUserProfile(txn, userRef, fallbackProfile)
                val progress = ProgressRulesEngine.applySessionCompletion(
                    profile = fresh,
                    rawXp = xpReward,
                    completedSpeakingSession = true
                )
                val extra = buildMap<String, Any> {
                    put("cefrLevel", cefrLevel.name)
                    if (!fresh.placementCompleted) {
                        put("placementCompleted", true)
                    }
                }
                txn.update(
                    userRef,
                    FirestorePayloadMapper.xpProgressFields(
                        nextProfile = progress.updatedProfile,
                        newWeakAreas = safeAreas,
                        extraFields = extra
                    )
                )
                null
            }.await()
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
        newWeakAreas: List<String>? = null,
        completedSpeakingSession: Boolean = true
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            db.runTransaction { txn ->
                val fresh = readFreshUserProfile(txn, userRef, currentProfile)
                val progress = ProgressRulesEngine.applySessionCompletion(
                    profile = fresh,
                    rawXp = xpDelta,
                    completedSpeakingSession = completedSpeakingSession
                )
                txn.update(
                    userRef,
                    FirestorePayloadMapper.xpProgressFields(
                        nextProfile = progress.updatedProfile,
                        newWeakAreas = newWeakAreas
                    )
                )
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Atomic Daily Tasks, Wordbook+SRS, Chapter Lessons & Activity Completions ---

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
            db.runTransaction { txn ->
                val existing = txn.get(ref)
                if (existing.exists()) {
                    txn.update(
                        ref,
                        mapOf(
                            "tasks" to taskMaps,
                            "completedIds" to emptyList<String>(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    txn.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "dateKey" to safeDate,
                            "tasks" to taskMaps,
                            "completedIds" to emptyList<String>(),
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

    suspend fun markDailyTaskCompletedWithXp(
        dateKey: String,
        taskId: String,
        currentCompleted: List<String>,
        fallbackProfile: UserProfile,
        xpReward: Int
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/dailyTasks/$dateKey"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val taskRef = userRef.collection("dailyTasks").document(dateKey)
            docPath = taskRef.path

            db.runTransaction { txn ->
                val userSnap = txn.get(userRef)
                val taskSnap = txn.get(taskRef)
                val freshProfile = userSnap.toObject(UserProfile::class.java) ?: fallbackProfile

                val serverCompleted = (taskSnap.get("completedIds") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                val updatedCompleted = (serverCompleted + currentCompleted + taskId).distinct().take(8)
                txn.update(
                    taskRef,
                    mapOf(
                        "completedIds" to updatedCompleted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val progress = ProgressRulesEngine.applySessionCompletion(
                    profile = freshProfile,
                    rawXp = xpReward,
                    completedSpeakingSession = false
                )
                txn.update(userRef, FirestorePayloadMapper.xpProgressFields(progress.updatedProfile))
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
     * Atomically commits a SuperFluency chapter lesson completion:
     * - up to 2 SRS cards (pattern + mistake reinforcement)
     * - chapterProgress/{chapterId} lesson union, bestScore & confidenceGain
     * - progress/{register_skill} mastery score & attempt count
     * - users/{uid} XP & daily streak
     *
     * All reads happen before any writes inside the transaction.
     */
    suspend fun recordChapterLessonOutcome(
        chapterId: String,
        lessonId: String,
        score: Int,
        confidenceGain: Int,
        fallbackProfile: UserProfile,
        xpReward: Int,
        skillUpdate: SkillUpdateSpec,
        srsSpecs: List<SrsCardUpsertSpec>
    ): Result<Int> {
        val safeChapterId = chapterId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64)
        val safeLessonId = lessonId.take(64)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/chapterProgress/$safeChapterId"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            val chapRef = userDoc.collection("chapterProgress").document(safeChapterId)
            val skillRef = userDoc.collection("progress").document(skillUpdate.skillDocId())
            val boundedSrsSpecs = srsSpecs.take(3)
            val srsRefs = boundedSrsSpecs.map { spec ->
                spec to userDoc.collection("srsCards").document(spec.safeCardId())
            }
            docPath = chapRef.path
            val boundedScore = score.coerceIn(0, 100)
            val boundedGain = confidenceGain.coerceIn(0, 100)
            val boundedSkillScore = skillUpdate.score.coerceIn(0, 100)
            val nowMs = System.currentTimeMillis()

            val enrolledCount = db.runTransaction { txn ->
                val userSnap = txn.get(userDoc)
                val chapSnap = txn.get(chapRef)
                val skillSnap = txn.get(skillRef)
                val srsSnaps = srsRefs.map { (spec, ref) -> Triple(spec, ref, txn.get(ref)) }

                val freshProfile = userSnap.toObject(UserProfile::class.java) ?: fallbackProfile
                val xpResult = ProgressRulesEngine.applySessionCompletion(
                    profile = freshProfile,
                    rawXp = xpReward,
                    completedSpeakingSession = false
                )
                txn.update(userDoc, FirestorePayloadMapper.xpProgressFields(xpResult.updatedProfile))

                applyChapterProgressWrite(
                    txn = txn,
                    uid = uid,
                    safeChapterId = safeChapterId,
                    safeLessonId = safeLessonId,
                    boundedScore = boundedScore,
                    boundedGain = boundedGain,
                    ref = chapRef,
                    snap = chapSnap
                )

                applySkillProgressWrite(
                    txn = txn,
                    uid = uid,
                    spec = skillUpdate,
                    boundedScore = boundedSkillScore,
                    ref = skillRef,
                    snap = skillSnap
                )

                var count = 0
                srsSnaps.forEach { (spec, ref, snap) ->
                    applySrsUpsertWrite(txn, uid, spec, ref, snap, nowMs)
                    count++
                }
                count
            }.await()

            Result.success(enrolledCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Atomically records a completed learning activity (Live call, Story retell, Confidence drill,
     * Game, Pronunciation drill, Writing polish, or SRS review summary):
     * - users/{uid} XP, daily cap, streak & CEFR gate
     * - optional progress/{register_skill} mastery update
     * - optional sessions/{sessionId} + turns/{turnId} + feedback/{reportId}
     * - optional srsCards/{cardId} upsert
     */
    suspend fun recordActivityCompletionOutcome(
        fallbackProfile: UserProfile,
        xpDelta: Int,
        completedSpeakingSession: Boolean = true,
        skillUpdate: SkillUpdateSpec? = null,
        sessionSpec: SessionWriteSpec? = null,
        extraSrsSpec: SrsCardUpsertSpec? = null
    ): Result<String?> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            val skillRef = skillUpdate?.let { userDoc.collection("progress").document(it.skillDocId()) }
            val srsRef = extraSrsSpec?.let { userDoc.collection("srsCards").document(it.safeCardId()) }
            val sessRef = sessionSpec?.let { userDoc.collection("sessions").document() }
            val fbRef = if (sessRef != null && sessionSpec.feedback != null) {
                userDoc.collection("feedback").document()
            } else {
                null
            }
            docPath = sessRef?.path ?: userDoc.path
            val nowMs = System.currentTimeMillis()

            val sessionId = db.runTransaction { txn ->
                val userSnap = txn.get(userDoc)
                val skillSnap = skillRef?.let { txn.get(it) }
                val srsSnap = srsRef?.let { txn.get(it) }

                val freshProfile = userSnap.toObject(UserProfile::class.java) ?: fallbackProfile
                val xpResult = ProgressRulesEngine.applySessionCompletion(
                    profile = freshProfile,
                    rawXp = xpDelta,
                    completedSpeakingSession = completedSpeakingSession
                )
                txn.update(userDoc, FirestorePayloadMapper.xpProgressFields(xpResult.updatedProfile))

                if (skillUpdate != null && skillRef != null && skillSnap != null) {
                    applySkillProgressWrite(
                        txn = txn,
                        uid = uid,
                        spec = skillUpdate,
                        boundedScore = skillUpdate.score.coerceIn(0, 100),
                        ref = skillRef,
                        snap = skillSnap
                    )
                }

                if (extraSrsSpec != null && srsRef != null && srsSnap != null) {
                    applySrsUpsertWrite(txn, uid, extraSrsSpec, srsRef, srsSnap, nowMs)
                }

                if (sessionSpec != null && sessRef != null) {
                    txn.set(sessRef, FirestorePayloadMapper.sessionPayload(uid, sessionSpec))
                    if (sessionSpec.storeTranscripts && !sessionSpec.isMinor) {
                        sessionSpec.turns.take(FirestoreLimits.MAX_SAVED_TURNS_PER_SESSION)
                            .forEachIndexed { idx, turn ->
                                if (turn.text.isNotBlank()) {
                                    val turnRef = sessRef.collection("turns").document("turn_$idx")
                                    txn.set(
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
                    if (sessionSpec.feedback != null && fbRef != null) {
                        txn.set(
                            fbRef,
                            FirestorePayloadMapper.feedbackPayload(
                                uid = uid,
                                sessionId = sessRef.id,
                                title = sessionSpec.title,
                                feedback = sessionSpec.feedback
                            )
                        )
                    }
                }
                sessRef?.id
            }.await()

            Result.success(sessionId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Atomically saves a wordbook bookmark (only creating when not already present, honoring
     * `savedWords` immutability) and optionally enrolls a paired Smart Review card.
     */
    suspend fun saveWordAndSrsCard(
        wordId: String,
        term: String,
        category: String,
        phonetic: String,
        meaning: String,
        example: String,
        srsSpec: SrsCardUpsertSpec?
    ): Result<Unit> {
        val safeId = sanitizeDocId(wordId, fallbackPrefix = "word")
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savedWords/$safeId"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            val wordRef = userDoc.collection("savedWords").document(safeId)
            val srsRef = srsSpec?.let { userDoc.collection("srsCards").document(it.safeCardId()) }
            docPath = wordRef.path
            val validCat = if (category in listOf("WORD", "IDIOM", "SLANG", "TENSE")) category else "WORD"
            val nowMs = System.currentTimeMillis()

            db.runTransaction { txn ->
                val wordSnap = txn.get(wordRef)
                val srsSnap = srsRef?.let { txn.get(it) }

                if (!wordSnap.exists()) {
                    txn.set(
                        wordRef,
                        mapOf(
                            "userId" to uid,
                            "term" to term.trim().ifBlank { "Expression" }.take(160),
                            "category" to validCat,
                            "phonetic" to phonetic.trim().take(120),
                            "meaning" to meaning.trim().ifBlank { term.trim() }.ifBlank { "Saved expression" }.take(600),
                            "example" to example.trim().take(600),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (srsSpec != null && srsRef != null && srsSnap != null) {
                    applySrsUpsertWrite(txn, uid, srsSpec, srsRef, srsSnap, nowMs)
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

    suspend fun removeSavedWord(wordId: String): Result<Unit> {
        val safeId = sanitizeDocId(wordId, fallbackPrefix = "word")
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

    // --- SM-2 Spaced Repetition Standalone Operations ---

    suspend fun upsertSrsCard(
        cardId: String,
        prompt: String,
        answer: String,
        explanation: String,
        sourceType: String,
        dueNow: Boolean = true
    ): Result<Unit> {
        val spec = SrsCardUpsertSpec(
            cardId = cardId,
            prompt = prompt,
            answer = answer,
            explanation = explanation,
            sourceType = sourceType,
            dueNow = dueNow
        )
        val safeId = spec.safeCardId()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/srsCards/$safeId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("srsCards").document(safeId)
            docPath = ref.path
            val nowMs = System.currentTimeMillis()

            db.runTransaction { txn ->
                val existing = txn.get(ref)
                applySrsUpsertWrite(txn, uid, spec, ref, existing, nowMs)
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

    // --- Paginated Export, Session Deletion & Full Data Erasure ---

    suspend fun deleteSessionAndTurns(sessionId: String): Result<Unit> {
        val safeId = sessionId.trim()
        if (safeId.isBlank()) return Result.failure(IllegalArgumentException("Missing session ID"))
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/$safeId"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            val sessRef = userDoc.collection("sessions").document(safeId)
            docPath = sessRef.path

            val (turnRefs, feedbackRefs) = coroutineScope {
                val turns = async { getAllDocRefsPaged(sessRef.collection("turns")) }
                val feedback = async {
                    getAllDocRefsPaged(
                        userDoc.collection("feedback").whereEqualTo("sessionId", safeId)
                    )
                }
                turns.await() to feedback.await()
            }

            val childRefs = turnRefs + feedbackRefs
            if (childRefs.size < FirestoreLimits.WRITE_BATCH_LIMIT) {
                val batch = db.batch()
                childRefs.forEach { batch.delete(it) }
                batch.delete(sessRef)
                batch.commit().await()
            } else {
                coroutineScope {
                    childRefs.chunked(FirestoreLimits.WRITE_BATCH_LIMIT).map { chunk ->
                        async {
                            val batch = db.batch()
                            chunk.forEach { batch.delete(it) }
                            batch.commit().await()
                        }
                    }.awaitAll()
                }
                sessRef.delete().await()
            }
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

            val data = coroutineScope {
                val profile = async { userDoc.get().await() }
                val progress = async { getAllDocsPaged(userDoc.collection("progress")) }
                val chapters = async { getAllDocsPaged(userDoc.collection("chapterProgress")) }
                val savedWords = async { getAllDocsPaged(userDoc.collection("savedWords")) }
                val srs = async { getAllDocsPaged(userDoc.collection("srsCards")) }
                val sessions = async { getAllDocsPaged(userDoc.collection("sessions")) }
                val feedback = async { getAllDocsPaged(userDoc.collection("feedback")) }
                val consents = async { getAllDocsPaged(userDoc.collection("consents")) }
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

            val root = JSONObject().apply {
                put("exportedAt", Date().toString())
                put("app", "SpeakX")
                put("profile", JSONObject(data.profile.data ?: emptyMap<String, Any>()))
                put("progressCount", data.progress.size)
                put("chaptersStartedCount", data.chapters.size)
                put("savedWordbookCount", data.savedWords.size)
                put("srsReviewCardsCount", data.srs.size)
                put("sessionsCount", data.sessions.size)
                put("consents", JSONArray().apply {
                    data.consents.forEach { d ->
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
                    data.feedback.forEach { d ->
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

            val sessionRefs = getAllDocRefsPaged(userDoc.collection("sessions"))

            val turnRefs = coroutineScope {
                sessionRefs.map { sessRef ->
                    async { getAllDocRefsPaged(sessRef.collection("turns")) }
                }.awaitAll().flatten()
            }

            val subDocRefs = coroutineScope {
                listOf("progress", "chapterProgress", "savedWords", "srsCards", "dailyTasks", "feedback", "consents")
                    .map { sub ->
                        async { getAllDocRefsPaged(userDoc.collection(sub)) }
                    }.awaitAll().flatten()
            }

            val allRefs = turnRefs + sessionRefs + subDocRefs

            coroutineScope {
                allRefs.chunked(FirestoreLimits.WRITE_BATCH_LIMIT).map { chunk ->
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

    // --- Private Helpers ---

    private fun buildSavedWordsQuery(uid: String, categoryFilter: String?): Query {
        var query: Query = db.collection("users").document(uid).collection("savedWords")
        val validCat = categoryFilter?.takeIf { it in listOf("WORD", "IDIOM", "SLANG", "TENSE") }
        if (validCat != null) {
            query = query.whereEqualTo("category", validCat)
        }
        return query.orderBy("createdAt", Query.Direction.DESCENDING)
    }

    private fun buildSessionsQuery(uid: String, sessionTypeFilter: String?): Query {
        var query: Query = db.collection("users").document(uid).collection("sessions")
        val validType = sessionTypeFilter?.takeIf {
            it in listOf("CONVERSATION", "LESSON", "PRONUNCIATION", "GAME", "CONFIDENCE", "READING", "REVIEW")
        }
        if (validType != null) {
            query = query.whereEqualTo("sessionType", validType)
        }
        return query.orderBy("createdAt", Query.Direction.DESCENDING)
    }

    private fun sanitizeDocId(rawId: String, fallbackPrefix: String): String =
        rawId.lowercase()
            .replace(Regex("[^a-z0-9_\\-]"), "_")
            .trim('_')
            .ifBlank { "${fallbackPrefix}_${System.currentTimeMillis()}" }
            .take(100)

    private fun sanitizeProfileUpdates(
        fields: Map<String, Any>,
        enforceMinorSafety: Boolean
    ): MutableMap<String, Any> {
        val sanitized = fields.toMutableMap()
        if ((sanitized["isMinor"] as? Boolean) == true || enforceMinorSafety) {
            sanitized["storeTranscripts"] = false
            sanitized["analyticsOptIn"] = false
        }
        sanitized["updatedAt"] = FieldValue.serverTimestamp()
        return sanitized
    }

    private fun readFreshUserProfile(
        txn: Transaction,
        userRef: DocumentReference,
        fallback: UserProfile
    ): UserProfile {
        val snap = txn.get(userRef)
        return snap.toObject(UserProfile::class.java) ?: fallback
    }

    private fun applyChapterProgressWrite(
        txn: Transaction,
        uid: String,
        safeChapterId: String,
        safeLessonId: String,
        boundedScore: Int,
        boundedGain: Int,
        ref: DocumentReference,
        snap: DocumentSnapshot
    ) {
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
    }

    private fun applySkillProgressWrite(
        txn: Transaction,
        uid: String,
        spec: SkillUpdateSpec,
        boundedScore: Int,
        ref: DocumentReference,
        snap: DocumentSnapshot
    ) {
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
                    "register" to spec.register.take(50),
                    "skill" to spec.skill.take(50),
                    "masteryScore" to boundedScore,
                    "attempts" to 1,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
    }

    private fun applySrsUpsertWrite(
        txn: Transaction,
        uid: String,
        spec: SrsCardUpsertSpec,
        ref: DocumentReference,
        existing: DocumentSnapshot,
        nowMs: Long
    ) {
        if (existing.exists()) {
            txn.update(ref, FirestorePayloadMapper.srsUpdatePayload(spec, nowMs))
        } else {
            txn.set(ref, FirestorePayloadMapper.srsCreatePayload(uid, spec, nowMs))
        }
    }

    private suspend fun getAllDocsPaged(query: Query): List<DocumentSnapshot> {
        val pageSize = FirestoreLimits.EXPORT_DELETE_PAGE_SIZE.toLong()
        val collected = mutableListOf<DocumentSnapshot>()
        var cursor: DocumentSnapshot? = null
        while (true) {
            var q = query.limit(pageSize)
            if (cursor != null) {
                q = q.startAfter(cursor)
            }
            val docs = q.get().await().documents
            if (docs.isEmpty()) break
            collected.addAll(docs)
            if (docs.size < pageSize) break
            cursor = docs.last()
        }
        return collected
    }

    private suspend fun getAllDocRefsPaged(query: Query): List<DocumentReference> =
        getAllDocsPaged(query).map { it.reference }

    private suspend fun getAllDocRefsPaged(collection: CollectionReference): List<DocumentReference> =
        getAllDocRefsPaged(collection as Query)

    private fun propagateFirestoreError(
        error: Throwable,
        uid: String,
        operationType: OperationType,
        path: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, operationType, path)
        }
        throw (firestoreError ?: error)
    }

    private data class ExportSnapshots(
        val profile: DocumentSnapshot,
        val progress: List<DocumentSnapshot>,
        val chapters: List<DocumentSnapshot>,
        val savedWords: List<DocumentSnapshot>,
        val srs: List<DocumentSnapshot>,
        val sessions: List<DocumentSnapshot>,
        val feedback: List<DocumentSnapshot>,
        val consents: List<DocumentSnapshot>
    )
}
