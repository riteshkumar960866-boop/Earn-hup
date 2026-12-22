package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EarnHubRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun isBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
    }

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // --- REAL-TIME STREAMS ---

    fun observeAppConfig(): Flow<AppConfig> = flow {
        val uid = requireUserId()
        val path = "app_config/$APP_CONFIG_DOC_ID"
        emitAll(
            db.collection("app_config").document(APP_CONFIG_DOC_ID)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AppConfig::class.java, estimate) ?: AppConfig()
                    } else {
                        AppConfig()
                    }
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeAdminStatus(userId: String): Flow<Boolean> = flow {
        if (isBootstrappedAdmin()) {
            emit(true)
            return@flow
        }
        val uid = requireUserId()
        if (uid != userId) {
            emit(false)
            return@flow
        }
        val path = "admins/$userId"
        emitAll(
            db.collection("admins").document(userId)
                .snapshots()
                .map { it.exists() }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    emit(false)
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, estimate)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeActiveTasks(): Flow<List<EarningTask>> = flow {
        val uid = requireUserId()
        val path = "tasks"
        emitAll(
            db.collection("tasks")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(EarningTask::class.java, estimate)
                        .sortedByDescending { it.rewardCoins }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMyClaims(userId: String): Flow<List<TaskClaim>> = flow {
        val uid = requireUserId()
        val path = "claims"
        emitAll(
            db.collection("claims")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TaskClaim::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMyWithdrawals(userId: String): Flow<List<WithdrawalRequest>> = flow {
        val uid = requireUserId()
        val path = "withdrawals"
        emitAll(
            db.collection("withdrawals")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMyTransactions(userId: String): Flow<List<CoinTransaction>> = flow {
        val uid = requireUserId()
        val path = "transactions"
        emitAll(
            db.collection("transactions")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CoinTransaction::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    // --- ADMIN STREAMS ---

    fun observeAllTasks(): Flow<List<EarningTask>> = flow {
        val uid = requireUserId()
        val path = "tasks"
        emitAll(
            db.collection("tasks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(EarningTask::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, estimate)
                        .sortedByDescending { it.coins }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAllClaims(): Flow<List<TaskClaim>> = flow {
        val uid = requireUserId()
        val path = "claims"
        emitAll(
            db.collection("claims")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TaskClaim::class.java, estimate)
                        .sortedWith(
                            compareBy<TaskClaim> { if (it.statusEnum == ClaimStatus.PENDING) 0 else 1 }
                                .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAllWithdrawals(): Flow<List<WithdrawalRequest>> = flow {
        val uid = requireUserId()
        val path = "withdrawals"
        emitAll(
            db.collection("withdrawals")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, estimate)
                        .sortedWith(
                            compareBy<WithdrawalRequest> { if (it.statusEnum == ClaimStatus.PENDING) 0 else 1 }
                                .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAllAdmins(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        val path = "admins"
        emitAll(
            db.collection("admins")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    // --- USER MUTATIONS ---

    suspend fun ensureUserProfile(): Result<Unit> {
        var path = "users"
        return try {
            val user = auth.currentUser ?: error("Not signed in.")
            val uid = user.uid
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val snap = userRef.get().await()
            if (!snap.exists()) {
                val safeName = (user.displayName?.trim().takeUnless { it.isNullOrBlank() }
                    ?: user.email?.substringBefore("@") ?: "Member").take(80)
                val safeEmail = user.email.orEmpty().take(120)
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "coins" to 0L,
                    "totalEarned" to 0L,
                    "totalWithdrawn" to 0L,
                    "tasksCompleted" to 0L,
                    "accountStatus" to AccountStatus.ACTIVE.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val photo = user.photoUrl?.toString()?.take(500)
                if (!photo.isNullOrBlank()) {
                    payload["photoUrl"] = photo
                }
                userRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOwnProfile(displayName: String, payoutNote: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty." }
            val cleanPayout = payoutNote.trim().take(120)
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            userRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "payoutNote" to cleanPayout,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimDailyBonus(bonusCoins: Long): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(bonusCoins > 0L) { "Daily bonus is currently set to 0 by Admin." }
            val today = todayDateKey()
            val userRef = db.collection("users").document(uid)
            val txRef = db.collection("transactions").document()
            path = userRef.path
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "coins" to FieldValue.increment(bonusCoins),
                    "totalEarned" to FieldValue.increment(bonusCoins),
                    "lastCheckInDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to TransactionType.DAILY_BONUS.name,
                    "title" to "Daily Check-In Bonus",
                    "coinsDelta" to bonusCoins,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitTaskClaim(
        task: EarningTask,
        profile: UserProfile,
        proofNote: String
    ): Result<Boolean> {
        var path = "claims"
        return try {
            val uid = requireUserId()
            require(task.id.isNotBlank()) { "Invalid task reference." }
            require(task.active) { "This task is currently paused." }
            val claimId = "${uid}_${task.id}"
            val claimRef = db.collection("claims").document(claimId)
            path = claimRef.path
            val cleanProof = proofNote.trim().take(300)
            val claimStatus = if (task.autoApprove) ClaimStatus.APPROVED.name else ClaimStatus.PENDING.name
            val claimPayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "userEmail" to profile.email.take(120),
                "userName" to profile.displayName.ifBlank { "Member" }.take(80),
                "taskId" to task.id,
                "taskTitle" to task.title.take(80),
                "rewardCoins" to task.rewardCoins,
                "status" to claimStatus,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanProof.isNotBlank()) {
                claimPayload["proofNote"] = cleanProof
            }

            val batch = db.batch()
            batch.set(claimRef, claimPayload)
            if (task.autoApprove) {
                val userRef = db.collection("users").document(uid)
                val txRef = db.collection("transactions").document()
                batch.update(
                    userRef,
                    mapOf(
                        "coins" to FieldValue.increment(task.rewardCoins),
                        "totalEarned" to FieldValue.increment(task.rewardCoins),
                        "tasksCompleted" to FieldValue.increment(1L),
                        "lastClaimId" to claimId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to TransactionType.TASK_REWARD.name,
                        "title" to task.title.take(100),
                        "coinsDelta" to task.rewardCoins,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(task.autoApprove)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestWithdrawal(
        profile: UserProfile,
        coins: Long,
        method: PayoutMethod,
        destination: String,
        minWithdrawalCoins: Long
    ): Result<Unit> {
        var path = "withdrawals"
        return try {
            val uid = requireUserId()
            val cleanDest = destination.trim().take(120)
            require(cleanDest.length >= 3) { "Enter a valid ${method.displayLabel} destination." }
            require(coins >= minWithdrawalCoins) { "Minimum withdrawal is $minWithdrawalCoins coins." }
            require(coins <= profile.coins) { "Insufficient coin balance." }

            val withdrawalRef = db.collection("withdrawals").document()
            val userRef = db.collection("users").document(uid)
            val txRef = db.collection("transactions").document()
            path = withdrawalRef.path

            val batch = db.batch()
            batch.set(
                withdrawalRef,
                mapOf(
                    "userId" to uid,
                    "userEmail" to profile.email.take(120),
                    "userName" to profile.displayName.ifBlank { "Member" }.take(80),
                    "coins" to coins,
                    "payoutMethod" to method.name,
                    "payoutDestination" to cleanDest,
                    "status" to ClaimStatus.PENDING.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "coins" to FieldValue.increment(-coins),
                    "lastWithdrawalId" to withdrawalRef.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to TransactionType.WITHDRAWAL_REQUEST.name,
                    "title" to "Withdrawal via ${method.displayLabel}",
                    "coinsDelta" to -coins,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN MUTATIONS ---

    suspend fun ensureDefaultAppConfig(): Result<Unit> {
        val path = "app_config/$APP_CONFIG_DOC_ID"
        return try {
            val docRef = db.collection("app_config").document(APP_CONFIG_DOC_ID)
            if (!docRef.get().await().exists()) {
                docRef.set(
                    mapOf(
                        "appName" to "EarnHub",
                        "announcement" to "Welcome to EarnHub! Complete daily tasks and check in for bonus coins.",
                        "coinRatePerUnit" to 10.0,
                        "currencySymbol" to "₹",
                        "minWithdrawalCoins" to 100L,
                        "dailyBonusCoins" to 25L,
                        "maintenanceMode" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAppConfig(config: AppConfig): Result<Unit> {
        val path = "app_config/$APP_CONFIG_DOC_ID"
        return try {
            requireUserId()
            val cleanName = config.appName.trim().take(50).ifEmpty { "EarnHub" }
            val cleanCurrency = config.currencySymbol.trim().take(6).ifEmpty { "₹" }
            val cleanAnnouncement = config.announcement.trim().take(300)
            require(config.coinRatePerUnit > 0.0 && config.coinRatePerUnit <= 100000.0) {
                "Coin rate must be between 1 and 100,000."
            }
            require(config.minWithdrawalCoins in 1L..1_000_000L) {
                "Minimum withdrawal must be at least 1 coin."
            }
            require(config.dailyBonusCoins in 0L..10_000L) {
                "Daily bonus must be between 0 and 10,000 coins."
            }
            db.collection("app_config").document(APP_CONFIG_DOC_ID).set(
                mapOf(
                    "appName" to cleanName,
                    "announcement" to cleanAnnouncement,
                    "coinRatePerUnit" to config.coinRatePerUnit,
                    "currencySymbol" to cleanCurrency,
                    "minWithdrawalCoins" to config.minWithdrawalCoins,
                    "dailyBonusCoins" to config.dailyBonusCoins,
                    "maintenanceMode" to config.maintenanceMode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertTask(task: EarningTask): Result<Unit> {
        var path = "tasks"
        return try {
            val uid = requireUserId()
            val cleanTitle = task.title.trim().take(80)
            val cleanDesc = task.description.trim().take(400)
            val cleanAction = task.actionLabel.trim().take(30).ifEmpty { "Claim Task" }
            val cleanUrl = task.externalUrl.trim().take(300)
            require(cleanTitle.length >= 3) { "Task title must be at least 3 characters." }
            require(cleanDesc.length >= 5) { "Task description must be at least 5 characters." }
            require(task.rewardCoins in 1L..10_000L) { "Reward must be between 1 and 10,000 coins." }
            if (cleanUrl.isNotBlank()) {
                require(cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://")) {
                    "URL must start with https:// or http://"
                }
            }

            if (task.id.isBlank()) {
                val docRef = db.collection("tasks").document()
                path = docRef.path
                val payload = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "category" to task.categoryEnum.name,
                    "rewardCoins" to task.rewardCoins,
                    "actionLabel" to cleanAction,
                    "active" to task.active,
                    "autoApprove" to task.autoApprove,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanUrl.isNotBlank()) payload["externalUrl"] = cleanUrl
                docRef.set(payload).await()
            } else {
                val docRef = db.collection("tasks").document(task.id)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "description" to cleanDesc,
                        "category" to task.categoryEnum.name,
                        "rewardCoins" to task.rewardCoins,
                        "actionLabel" to cleanAction,
                        "externalUrl" to cleanUrl,
                        "active" to task.active,
                        "autoApprove" to task.autoApprove,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskActive(taskId: String, active: Boolean): Result<Unit> {
        val path = "tasks/$taskId"
        return try {
            requireUserId()
            db.collection("tasks").document(taskId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        val path = "tasks/$taskId"
        return try {
            requireUserId()
            db.collection("tasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedStarterTasks(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val starters = listOf(
                mapOf(
                    "title" to "Quick Welcome Check-In",
                    "description" to "Tap claim to unlock your instant starter reward and explore EarnHub.",
                    "category" to TaskCategory.DAILY.name,
                    "rewardCoins" to 50L,
                    "actionLabel" to "Claim Bonus",
                    "active" to true,
                    "autoApprove" to true
                ),
                mapOf(
                    "title" to "Daily Knowledge Quiz",
                    "description" to "Answer: What is 15 × 4? Submit your answer note for instant admin review.",
                    "category" to TaskCategory.QUIZ.name,
                    "rewardCoins" to 40L,
                    "actionLabel" to "Submit Answer",
                    "active" to true,
                    "autoApprove" to false
                ),
                mapOf(
                    "title" to "Watch Promo Spotlight",
                    "description" to "Complete a quick spotlight check and collect your watch reward coins.",
                    "category" to TaskCategory.WATCH.name,
                    "rewardCoins" to 30L,
                    "actionLabel" to "Watch & Claim",
                    "active" to true,
                    "autoApprove" to true
                ),
                mapOf(
                    "title" to "Share Feedback Survey",
                    "description" to "Tell the admin which task category you want to see more of this week.",
                    "category" to TaskCategory.SURVEY.name,
                    "rewardCoins" to 60L,
                    "actionLabel" to "Submit Note",
                    "active" to true,
                    "autoApprove" to false
                )
            )
            val batch = db.batch()
            starters.forEach { raw ->
                val ref = db.collection("tasks").document()
                val payload = raw.toMutableMap<String, Any>()
                payload["createdBy"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                payload["updatedAt"] = FieldValue.serverTimestamp()
                batch.set(ref, payload)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "tasks")
            Result.failure(e)
        }
    }

    suspend fun reviewClaim(
        claim: TaskClaim,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        val path = "claims/${claim.id}"
        return try {
            requireUserId()
            require(claim.statusEnum == ClaimStatus.PENDING) { "Claim has already been reviewed." }
            val cleanNote = adminNote.trim().take(200)
            val claimRef = db.collection("claims").document(claim.id)
            val batch = db.batch()
            batch.update(
                claimRef,
                mapOf(
                    "status" to if (approve) ClaimStatus.APPROVED.name else ClaimStatus.REJECTED.name,
                    "adminNote" to cleanNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approve) {
                val userRef = db.collection("users").document(claim.userId)
                val txRef = db.collection("transactions").document()
                batch.update(
                    userRef,
                    mapOf(
                        "coins" to FieldValue.increment(claim.rewardCoins),
                        "totalEarned" to FieldValue.increment(claim.rewardCoins),
                        "tasksCompleted" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    txRef,
                    mapOf(
                        "userId" to claim.userId,
                        "type" to TransactionType.TASK_REWARD.name,
                        "title" to claim.taskTitle.take(100),
                        "coinsDelta" to claim.rewardCoins,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewWithdrawal(
        request: WithdrawalRequest,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        val path = "withdrawals/${request.id}"
        return try {
            requireUserId()
            require(request.statusEnum == ClaimStatus.PENDING) { "Withdrawal already processed." }
            val cleanNote = adminNote.trim().take(200)
            val wRef = db.collection("withdrawals").document(request.id)
            val userRef = db.collection("users").document(request.userId)
            val batch = db.batch()
            batch.update(
                wRef,
                mapOf(
                    "status" to if (approve) ClaimStatus.APPROVED.name else ClaimStatus.REJECTED.name,
                    "adminNote" to cleanNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approve) {
                batch.update(
                    userRef,
                    mapOf(
                        "totalWithdrawn" to FieldValue.increment(request.coins),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val txRef = db.collection("transactions").document()
                batch.update(
                    userRef,
                    mapOf(
                        "coins" to FieldValue.increment(request.coins),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    txRef,
                    mapOf(
                        "userId" to request.userId,
                        "type" to TransactionType.WITHDRAWAL_REFUND.name,
                        "title" to "Refund: ${request.methodEnum.displayLabel} withdrawal rejected",
                        "coinsDelta" to request.coins,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adjustUserCoins(
        user: UserProfile,
        delta: Long,
        reason: String
    ): Result<Unit> {
        val targetUid = user.effectiveId
        val path = "users/$targetUid"
        return try {
            requireUserId()
            require(delta != 0L) { "Adjustment amount must be non-zero." }
            val newBalance = (user.coins + delta).coerceAtLeast(0L)
            val actualDelta = newBalance - user.coins
            val cleanReason = reason.trim().take(80).ifEmpty { "Admin balance adjustment" }
            val userRef = db.collection("users").document(targetUid)
            val txRef = db.collection("transactions").document()
            val batch = db.batch()
            val updates = mutableMapOf<String, Any>(
                "coins" to newBalance,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (actualDelta > 0L) {
                updates["totalEarned"] = FieldValue.increment(actualDelta)
            }
            batch.update(userRef, updates)
            batch.set(
                txRef,
                mapOf(
                    "userId" to targetUid,
                    "type" to TransactionType.ADMIN_ADJUSTMENT.name,
                    "title" to cleanReason,
                    "coinsDelta" to actualDelta,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setUserStatus(targetUid: String, status: AccountStatus): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireUserId()
            db.collection("users").document(targetUid).update(
                mapOf(
                    "accountStatus" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setAdminRole(targetUser: UserProfile, grant: Boolean): Result<Unit> {
        val targetUid = targetUser.effectiveId
        val path = "admins/$targetUid"
        return try {
            val uid = requireUserId()
            if (grant) {
                db.collection("admins").document(targetUid).set(
                    mapOf(
                        "email" to targetUser.email.take(120),
                        "addedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                db.collection("admins").document(targetUid).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun logStreamError(
        error: Throwable,
        op: OperationType,
        path: String,
        subscribedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == subscribedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
