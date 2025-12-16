package com.prajwalkulkarni.vetcarechatbot

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth

class SignUpActivity : AppCompatActivity() {
    private lateinit var auth: FirebaseAuth
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var etConfirmPassword: EditText
    private lateinit var btnSignUp: Button
    private lateinit var tvEmailError: TextView
    private lateinit var tvPasswordError: TextView
    private lateinit var tvConfirmPasswordError: TextView
    private lateinit var tvPasswordStrength: TextView
    private lateinit var llPasswordStrength: LinearLayout
    private lateinit var llValidationContainer: LinearLayout
    
    private var isEmailValid = false
    private var isPasswordValid = false
    private var isConfirmPasswordValid = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_signup)

        auth = FirebaseAuth.getInstance()
        initializeViews()
        setupValidation()
        setupClickListeners()
    }
    
    private fun initializeViews() {
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)
        btnSignUp = findViewById(R.id.btnSignUp)
        tvEmailError = findViewById(R.id.tvEmailError)
        tvPasswordError = findViewById(R.id.tvPasswordError)
        tvConfirmPasswordError = findViewById(R.id.tvConfirmPasswordError)
        tvPasswordStrength = findViewById(R.id.tvPasswordStrength)
        llPasswordStrength = findViewById(R.id.llPasswordStrength)
        llValidationContainer = findViewById(R.id.llValidationContainer)
    }
    
    private fun setupValidation() {
        // Email validation
        etEmail.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                validateEmail()
                updateSignUpButton()
            }
        })
        
        // Password validation
        etPassword.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                validatePassword()
                validateConfirmPassword()
                updateSignUpButton()
            }
        })
        
        // Confirm password validation
        etConfirmPassword.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                validateConfirmPassword()
                updateSignUpButton()
            }
        })
    }
    
    private fun clearAllValidationMessages() {
        tvEmailError.text = ""
        tvEmailError.visibility = TextView.GONE
        tvPasswordError.text = ""
        tvPasswordError.visibility = TextView.GONE
        tvConfirmPasswordError.text = ""
        tvConfirmPasswordError.visibility = TextView.GONE
        llPasswordStrength.visibility = LinearLayout.GONE
        llValidationContainer.removeAllViews()
    }
    
    private fun validateEmail() {
        val email = etEmail.text.toString().trim()
        isEmailValid = ValidationUtils.isValidEmail(email)
        
        if (email.isEmpty()) {
            tvEmailError.text = ""
            tvEmailError.visibility = TextView.GONE
        } else if (isEmailValid) {
            tvEmailError.text = "✓ Valid email address"
            tvEmailError.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark))
            tvEmailError.visibility = TextView.VISIBLE
        } else {
            tvEmailError.text = "✗ Please enter a valid email address"
            tvEmailError.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark))
            tvEmailError.visibility = TextView.VISIBLE
        }
    }
    
    private fun validatePassword() {
        val password = etPassword.text.toString()
        val validationResult = ValidationUtils.validatePassword(password)
        val strength = ValidationUtils.calculatePasswordStrength(password)
        
        isPasswordValid = validationResult.isValid
        
        if (password.isEmpty()) {
            tvPasswordError.text = ""
            tvPasswordError.visibility = TextView.GONE
            llPasswordStrength.visibility = LinearLayout.GONE
            llValidationContainer.removeAllViews()
        } else {
            if (isPasswordValid) {
                tvPasswordError.text = "✓ Password meets all requirements"
                tvPasswordError.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark))
                llValidationContainer.removeAllViews() // Clear requirements when valid
            } else {
                tvPasswordError.text = "✗ Password requirements not met:"
                tvPasswordError.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark))
                // Show detailed requirements
                showPasswordRequirements(validationResult.errors)
            }
            tvPasswordError.visibility = TextView.VISIBLE
            
            // Show password strength
            tvPasswordStrength.text = "Strength: ${ValidationUtils.getPasswordStrengthText(strength)}"
            tvPasswordStrength.setTextColor(ContextCompat.getColor(this, ValidationUtils.getPasswordStrengthColor(strength)))
            llPasswordStrength.visibility = LinearLayout.VISIBLE
        }
    }
    
    private fun validateConfirmPassword() {
        val password = etPassword.text.toString()
        val confirmPassword = etConfirmPassword.text.toString()
        
        if (confirmPassword.isEmpty()) {
            tvConfirmPasswordError.text = ""
            tvConfirmPasswordError.visibility = TextView.GONE
            isConfirmPasswordValid = false
        } else if (password == confirmPassword) {
            tvConfirmPasswordError.text = "✓ Passwords match"
            tvConfirmPasswordError.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark))
            tvConfirmPasswordError.visibility = TextView.VISIBLE
            isConfirmPasswordValid = true
        } else {
            tvConfirmPasswordError.text = "✗ Passwords do not match"
            tvConfirmPasswordError.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark))
            tvConfirmPasswordError.visibility = TextView.VISIBLE
            isConfirmPasswordValid = false
        }
    }
    
    private fun showPasswordRequirements(errors: List<String>) {
        // Clear all existing requirement text views
        llValidationContainer.removeAllViews()
        
        // Add new requirement text views only if there are errors
        if (errors.isNotEmpty()) {
            errors.forEach { error ->
                val tvRequirement = TextView(this).apply {
                    text = "• $error"
                    setTextColor(ContextCompat.getColor(this@SignUpActivity, android.R.color.holo_red_dark))
                    textSize = 12f
                    setPadding(0, 4, 0, 4)
                }
                llValidationContainer.addView(tvRequirement)
            }
        }
    }
    
    private fun updateSignUpButton() {
        val allValid = isEmailValid && isPasswordValid && isConfirmPasswordValid
        btnSignUp.isEnabled = allValid
        btnSignUp.alpha = if (allValid) 1.0f else 0.6f
    }
    
    private fun setupClickListeners() {
        btnSignUp.setOnClickListener {
            if (isEmailValid && isPasswordValid && isConfirmPasswordValid) {
                performSignUp()
            } else {
                Toast.makeText(this, "Please fix all validation errors before signing up", Toast.LENGTH_SHORT).show()
            }
        }
        
        findViewById<Button>(R.id.btnBackToLogin).setOnClickListener {
            finish()
        }
    }
    
    private fun performSignUp() {
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()
        
        btnSignUp.isEnabled = false
        btnSignUp.text = "Creating Account..."
        
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                btnSignUp.isEnabled = true
                btnSignUp.text = "Sign Up"
                
                if (task.isSuccessful) {
                    Toast.makeText(this, "Account created successfully!", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this, RegistrationActivity::class.java))
                    finish()
                } else {
                    val errorMessage = when {
                        task.exception?.message?.contains("email address is already in use") == true -> 
                            "This email address is already registered. Please use a different email or try logging in."
                        task.exception?.message?.contains("invalid email") == true -> 
                            "Please enter a valid email address."
                        task.exception?.message?.contains("password is too weak") == true -> 
                            "Password is too weak. Please choose a stronger password."
                        else -> task.exception?.localizedMessage ?: "Sign up failed. Please try again."
                    }
                    Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                }
            }
    }
} 