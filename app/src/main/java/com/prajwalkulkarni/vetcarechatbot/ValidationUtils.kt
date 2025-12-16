package com.prajwalkulkarni.vetcarechatbot

import android.util.Patterns
import java.util.regex.Pattern

object ValidationUtils {
    
    // Email validation
    fun isValidEmail(email: String): Boolean {
        return !email.isBlank() && Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }
    
    // Password validation rules
    data class PasswordValidationResult(
        val isValid: Boolean,
        val errors: List<String>
    )
    
    fun validatePassword(password: String): PasswordValidationResult {
        val errors = mutableListOf<String>()
        
        // Minimum length
        if (password.length < 8) {
            errors.add("Password must be at least 8 characters long")
        }
        
        // Maximum length
        if (password.length > 128) {
            errors.add("Password must be less than 128 characters")
        }
        
        // At least one uppercase letter
        if (!password.any { it.isUpperCase() }) {
            errors.add("Password must contain at least one uppercase letter")
        }
        
        // At least one lowercase letter
        if (!password.any { it.isLowerCase() }) {
            errors.add("Password must contain at least one lowercase letter")
        }
        
        // At least one digit
        if (!password.any { it.isDigit() }) {
            errors.add("Password must contain at least one number")
        }
        
        // At least one special character
        val specialCharPattern = Pattern.compile("[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>\\/?]")
        if (!specialCharPattern.matcher(password).find()) {
            errors.add("Password must contain at least one special character (!@#$%^&*()_+-=[]{}|;':\",./<>?)")
        }
        
        // No spaces
        if (password.contains(" ")) {
            errors.add("Password cannot contain spaces")
        }
        
        // No common weak passwords
        val commonPasswords = listOf(
            "password", "123456", "123456789", "qwerty", "abc123", 
            "password123", "admin", "letmein", "welcome", "monkey"
        )
        if (commonPasswords.contains(password.lowercase())) {
            errors.add("Password is too common, please choose a stronger password")
        }
        
        return PasswordValidationResult(
            isValid = errors.isEmpty(),
            errors = errors
        )
    }
    
    // Password strength calculation
    enum class PasswordStrength {
        WEAK, MEDIUM, STRONG, VERY_STRONG
    }
    
    fun calculatePasswordStrength(password: String): PasswordStrength {
        var score = 0
        
        // Length scoring
        when {
            password.length >= 12 -> score += 2
            password.length >= 8 -> score += 1
        }
        
        // Character variety scoring
        if (password.any { it.isUpperCase() }) score += 1
        if (password.any { it.isLowerCase() }) score += 1
        if (password.any { it.isDigit() }) score += 1
        if (password.any { "!@#$%^&*()_+-=[]{}|;':\",./<>?".contains(it) }) score += 1
        
        // Bonus for longer passwords with variety
        if (password.length >= 10 && password.any { it.isUpperCase() } && 
            password.any { it.isLowerCase() } && password.any { it.isDigit() } && 
            password.any { "!@#$%^&*()_+-=[]{}|;':\",./<>?".contains(it) }) {
            score += 1
        }
        
        return when (score) {
            0, 1 -> PasswordStrength.WEAK
            2, 3 -> PasswordStrength.MEDIUM
            4, 5 -> PasswordStrength.STRONG
            else -> PasswordStrength.VERY_STRONG
        }
    }
    
    // Get password strength color
    fun getPasswordStrengthColor(strength: PasswordStrength): Int {
        return when (strength) {
            PasswordStrength.WEAK -> android.R.color.holo_red_dark
            PasswordStrength.MEDIUM -> android.R.color.holo_orange_dark
            PasswordStrength.STRONG -> android.R.color.holo_blue_dark
            PasswordStrength.VERY_STRONG -> android.R.color.holo_green_dark
        }
    }
    
    // Get password strength text
    fun getPasswordStrengthText(strength: PasswordStrength): String {
        return when (strength) {
            PasswordStrength.WEAK -> "Weak"
            PasswordStrength.MEDIUM -> "Medium"
            PasswordStrength.STRONG -> "Strong"
            PasswordStrength.VERY_STRONG -> "Very Strong"
        }
    }
}
