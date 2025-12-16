package com.prajwalkulkarni.vetcarechatbot

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class ProfileActivity : AppCompatActivity() {
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private val TAG = "ProfileActivity"
    
    private lateinit var tvName: TextView
    private lateinit var tvEmail: TextView
    private lateinit var tvPhone: TextView
    private lateinit var tvAddress: TextView
    private lateinit var tvEmergencyContact: TextView
    private lateinit var tvEmergencyPhone: TextView
    private lateinit var btnEditProfile: Button
    private lateinit var btnBack: ImageButton
    private lateinit var progressBar: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)
        
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        
        initializeViews()
        setupListeners()
        loadUserProfile()
    }
    
    private fun initializeViews() {
        tvName = findViewById(R.id.tvName)
        tvEmail = findViewById(R.id.tvEmail)
        tvPhone = findViewById(R.id.tvPhone)
        tvAddress = findViewById(R.id.tvAddress)
        tvEmergencyContact = findViewById(R.id.tvEmergencyContact)
        tvEmergencyPhone = findViewById(R.id.tvEmergencyPhone)
        btnEditProfile = findViewById(R.id.btnEditProfile)
        btnBack = findViewById<ImageButton>(R.id.btnBack)
        progressBar = findViewById(R.id.progressBar)
    }
    
    private fun setupListeners() {
        btnEditProfile.setOnClickListener {
            showEditProfileDialog()
        }
        
        btnBack.setOnClickListener {
            finish()
        }
    }
    
    private fun loadUserProfile() {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        showLoading(true)
        
        lifecycleScope.launch {
            try {
                val doc = db.collection("users").document(currentUser.uid).get().await()
                if (doc.exists()) {
                    val userProfile = doc.toObject(UserProfile::class.java)
                    if (userProfile != null) {
                        displayUserProfile(userProfile)
                    } else {
                        Toast.makeText(this@ProfileActivity, "Failed to load profile", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this@ProfileActivity, "Profile not found", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading profile", e)
                Toast.makeText(this@ProfileActivity, "Error loading profile: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                showLoading(false)
            }
        }
    }
    
    private fun displayUserProfile(profile: UserProfile) {
        tvName.text = profile.name
        tvEmail.text = profile.email
        tvPhone.text = profile.phone
        tvAddress.text = profile.address
        tvEmergencyContact.text = profile.emergencyContact
        tvEmergencyPhone.text = profile.emergencyPhone
    }
    
    private fun showEditProfileDialog() {
        val currentUser = auth.currentUser ?: return
        
        lifecycleScope.launch {
            try {
                val doc = db.collection("users").document(currentUser.uid).get().await()
                if (!doc.exists()) {
                    Toast.makeText(this@ProfileActivity, "Profile not found", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                
                val currentProfile = doc.toObject(UserProfile::class.java) ?: return@launch
                
                val dialogView = layoutInflater.inflate(R.layout.dialog_edit_profile, null)
                val etName = dialogView.findViewById<EditText>(R.id.etName)
                val etPhone = dialogView.findViewById<EditText>(R.id.etPhone)
                val etAddress = dialogView.findViewById<EditText>(R.id.etAddress)
                val etEmergencyContact = dialogView.findViewById<EditText>(R.id.etEmergencyContact)
                val etEmergencyPhone = dialogView.findViewById<EditText>(R.id.etEmergencyPhone)
                
                // Pre-fill current values
                etName.setText(currentProfile.name)
                etPhone.setText(currentProfile.phone)
                etAddress.setText(currentProfile.address)
                etEmergencyContact.setText(currentProfile.emergencyContact)
                etEmergencyPhone.setText(currentProfile.emergencyPhone)
                
                val dialog = AlertDialog.Builder(this@ProfileActivity)
                    .setTitle("Edit Profile")
                    .setView(dialogView)
                    .setPositiveButton("Save", null)
                    .setNegativeButton("Cancel", null)
                    .create()
                
                dialog.setOnShowListener {
                    val saveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    saveButton.setOnClickListener {
                        val updatedProfile = currentProfile.copy(
                            name = etName.text.toString().trim(),
                            phone = etPhone.text.toString().trim(),
                            address = etAddress.text.toString().trim(),
                            emergencyContact = etEmergencyContact.text.toString().trim(),
                            emergencyPhone = etEmergencyPhone.text.toString().trim(),
                            updatedAt = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date())
                        )
                        
                        lifecycleScope.launch {
                            try {
                                db.collection("users").document(currentUser.uid).set(updatedProfile).await()
                                displayUserProfile(updatedProfile)
                                dialog.dismiss()
                                Toast.makeText(this@ProfileActivity, "Profile updated successfully", Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                Log.e(TAG, "Error updating profile", e)
                                Toast.makeText(this@ProfileActivity, "Failed to update profile: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
                
                dialog.show()
                
            } catch (e: Exception) {
                Log.e(TAG, "Error loading profile for editing", e)
                Toast.makeText(this@ProfileActivity, "Error loading profile: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    
    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
        btnEditProfile.isEnabled = !show
    }
} 