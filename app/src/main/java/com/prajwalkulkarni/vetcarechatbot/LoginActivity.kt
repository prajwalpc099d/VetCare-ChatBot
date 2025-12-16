package com.prajwalkulkarni.vetcarechatbot

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class LoginActivity : AppCompatActivity() {
    private lateinit var auth: FirebaseAuth
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var tvEmailError: TextView
    private var isEmailValid = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()

        // Check if user is already logged in
        val currentUser = auth.currentUser
        if (currentUser != null) {
            // Check if user has completed registration
            checkUserRegistration(currentUser.uid)
        }

        initializeViews()
        setupEmailValidation()
        setupClickListeners()
    }
    
    private fun initializeViews() {
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        val btnSignUp = findViewById<Button>(R.id.btnSignUp)
        val tvForgotPassword = findViewById<TextView>(R.id.tvForgotPassword)
        
        // Create email validation TextView if it doesn't exist
        tvEmailError = findViewById(R.id.tvEmailError) ?: TextView(this).apply {
            id = R.id.tvEmailError
            textSize = 12f
            setPadding(0, 8, 0, 16)
        }
    }
    
    private fun setupEmailValidation() {
        etEmail.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                validateEmail()
                updateLoginButton()
            }
        })
        
        etPassword.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                updateLoginButton()
            }
        })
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
    
    private fun updateLoginButton() {
        val password = etPassword.text.toString().trim()
        val canLogin = isEmailValid && password.isNotEmpty()
        btnLogin.isEnabled = canLogin
        btnLogin.alpha = if (canLogin) 1.0f else 0.6f
    }
    
    private fun setupClickListeners() {
        val btnSignUp = findViewById<Button>(R.id.btnSignUp)
        val tvForgotPassword = findViewById<TextView>(R.id.tvForgotPassword)

        btnLogin.setOnClickListener {
            if (isEmailValid && etPassword.text.toString().trim().isNotEmpty()) {
                performLogin()
            } else {
                Toast.makeText(this, "Please enter a valid email and password", Toast.LENGTH_SHORT).show()
            }
        }

        btnSignUp.setOnClickListener {
            startActivity(Intent(this, SignUpActivity::class.java))
        }

        tvForgotPassword.setOnClickListener {
            startActivity(Intent(this, ForgotPasswordActivity::class.java))
        }
    }
    
    private fun performLogin() {
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()

        btnLogin.isEnabled = false
        btnLogin.text = "Logging in..."
        
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                btnLogin.isEnabled = true
                btnLogin.text = "Login"
                
                if (task.isSuccessful) {
                    checkUserRegistration(task.result?.user?.uid ?: "")
                } else {
                    val errorMessage = when {
                        task.exception?.message?.contains("invalid-email") == true -> 
                            "Please enter a valid email address."
                        task.exception?.message?.contains("user-not-found") == true -> 
                            "No account found with this email address. Please sign up first."
                        task.exception?.message?.contains("wrong-password") == true -> 
                            "Incorrect password. Please try again."
                        task.exception?.message?.contains("too-many-requests") == true -> 
                            "Too many failed attempts. Please try again later."
                        else -> task.exception?.localizedMessage ?: "Login failed. Please try again."
                    }
                    Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                }
            }
    }
    
    private fun checkUserRegistration(userId: String) {
        lifecycleScope.launch {
            try {
                val db = FirebaseFirestore.getInstance()
                val doc = db.collection("users").document(userId).get().await()
                
                if (doc.exists()) {
                    // User has completed registration, go to MainActivity
                    startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                    finish()
                } else {
                    // User hasn't completed registration, go to RegistrationActivity
                    startActivity(Intent(this@LoginActivity, RegistrationActivity::class.java))
                    finish()
                }
            } catch (e: Exception) {
                // If there's an error, assume user needs to complete registration
                startActivity(Intent(this@LoginActivity, RegistrationActivity::class.java))
                finish()
            }
        }
    }
} 