package com.example

import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppCheckRegistrationTest {
    @Test fun packagedSiteMatchesProductionFraudDefenseRegistration() {
        // Verify the merged Android resource against the com.speakx.tutor console registration.
        val site = RuntimeEnvironment.getApplication().getString(R.string.recaptcha_site_key)
        val fingerprint = MessageDigest.getInstance("SHA-256").digest(site.toByteArray())
            .joinToString("") { "%02x".format(it) }
        assertEquals("a513f412f1ac2df361a01af2b4c187a2d1f9a0522d186b2cafc208c1078710f1", fingerprint)
    }
}
