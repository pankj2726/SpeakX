package com.example.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneAuthHelperTest {

    @Test
    fun normalizeAndValidatePhoneNumbers() {
        assertEquals("+919876543210", normalizePhoneNumberE164("9876543210"))
        assertEquals("+919876543210", normalizePhoneNumberE164("+91 98765-43210"))
        assertEquals("+14155552671", normalizePhoneNumberE164("+1 (415) 555-2671"))

        val (valid, err) = validatePhoneNumber("+91 9876543210")
        assertEquals("+919876543210", valid)
        assertNull(err)

        val (blank, blankErr) = validatePhoneNumber("   ")
        assertNull(blank)
        assertNotNull(blankErr)

        val (shortNum, shortErr) = validatePhoneNumber("+91 123")
        assertNull(shortNum)
        assertNotNull(shortErr)
    }

    @Test
    fun validateOtpEnforcesSixDigits() {
        assertNull(validateOtpCode("123456"))
        assertNull(validateOtpCode(" 009911 "))
        assertNotNull(validateOtpCode(""))
        assertNotNull(validateOtpCode("12345"))
        assertNotNull(validateOtpCode("12ab56"))
    }

    @Test
    fun mapsCommonFirebasePhoneErrorCodes() {
        assertTrue(mapPhoneAuthErrorCode("ERROR_OPERATION_NOT_ALLOWED").contains("Firebase Console"))
        assertTrue(mapPhoneAuthErrorCode("ERROR_APP_NOT_AUTHORIZED").contains("SHA-1"))
        assertTrue(mapPhoneAuthErrorCode("ERROR_INVALID_VERIFICATION_CODE").contains("doesn't match"))
        assertTrue(mapPhoneAuthErrorCode("ERROR_SESSION_EXPIRED").contains("expired"))
        assertTrue(mapPhoneAuthErrorCode("ERROR_QUOTA_EXCEEDED").contains("quota"))
    }
}
