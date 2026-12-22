package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_ADMIN_EMAIL = "shopbc2@gmail.com"
const val APP_CONFIG_DOC_ID = "global"

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class TaskCategory(val displayLabel: String) {
    WATCH("Watch"),
    QUIZ("Quiz"),
    SURVEY("Survey"),
    SOCIAL("Social"),
    DAILY("Daily"),
    REFERRAL("Referral");

    companion object {
        fun fromRaw(raw: String): TaskCategory =
            entries.firstOrNull { it.name == raw.uppercase() } ?: SURVEY
    }
}

enum class ClaimStatus(val displayLabel: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String): ClaimStatus =
            entries.firstOrNull { it.name == raw.uppercase() } ?: PENDING
    }
}

enum class PayoutMethod(val displayLabel: String, val hint: String) {
    UPI("UPI", "yourname@upi"),
    PAYPAL("PayPal", "you@example.com"),
    BANK("Bank", "Account & IFSC"),
    GIFT_CARD("Gift Card", "Delivery email");

    companion object {
        fun fromRaw(raw: String): PayoutMethod =
            entries.firstOrNull { it.name == raw.uppercase() } ?: UPI
    }
}

enum class AccountStatus(val displayLabel: String) {
    ACTIVE("Active"),
    SUSPENDED("Suspended");

    companion object {
        fun fromRaw(raw: String): AccountStatus =
            entries.firstOrNull { it.name == raw.uppercase() } ?: ACTIVE
    }
}

enum class TransactionType(val displayLabel: String) {
    DAILY_BONUS("Daily Bonus"),
    TASK_REWARD("Task Reward"),
    WITHDRAWAL_REQUEST("Withdrawal"),
    WITHDRAWAL_REFUND("Refund"),
    ADMIN_ADJUSTMENT("Admin Adjustment");

    companion object {
        fun fromRaw(raw: String): TransactionType =
            entries.firstOrNull { it.name == raw.uppercase() } ?: ADMIN_ADJUSTMENT
    }
}

@Keep
@IgnoreExtraProperties
data class AppConfig(
    val appName: String = "EarnHub",
    val announcement: String = "Complete daily tasks and check in every day to earn coins.",
    val coinRatePerUnit: Double = 10.0,
    val currencySymbol: String = "₹",
    val minWithdrawalCoins: Long = 100L,
    val dailyBonusCoins: Long = 25L,
    val maintenanceMode: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val coins: Long = 0L,
    val totalEarned: Long = 0L,
    val totalWithdrawn: Long = 0L,
    val tasksCompleted: Long = 0L,
    val accountStatus: String = AccountStatus.ACTIVE.name,
    val lastCheckInDate: String = "",
    val payoutNote: String = "",
    val lastClaimId: String = "",
    val lastWithdrawalId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: AccountStatus get() = AccountStatus.fromRaw(accountStatus)
    val effectiveId: String get() = id.ifBlank { userId }
}

@Keep
@IgnoreExtraProperties
data class EarningTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = TaskCategory.SURVEY.name,
    val rewardCoins: Long = 10L,
    val actionLabel: String = "Claim Task",
    val externalUrl: String = "",
    val active: Boolean = true,
    val autoApprove: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: TaskCategory get() = TaskCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class TaskClaim(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val userName: String = "",
    val taskId: String = "",
    val taskTitle: String = "",
    val rewardCoins: Long = 0L,
    val proofNote: String = "",
    val status: String = ClaimStatus.PENDING.name,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: ClaimStatus get() = ClaimStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val userName: String = "",
    val coins: Long = 0L,
    val payoutMethod: String = PayoutMethod.UPI.name,
    val payoutDestination: String = "",
    val status: String = ClaimStatus.PENDING.name,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: ClaimStatus get() = ClaimStatus.fromRaw(status)
    val methodEnum: PayoutMethod get() = PayoutMethod.fromRaw(payoutMethod)
}

@Keep
@IgnoreExtraProperties
data class CoinTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = TransactionType.ADMIN_ADJUSTMENT.name,
    val title: String = "",
    val coinsDelta: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val typeEnum: TransactionType get() = TransactionType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val email: String = "",
    val addedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
