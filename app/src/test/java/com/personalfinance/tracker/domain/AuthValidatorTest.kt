package com.personalfinance.tracker.domain

import com.personalfinance.tracker.domain.util.AuthValidator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidatorTest {

    @Test
    fun isValidEmail_acceptsStandardEmailsAndRejectsInvalid() {
        assertTrue(AuthValidator.isValidEmail("ahmed@example.com"))
        assertTrue(AuthValidator.isValidEmail("  user.name+tag@mail.co.eg  "))
        assertFalse(AuthValidator.isValidEmail(""))
        assertFalse(AuthValidator.isValidEmail("not-an-email"))
        assertFalse(AuthValidator.isValidEmail("missing@domain"))
        assertFalse(AuthValidator.isValidEmail("@nodomain.com"))
    }

    @Test
    fun isValidPasswordAndMatch_enforceMinimumLengthAndEquality() {
        assertTrue(AuthValidator.isValidPassword("123456"))
        assertTrue(AuthValidator.isValidPassword("StrongPass!99"))
        assertFalse(AuthValidator.isValidPassword("12345"))
        assertFalse(AuthValidator.isValidPassword(""))

        assertTrue(AuthValidator.passwordsMatch("secret123", "secret123"))
        assertFalse(AuthValidator.passwordsMatch("secret123", "secret124"))
        assertFalse(AuthValidator.passwordsMatch("", ""))
    }

    @Test
    fun isValidDisplayName_requiresAtLeastTwoNonBlankChars() {
        assertTrue(AuthValidator.isValidDisplayName("Ali"))
        assertTrue(AuthValidator.isValidDisplayName("  أحمد  "))
        assertFalse(AuthValidator.isValidDisplayName("A"))
        assertFalse(AuthValidator.isValidDisplayName("   "))
    }

    @Test
    fun passwordStrength_scoresEmptyWeakGoodAndStrongCorrectly() {
        org.junit.Assert.assertEquals(0, AuthValidator.passwordStrength(""))
        org.junit.Assert.assertEquals(1, AuthValidator.passwordStrength("12345"))
        org.junit.Assert.assertEquals(2, AuthValidator.passwordStrength("abcdef"))
        org.junit.Assert.assertEquals(2, AuthValidator.passwordStrength("abcdefgh"))
        org.junit.Assert.assertEquals(3, AuthValidator.passwordStrength("Masarifi2026"))
    }

    @Test
    fun adminCredentials_onlyAllowedInDebugMode_andRejectedInReleaseMode() {
        assertTrue(AuthValidator.isValidLoginIdentifier("admin", allowLocalAdmin = true))
        assertTrue(AuthValidator.isValidLoginIdentifier("  ADMIN ", allowLocalAdmin = true))
        assertTrue(AuthValidator.isAdminCredentials("admin", "admin", allowLocalAdmin = true))
        assertFalse(AuthValidator.isAdminCredentials("admin", "wrong", allowLocalAdmin = true))
        assertFalse(AuthValidator.isAdminCredentials("user", "admin", allowLocalAdmin = true))

        // Strictly disabled when allowLocalAdmin = false (release builds)
        assertFalse(AuthValidator.isValidLoginIdentifier("admin", allowLocalAdmin = false))
        assertFalse(AuthValidator.isAdminCredentials("admin", "admin", allowLocalAdmin = false))
        assertTrue(AuthValidator.isValidLoginIdentifier("user@example.com", allowLocalAdmin = false))
    }
}
