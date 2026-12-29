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
        assertEquals("da4e6f059453c99099d6ed7a23c16ef8d527eb1e696334ba3468d6a61a148eaf", fingerprint)
    }
}
