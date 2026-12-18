package com.example.billing

import com.example.model.UserProfile

enum class PlanTier(val displayName: String, val dailyVoiceMinutesCap: Int) {
    FREE("Free Core", 15),
    PLUS("SpeakX Plus", 90);

    companion object {
        fun safeValueOf(raw: String?): PlanTier = when (raw?.lowercase()) {
            "plus" -> PLUS
            else -> FREE
        }
    }
}

enum class EntitlementStatus {
    FREE,
    ACTIVE,
    GRACE_PERIOD,
    ON_HOLD,
    PAUSED,
    CANCELED,
    REVOKED,
    EXPIRED,
    PENDING;

    companion object {
        fun safeValueOf(raw: String?): EntitlementStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FREE
    }
}

data class UserEntitlement(
    val tier: PlanTier = PlanTier.FREE,
    val status: EntitlementStatus = EntitlementStatus.FREE,
    val dailyVoiceMinutesCap: Int = PlanTier.FREE.dailyVoiceMinutesCap,
    val productId: String = "",
    val expiryTimeEpochMs: Long = 0L,
    val autoRenewing: Boolean = false
) {
    val isPlusActive: Boolean
        get() = tier == PlanTier.PLUS &&
            (status == EntitlementStatus.ACTIVE || status == EntitlementStatus.GRACE_PERIOD)
}

object BillingEntitlements {
    const val PLAY_SUBSCRIPTIONS_URL = "https://play.google.com/store/account/subscriptions"
    const val PLUS_MONTHLY_PRODUCT_ID = "speakx_plus_monthly"
    const val PRICE_PLACEHOLDER_LABEL = "Price shown in Google Play"

    fun canShowPaywall(
        profile: UserProfile,
        completedSessionsCount: Int,
        entitlement: UserEntitlement
    ): Boolean {
        if (profile.isMinor) return false
        if (entitlement.isPlusActive) return false
        return completedSessionsCount >= 1
    }

    fun fromFirestoreMap(map: Map<String, Any>?): UserEntitlement {
        if (map == null) return UserEntitlement()
        val status = EntitlementStatus.safeValueOf(map["status"] as? String)
        val rawTier = PlanTier.safeValueOf(map["tier"] as? String)
        val activePlus = rawTier == PlanTier.PLUS &&
            (status == EntitlementStatus.ACTIVE || status == EntitlementStatus.GRACE_PERIOD)
        val effectiveTier = if (activePlus) PlanTier.PLUS else PlanTier.FREE
        val cap = (map["dailyVoiceMinutesCap"] as? Number)?.toInt()
            ?: effectiveTier.dailyVoiceMinutesCap
        return UserEntitlement(
            tier = effectiveTier,
            status = status,
            dailyVoiceMinutesCap = if (activePlus) cap else PlanTier.FREE.dailyVoiceMinutesCap,
            productId = (map["productId"] as? String).orEmpty(),
            expiryTimeEpochMs = (map["expiryTimeEpochMs"] as? Number)?.toLong() ?: 0L,
            autoRenewing = (map["autoRenewing"] as? Boolean) ?: false
        )
    }

    fun isVoiceQuotaExceeded(
        usedVoiceSecondsToday: Int,
        entitlement: UserEntitlement
    ): Boolean = usedVoiceSecondsToday >= entitlement.dailyVoiceMinutesCap * 60
}
