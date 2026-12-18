package com.example.billing

import com.example.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BillingEntitlementsTest {

    @Test
    fun canShowPaywall_blocksMinorsActivePlusAndZeroSessionLearners() {
        val minor = UserProfile(userId = "m1", isMinor = true)
        val newAdult = UserProfile(userId = "a1", isMinor = false)
        val activePlus = UserEntitlement(tier = PlanTier.PLUS, status = EntitlementStatus.ACTIVE)

        assertFalse(BillingEntitlements.canShowPaywall(minor, completedSessionsCount = 5, UserEntitlement()))
        assertFalse(BillingEntitlements.canShowPaywall(newAdult, completedSessionsCount = 0, UserEntitlement()))
        assertFalse(BillingEntitlements.canShowPaywall(newAdult, completedSessionsCount = 5, activePlus))
        assertTrue(BillingEntitlements.canShowPaywall(newAdult, completedSessionsCount = 1, UserEntitlement()))
    }

    @Test
    fun fromFirestoreMap_mapsPlayStatesToCapsAccurately() {
        val active = BillingEntitlements.fromFirestoreMap(
            mapOf("tier" to "plus", "status" to "ACTIVE", "dailyVoiceMinutesCap" to 90)
        )
        assertTrue(active.isPlusActive)
        assertEquals(90, active.dailyVoiceMinutesCap)

        val revoked = BillingEntitlements.fromFirestoreMap(
            mapOf("tier" to "plus", "status" to "REVOKED", "dailyVoiceMinutesCap" to 90)
        )
        assertFalse(revoked.isPlusActive)
        assertEquals(PlanTier.FREE, revoked.tier)
        assertEquals(15, revoked.dailyVoiceMinutesCap)
        assertTrue(BillingEntitlements.isVoiceQuotaExceeded(15 * 60, revoked))
    }
}
