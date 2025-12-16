package com.prajwalkulkarni.vetcarechatbot

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class RegistrationActivity : AppCompatActivity() {
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private val TAG = "RegistrationActivity"
    
    // User profile fields
    private lateinit var etName: EditText
    private lateinit var etPhone: EditText
    private lateinit var etAddress: EditText
    private lateinit var etEmergencyContact: EditText
    private lateinit var etEmergencyPhone: EditText
    
    // Pet fields
    private lateinit var etPetName: EditText
    private lateinit var etPetSpecies: EditText
    private lateinit var etPetBreed: EditText
    private lateinit var etPetAge: EditText
    private lateinit var etPetWeight: EditText
    
    // UI elements
    private lateinit var btnRegister: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var scrollView: ScrollView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_registration)
        
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        
        initializeViews()
        setupListeners()
    }
    
    private fun initializeViews() {
        // User profile fields
        etName = findViewById(R.id.etName)
        etPhone = findViewById(R.id.etPhone)
        etAddress = findViewById(R.id.etAddress)
        etEmergencyContact = findViewById(R.id.etEmergencyContact)
        etEmergencyPhone = findViewById(R.id.etEmergencyPhone)
        
        // Pet fields
        etPetName = findViewById(R.id.etPetName)
        etPetSpecies = findViewById(R.id.etPetSpecies)
        etPetBreed = findViewById(R.id.etPetBreed)
        etPetAge = findViewById(R.id.etPetAge)
        etPetWeight = findViewById(R.id.etPetWeight)
        
        // UI elements
        btnRegister = findViewById(R.id.btnRegister)
        progressBar = findViewById(R.id.progressBar)
        scrollView = findViewById(R.id.scrollView)
    }
    
    private fun setupListeners() {
        btnRegister.setOnClickListener {
            if (validateInputs()) {
                registerUser()
            }
        }
    }
    
    private fun validateInputs(): Boolean {
        // Validate user profile
        if (etName.text.toString().trim().isEmpty()) {
            etName.error = "Name is required"
            return false
        }
        
        if (etPhone.text.toString().trim().isEmpty()) {
            etPhone.error = "Phone number is required"
            return false
        }
        
        if (etAddress.text.toString().trim().isEmpty()) {
            etAddress.error = "Address is required"
            return false
        }
        
        // Validate pet details (at least one pet is required)
        if (etPetName.text.toString().trim().isEmpty()) {
            etPetName.error = "Pet name is required"
            return false
        }
        
        if (etPetSpecies.text.toString().trim().isEmpty()) {
            etPetSpecies.error = "Pet species is required"
            return false
        }
        
        if (etPetAge.text.toString().trim().isEmpty()) {
            etPetAge.error = "Pet age is required"
            return false
        }
        
        return true
    }
    
    private fun registerUser() {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show()
            return
        }
        
        showLoading(true)
        
        lifecycleScope.launch {
            try {
                val currentTime = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date())
                
                // Create user profile
                val userProfile = UserProfile(
                    userId = currentUser.uid,
                    name = etName.text.toString().trim(),
                    email = currentUser.email ?: "",
                    phone = etPhone.text.toString().trim(),
                    address = etAddress.text.toString().trim(),
                    emergencyContact = etEmergencyContact.text.toString().trim(),
                    emergencyPhone = etEmergencyPhone.text.toString().trim(),
                    createdAt = currentTime,
                    updatedAt = currentTime
                )
                
                // Create pet
                val pet = Pet(
                    name = etPetName.text.toString().trim(),
                    species = etPetSpecies.text.toString().trim(),
                    breed = etPetBreed.text.toString().trim(),
                    age = etPetAge.text.toString().trim(),
                    weight = etPetWeight.text.toString().trim(),
                    ownerId = currentUser.uid
                )
                
                // Save to Firestore
                db.collection("users").document(currentUser.uid).set(userProfile).await()
                db.collection("pets").document(pet.id).set(pet).await()
                
                // Add to local PetDataManager
                PetDataManager.addPet(pet)
                
                Log.d(TAG, "Registration successful for user: ${currentUser.uid}")
                
                // Navigate to MainActivity
                val intent = Intent(this@RegistrationActivity, MainActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
                
            } catch (e: Exception) {
                Log.e(TAG, "Registration failed", e)
                Toast.makeText(this@RegistrationActivity, "Registration failed: ${e.message}", Toast.LENGTH_LONG).show()
                showLoading(false)
            }
        }
    }
    
    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
        btnRegister.isEnabled = !show
        scrollView.isEnabled = !show
    }
} 