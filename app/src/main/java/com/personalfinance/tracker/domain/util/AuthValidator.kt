package com.personalfinance.tracker.domain.util

/**
 * Pure-Kotlin form validation for Registration and Login.
 */
object AuthValidator {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    const val MIN_PASSWORD_LENGTH = 6

    fun isValidEmail(email: String): Boolean =
        EMAIL_REGEX.matches(email.trim())

    fun isAdminUsername(input: String, allowLocalAdmin: Boolean): Boolean =
        allowLocalAdmin && input.trim().equals(LOCAL_ADMIN_USERNAME, ignoreCase = true)

    fun isAdminCredentials(
        identifier: String,
        password: String,
        allowLocalAdmin: Boolean
    ): Boolean = isAdminUsername(identifier, allowLocalAdmin) && password == LOCAL_ADMIN_PASSWORD

    fun isValidLoginIdentifier(input: String, allowLocalAdmin: Boolean = false): Boolean =
        isValidEmail(input) || isAdminUsername(input, allowLocalAdmin)

    fun isValidPassword(password: String): Boolean =
        password.length >= MIN_PASSWORD_LENGTH

    const val LOCAL_ADMIN_USERNAME = "admin"
    const val LOCAL_ADMIN_PASSWORD = "admin"

    fun isValidDisplayName(name: String): Boolean =
        name.trim().length >= 2

    fun passwordsMatch(password: String, confirmPassword: String): Boolean =
        password == confirmPassword && password.isNotEmpty()

    /**
     * Returns password strength level:
     * 0 = empty, 1 = weak (< 6 chars), 2 = good (6+ chars), 3 = strong (8+ with letters & digits/symbols).
     */
    fun passwordStrength(password: String): Int {
        if (password.isEmpty()) return 0
        if (password.length < MIN_PASSWORD_LENGTH) return 1
        val hasLetter = password.any { it.isLetter() }
        val hasDigitOrSymbol = password.any { it.isDigit() || !it.isLetterOrDigit() }
        return if (password.length >= 8 && hasLetter && hasDigitOrSymbol) 3 else 2
    }
}
