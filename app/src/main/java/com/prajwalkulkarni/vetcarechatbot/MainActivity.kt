package com.prajwalkulkarni.vetcarechatbot

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.navigation.NavigationView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import android.util.Log
import java.util.*
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {
    private lateinit var adapter: MessageAdapter
    private val messages = mutableListOf<Message>()
    private val aiService = AIService()
    private var isProcessing = false
    private lateinit var etMessage: EditText
    private lateinit var btnMic: ImageButton
    private val speechRecognizer by lazy { SpeechRecognizer.createSpeechRecognizer(this) }
    private lateinit var auth: FirebaseAuth
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navigationView: NavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()

        // Check if user is authenticated
        val currentUser = auth.currentUser
        if (currentUser == null) {
            // User is not authenticated, redirect to LoginActivity
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        etMessage = findViewById(R.id.etMessage)
        val btnSend = findViewById<Button>(R.id.btnSend)
        btnMic = findViewById(R.id.btnMic)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        
        // Initialize navigation drawer
        drawerLayout = findViewById(R.id.drawerLayout)
        navigationView = findViewById(R.id.navigationView)
        val btnMenu = findViewById<ImageButton>(R.id.btnMenu)

        adapter = MessageAdapter(messages)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        // Add welcome message
        val welcomeMessage = if (PetDataManager.getPetsForUser(auth.currentUser?.uid ?: "").isNotEmpty()) {
            "Hello! I'm VetCare ChatBot. I can see you have pets registered. I'll provide personalized advice based on your pets' information. Ask me anything about pet health, and I'll consider your specific pets when giving recommendations!"
        } else {
            "Hello! I'm VetCare ChatBot. I'm here to help with general pet health information, common symptoms, and wellness tips for your furry friends. Add your pets in the Pet Records section for personalized advice! Please remember, I'm not a veterinarian — for serious concerns, always consult a licensed vet."
        }
        addMessage(welcomeMessage, false)

        btnSend.setOnClickListener {
            handleChat(etMessage, progressBar, btnSend)
        }

        // Handle Enter key press
        etMessage.setOnEditorActionListener { _, _, _ ->
            handleChat(etMessage, progressBar, btnSend)
            true
        }

        btnMic.setOnClickListener {
            startVoiceInput()
        }
        

        // Setup navigation drawer
        setupNavigationDrawer()
        
        // Menu button
        btnMenu.setOnClickListener {
            drawerLayout.openDrawer(navigationView)
        }
        
        // Clear chat button
        findViewById<ImageButton>(R.id.btnClearChat).setOnClickListener {
            showClearChatDialog()
        }

    }

    private fun startVoiceInput() {
        // Check permission
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 100)
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your pet's symptoms or question...")
        }
        try {
            speechRecognizer.setRecognitionListener(object : android.speech.RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) {
                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                        SpeechRecognizer.ERROR_CLIENT -> "Client side error"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Please grant microphone permission in settings"
                        SpeechRecognizer.ERROR_NETWORK -> "Network error. Please check your connection."
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout. Try again."
                        SpeechRecognizer.ERROR_NO_MATCH -> "Sorry, I didn't catch that. Please try again."
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Try again."
                        SpeechRecognizer.ERROR_SERVER -> "Server error. Try again later."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input. Please try again."
                        else -> "Could not recognize speech. Please try again."
                    }
                    Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
                }
                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        etMessage.setText(matches[0])
                        etMessage.setSelection(matches[0].length)
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            speechRecognizer.startListening(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Voice input not supported on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleChat(etMessage: EditText, progressBar: ProgressBar, btnSend: Button) {
        if (isProcessing) {
            Toast.makeText(this, "Please wait, I'm thinking about your question...", Toast.LENGTH_SHORT).show()
            return
        }

        val userMessage = etMessage.text.toString().trim()
        if (userMessage.isEmpty()) return

        // Display user message
        addMessage(userMessage, true)
        etMessage.text.clear()

        // Show "typing" indicator
        val typingIndex = addMessage("...", false)

        // Generate response
        generateResponse(typingIndex, userMessage, progressBar, btnSend)
    }

    private fun generateResponse(typingIndex: Int, userMessage: String, progressBar: ProgressBar, btnSend: Button) {
        isProcessing = true
        progressBar.visibility = View.VISIBLE
        btnSend.isEnabled = false

        lifecycleScope.launch {
            try {
                // Get user's pets and profile from PetDataManager and Firestore
                val currentUserId = auth.currentUser?.uid
                val userPets = if (currentUserId != null) {
                    PetDataManager.getPetsForUser(currentUserId)
                } else {
                    emptyList()
                }
                
                // Get user profile
                val userProfile = if (currentUserId != null) {
                    try {
                        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                        val doc = db.collection("users").document(currentUserId).get().await()
                        doc.toObject(UserProfile::class.java)
                    } catch (e: Exception) {
                        null
                    }
                } else {
                    null
                }
                
                val response = aiService.generateResponse(userMessage, userPets, userProfile)
                
                // Update the typing message with the actual response
                messages[typingIndex] = Message(response, false)
                adapter.notifyItemChanged(typingIndex)
                
            } catch (e: Exception) {
                Log.e("MainActivity", "Error generating response", e)
                messages[typingIndex] = Message("I'm experiencing technical difficulties. Please try again later.", false)
                adapter.notifyItemChanged(typingIndex)
            } finally {
                isProcessing = false
                progressBar.visibility = View.GONE
                btnSend.isEnabled = true
                
                // Scroll to bottom
                findViewById<RecyclerView>(R.id.recyclerView).scrollToPosition(messages.size - 1)
            }
        }
    }

    private fun addMessage(msg: String, isUser: Boolean): Int {
        val message = Message(msg, isUser)
        messages.add(message)
        val index = messages.size - 1
        adapter.notifyItemInserted(index)
        findViewById<RecyclerView>(R.id.recyclerView).scrollToPosition(index)
        return index
    }

    private fun setupNavigationDrawer() {
        // Update navigation header with user info
        val headerView = navigationView.getHeaderView(0)
        val tvUserName = headerView.findViewById<TextView>(R.id.tvUserName)
        val tvUserEmail = headerView.findViewById<TextView>(R.id.tvUserEmail)
        
        val currentUser = auth.currentUser
        if (currentUser != null) {
            tvUserEmail.text = currentUser.email ?: ""
            // Load user name from Firestore
            loadUserName(currentUser.uid) { name ->
                tvUserName.text = name ?: "User"
            }
        }
        
        // Setup navigation item click listener
        navigationView.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_profile -> {
                    startActivity(Intent(this, ProfileActivity::class.java))
                    drawerLayout.closeDrawer(navigationView)
                    true
                }
                R.id.nav_pet_records -> {
                    startActivity(Intent(this, PetRecordsActivity::class.java))
                    drawerLayout.closeDrawer(navigationView)
                    true
                }
                R.id.nav_find_vets -> {
                    startActivity(Intent(this, VetFinderActivity::class.java))
                    drawerLayout.closeDrawer(navigationView)
                    true
                }
                R.id.nav_appointments -> {
                    drawerLayout.closeDrawer(navigationView)
                    startActivity(Intent(this@MainActivity, AppointmentsActivity::class.java))
                    true
                }
                R.id.nav_clear_chat -> {
                    drawerLayout.closeDrawer(navigationView)
                    showClearChatDialog()
                    true
                }
                R.id.nav_logout -> {
                    auth.signOut()
                    val intent = Intent(this, LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                    true
                }
                else -> false
            }
        }
    }
    
    private fun loadUserName(userId: String, callback: (String?) -> Unit) {
        lifecycleScope.launch {
            try {
                val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                val doc = db.collection("users").document(userId).get().await()
                if (doc.exists()) {
                    val userProfile = doc.toObject(UserProfile::class.java)
                    callback(userProfile?.name)
                } else {
                    callback(null)
                }
            } catch (e: Exception) {
                Log.e("MainActivity", "Error loading user name", e)
                callback(null)
            }
        }
    }

    private fun showClearChatDialog() {
        AlertDialog.Builder(this)
            .setTitle("Clear Chat")
            .setMessage("Are you sure you want to clear all chat messages? This action cannot be undone.")
            .setPositiveButton("Clear") { _, _ ->
                clearChat()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun clearChat() {
        messages.clear()
        adapter.notifyDataSetChanged()
        
        // Add a new welcome message
        val welcomeMessage = if (PetDataManager.getPetsForUser(auth.currentUser?.uid ?: "").isNotEmpty()) {
            "Hello! I'm VetCare ChatBot. I can see you have pets registered. I'll provide personalized advice based on your pets' information. Ask me anything about pet health, and I'll consider your specific pets when giving recommendations!"
        } else {
            "Hello! I'm VetCare ChatBot. I'm here to help with general pet health information, common symptoms, and wellness tips for your furry friends. Add your pets in the Pet Records section for personalized advice! Please remember, I'm not a veterinarian — for serious concerns, always consult a licensed vet."
        }
        addMessage(welcomeMessage, false)
        
        Toast.makeText(this, "Chat cleared successfully", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        speechRecognizer.destroy()
    }
}
