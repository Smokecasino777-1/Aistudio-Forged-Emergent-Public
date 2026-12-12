package com.example.billing

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.BuildConfig
import com.example.data.AllowanceManager
import com.example.data.BillingCycle
import com.example.data.SubscriptionPlan
import com.example.data.TokenPackage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RevenueCatPaymentsCatalogTest {

    @Test
    fun subscriptionPlansMatchRevenueCatDefaultOfferingAndPrices() {
        assertEquals("default", SubscriptionPlan.REVENUECAT_OFFERING_DEFAULT)

        // Pro Plus
        assertEquals(9.99, SubscriptionPlan.PRO_9_99.priceUsd, 0.001)
        assertEquals(94.99, SubscriptionPlan.PRO_9_99.yearlyPriceUsd, 0.001)
        assertEquals("pro_plus", SubscriptionPlan.PRO_9_99.revenueCatEntitlementId)
        assertEquals("\$rc_monthly", SubscriptionPlan.PRO_9_99.revenueCatPackageIdFor(BillingCycle.MONTHLY))
        assertEquals("\$rc_annual", SubscriptionPlan.PRO_9_99.revenueCatPackageIdFor(BillingCycle.YEARLY))
        assertTrue(SubscriptionPlan.PRO_9_99.supportsYearly)

        // Creator Pro
        assertEquals(49.99, SubscriptionPlan.CREATOR_PRO_49_99.priceUsd, 0.001)
        assertEquals(479.99, SubscriptionPlan.CREATOR_PRO_49_99.yearlyPriceUsd, 0.001)
        assertEquals("creator_pro", SubscriptionPlan.CREATOR_PRO_49_99.revenueCatEntitlementId)
        assertEquals("creator_monthly", SubscriptionPlan.CREATOR_PRO_49_99.revenueCatPackageIdFor(BillingCycle.MONTHLY))
        assertEquals("creator_annual", SubscriptionPlan.CREATOR_PRO_49_99.revenueCatPackageIdFor(BillingCycle.YEARLY))
        assertTrue(SubscriptionPlan.CREATOR_PRO_49_99.supportsYearly)

        // Enterprise Sovereign (Monthly only due to Google Play $999.99 cap)
        assertEquals(199.99, SubscriptionPlan.ENTERPRISE_199_99.priceUsd, 0.001)
        assertEquals(0.0, SubscriptionPlan.ENTERPRISE_199_99.yearlyPriceUsd, 0.001)
        assertEquals("enterprise", SubscriptionPlan.ENTERPRISE_199_99.revenueCatEntitlementId)
        assertEquals("enterprise_monthly", SubscriptionPlan.ENTERPRISE_199_99.revenueCatPackageIdFor(BillingCycle.MONTHLY))
        assertEquals("enterprise_monthly", SubscriptionPlan.ENTERPRISE_199_99.revenueCatPackageIdFor(BillingCycle.YEARLY))
        assertNull(SubscriptionPlan.ENTERPRISE_199_99.revenueCatAnnualPackageId)
        assertFalse(SubscriptionPlan.ENTERPRISE_199_99.supportsYearly)
        assertEquals(BillingCycle.MONTHLY, SubscriptionPlan.ENTERPRISE_199_99.effectiveCycle(BillingCycle.YEARLY))
        assertEquals(0, SubscriptionPlan.ENTERPRISE_199_99.yearlyBonusCredits)
    }

    @Test
    fun entitlementResolutionRespectsTierPriority() {
        assertEquals(SubscriptionPlan.FREE, SubscriptionPlan.resolveFromActiveEntitlements(emptySet()))
        assertEquals(SubscriptionPlan.PRO_9_99, SubscriptionPlan.resolveFromActiveEntitlements(setOf("pro_plus")))
        assertEquals(
            SubscriptionPlan.CREATOR_PRO_49_99,
            SubscriptionPlan.resolveFromActiveEntitlements(setOf("pro_plus", "creator_pro"))
        )
        assertEquals(
            SubscriptionPlan.ENTERPRISE_199_99,
            SubscriptionPlan.resolveFromActiveEntitlements(setOf("pro_plus", "creator_pro", "enterprise"))
        )
    }

    @Test
    fun allElevenConsumableCreditPacksMatchSpecAndDeduplicateTransactions() {
        val expected = listOf(
            Triple("tokens_50", 50, 2.99),
            Triple("tokens_100", 100, 5.00),
            Triple("tokens_200", 200, 9.99),
            Triple("tokens_450", 450, 20.00),
            Triple("tokens_1000", 1000, 39.99),
            Triple("tokens_1200", 1200, 50.00),
            Triple("tokens_2000", 2000, 75.00),
            Triple("tokens_3000", 3000, 100.00),
            Triple("tokens_8500", 8500, 250.00),
            Triple("tokens_14000", 14000, 375.00),
            Triple("tokens_20000", 20000, 500.00)
        )

        assertEquals(11, TokenPackage.entries.size)
        expected.forEach { (id, tokens, price) ->
            val pkg = TokenPackage.fromId(id)
            assertNotNull("Expected TokenPackage for $id", pkg)
            assertEquals(id, pkg!!.revenueCatPackageId)
            assertEquals(tokens, pkg.tokens)
            assertEquals(price, pkg.priceUsd, 0.001)
        }

        val context = ApplicationProvider.getApplicationContext<Context>()
        val allowance = AllowanceManager(context)
        val startSparks = allowance.state.value.sparkTokens

        allowance.purchaseTokenPackage(TokenPackage.SPARKS_450, externalTransactionId = "GPA.TEST-001")
        assertEquals(startSparks + 450, allowance.state.value.sparkTokens)

        // Duplicate transaction ID must NOT double-credit
        allowance.purchaseTokenPackage(TokenPackage.SPARKS_450, externalTransactionId = "GPA.TEST-001")
        assertEquals(startSparks + 450, allowance.state.value.sparkTokens)
    }

    @Test
    fun buildConfigMatchesVersion157AndPackageId() {
        assertEquals("app.emergent.fierceforgeios2c75fc60", BuildConfig.APPLICATION_ID)
        assertEquals(157, BuildConfig.VERSION_CODE)
        assertEquals("1.0.31", BuildConfig.VERSION_NAME)
        assertNotNull(BuildConfig.REVENUECAT_ANDROID_API_KEY)
    }
}
