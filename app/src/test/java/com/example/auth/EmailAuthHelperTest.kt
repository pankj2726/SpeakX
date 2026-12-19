package com.example.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmailAuthHelperTest {

    @Test
    fun isValidEmailFormat_acceptsValidAndRejectsInvalid() {
        assertTrue(isValidEmailFormat("learner@speakx.app"))
        assertTrue(isValidEmailFormat("  user.name+tag@sub.domain.co.in  "))
        assertFalse(isValidEmailFormat(""))
        assertFalse(isValidEmailFormat("not-an-email"))
        assertFalse(isValidEmailFormat("missing@domain"))
        assertFalse(isValidEmailFormat("@speakx.app"))
    }

    @Test
    fun validateEmailAuthInput_checksEmailPasswordAndSignUpLength() {
        assertNotNull(validateEmailAuthInput("", "secret123", isSignUp = false))
        assertNotNull(validateEmailAuthInput("bad-email", "secret123", isSignUp = false))
        assertNotNull(validateEmailAuthInput("user@example.com", "", isSignUp = false))
        assertNull(validateEmailAuthInput("user@example.com", "1234", isSignUp = false))
        assertNotNull(validateEmailAuthInput("user@example.com", "12345", isSignUp = true))
        assertNull(validateEmailAuthInput("  user@example.com  ", "123456", isSignUp = true))
    }

    @Test
    fun validatePasswordResetEmail_requiresValidEmail() {
        assertNotNull(validatePasswordResetEmail("   "))
        assertNotNull(validatePasswordResetEmail("invalid"))
        assertNull(validatePasswordResetEmail("  learner@speakx.app "))
    }

    @Test
    fun mapEmailAuthErrorCode_mapsProviderDisabledAndCommonCodes() {
        val disabledMsg = mapEmailAuthErrorCode("ERROR_OPERATION_NOT_ALLOWED")
        assertTrue(disabledMsg.contains("Firebase Console"))
        assertTrue(disabledMsg.contains("Google"))

        assertTrue(mapEmailAuthErrorCode("ERROR_INVALID_CREDENTIAL").contains("Incorrect email or password"))
        assertTrue(mapEmailAuthErrorCode("ERROR_USER_NOT_FOUND").contains("Create Account"))
        assertTrue(mapEmailAuthErrorCode("ERROR_EMAIL_ALREADY_IN_USE").contains("Sign In"))
        assertTrue(mapEmailAuthErrorCode("ERROR_WEAK_PASSWORD").contains("6 characters"))
        assertTrue(mapEmailAuthErrorCode("ERROR_NETWORK_REQUEST_FAILED").contains("Network error"))
        assertEquals("Custom fallback", mapEmailAuthErrorCode("UNKNOWN_CODE", "Custom fallback"))
    }
}
