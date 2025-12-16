package com.prajwalkulkarni.vetcarechatbot

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class AppointmentBookingActivity : AppCompatActivity() {
    
    private lateinit var etPetName: TextInputEditText
    private lateinit var etReason: TextInputEditText
    private lateinit var etNotes: TextInputEditText
    private lateinit var btnSelectDate: Button
    private lateinit var btnSelectTime: Button
    private lateinit var btnSelectAppointmentType: Button
    private lateinit var btnBookAppointment: Button
    private lateinit var tvVetName: TextView
    private lateinit var tvVetAddress: TextView
    private lateinit var tvVetPhone: TextView
    private lateinit var auth: FirebaseAuth
    
    private var selectedDate: String = ""
    private var selectedTime: String = ""
    private var selectedAppointmentType: String = ""
    private var selectedPet: Pet? = null
    private var vetId: String = ""
    private var vetName: String = ""
    private var vetAddress: String = ""
    private var vetPhone: String = ""
    
    private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    private val dateFormatForStorage = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_appointment_booking)
        
        auth = FirebaseAuth.getInstance()
        
        // Check if user is authenticated
        val currentUser = auth.currentUser
        if (currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        
        // Get vet details from intent
        vetId = intent.getStringExtra("vet_id") ?: ""
        vetName = intent.getStringExtra("vet_name") ?: ""
        vetAddress = intent.getStringExtra("vet_address") ?: ""
        vetPhone = intent.getStringExtra("vet_phone") ?: ""
        
        initializeViews()
        setupClickListeners()
        displayVetInfo()
        loadUserPets()
    }
    
    private fun initializeViews() {
        etPetName = findViewById(R.id.etPetName)
        etReason = findViewById(R.id.etReason)
        etNotes = findViewById(R.id.etNotes)
        btnSelectDate = findViewById(R.id.btnSelectDate)
        btnSelectTime = findViewById(R.id.btnSelectTime)
        btnSelectAppointmentType = findViewById(R.id.btnSelectAppointmentType)
        btnBookAppointment = findViewById(R.id.btnBookAppointment)
        tvVetName = findViewById(R.id.tvVetName)
        tvVetAddress = findViewById(R.id.tvVetAddress)
        tvVetPhone = findViewById(R.id.tvVetPhone)
    }
    
    private fun setupClickListeners() {
        btnSelectDate.setOnClickListener {
            showDatePicker()
        }
        
        btnSelectTime.setOnClickListener {
            showTimePicker()
        }
        
        btnSelectAppointmentType.setOnClickListener {
            showAppointmentTypePicker()
        }
        
        etPetName.setOnClickListener {
            showPetSelectionDialog()
        }
        
        btnBookAppointment.setOnClickListener {
            if (validateForm()) {
                bookAppointment()
            }
        }
    }
    
    private fun displayVetInfo() {
        tvVetName.text = vetName
        tvVetAddress.text = vetAddress
        tvVetPhone.text = vetPhone
    }
    
    private fun loadUserPets() {
        lifecycleScope.launch {
            try {
                val pets = PetDataManager.getPets()
                if (pets.isNotEmpty()) {
                    // Auto-select first pet if only one
                    if (pets.size == 1) {
                        selectedPet = pets[0]
                        etPetName.setText("${pets[0].name} (${pets[0].species})")
                    }
                }
            } catch (e: Exception) {
                // Handle error silently
            }
        }
    }
    
    private fun showPetSelectionDialog() {
        lifecycleScope.launch {
            try {
                val pets = PetDataManager.getPets()
                if (pets.isEmpty()) {
                    Toast.makeText(this@AppointmentBookingActivity, "No pets found. Please add a pet first.", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                
                val petNames = pets.map { "${it.name} (${it.species})" }.toTypedArray()
                
                AlertDialog.Builder(this@AppointmentBookingActivity)
                    .setTitle("Select Pet")
                    .setItems(petNames) { _, which ->
                        selectedPet = pets[which]
                        etPetName.setText(petNames[which])
                    }
                    .show()
            } catch (e: Exception) {
                Toast.makeText(this@AppointmentBookingActivity, "Error loading pets", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        
        val datePickerDialog = DatePickerDialog(
            this,
            { _, selectedYear, selectedMonth, selectedDay ->
                calendar.set(selectedYear, selectedMonth, selectedDay)
                selectedDate = dateFormatForStorage.format(calendar.time)
                btnSelectDate.text = dateFormat.format(calendar.time)
            },
            year, month, day
        )
        
        // Set minimum date to today
        datePickerDialog.datePicker.minDate = System.currentTimeMillis()
        datePickerDialog.show()
    }
    
    private fun showTimePicker() {
        val timeSlots = Appointment.getTimeSlots()
        val timeSlotArray = timeSlots.toTypedArray()
        
        AlertDialog.Builder(this)
            .setTitle("Select Time")
            .setItems(timeSlotArray) { _, which ->
                selectedTime = timeSlots[which]
                btnSelectTime.text = AppointmentManager.formatTimeForDisplay(selectedTime)
            }
            .show()
    }
    
    private fun showAppointmentTypePicker() {
        val appointmentTypes = Appointment.getAppointmentTypes()
        val typeArray = appointmentTypes.toTypedArray()
        
        AlertDialog.Builder(this)
            .setTitle("Select Appointment Type")
            .setItems(typeArray) { _, which ->
                selectedAppointmentType = appointmentTypes[which]
                btnSelectAppointmentType.text = selectedAppointmentType
            }
            .show()
    }
    
    private fun validateForm(): Boolean {
        if (selectedPet == null) {
            Toast.makeText(this, "Please select a pet", Toast.LENGTH_SHORT).show()
            return false
        }
        
        if (selectedDate.isEmpty()) {
            Toast.makeText(this, "Please select a date", Toast.LENGTH_SHORT).show()
            return false
        }
        
        if (selectedTime.isEmpty()) {
            Toast.makeText(this, "Please select a time", Toast.LENGTH_SHORT).show()
            return false
        }
        
        if (selectedAppointmentType.isEmpty()) {
            Toast.makeText(this, "Please select an appointment type", Toast.LENGTH_SHORT).show()
            return false
        }
        
        if (etReason.text.toString().trim().isEmpty()) {
            etReason.error = "Reason for visit is required"
            return false
        }
        
        return true
    }
    
    private fun bookAppointment() {
        lifecycleScope.launch {
            try {
                // Show loading state
                btnBookAppointment.isEnabled = false
                btnBookAppointment.text = "Checking availability..."
                
                // Check availability first
                val availabilityResult = AppointmentManager.checkAvailability(vetId, selectedDate, selectedTime)
                if (availabilityResult.isFailure || !availabilityResult.getOrNull()!!) {
                    Toast.makeText(this@AppointmentBookingActivity, "This time slot is not available. Please select another time.", Toast.LENGTH_LONG).show()
                    btnBookAppointment.isEnabled = true
                    btnBookAppointment.text = "Book Appointment"
                    return@launch
                }
                
                // Create appointment
                val appointment = Appointment(
                    vetId = vetId,
                    vetName = vetName,
                    vetAddress = vetAddress,
                    vetPhone = vetPhone,
                    petId = selectedPet!!.id,
                    petName = selectedPet!!.name,
                    appointmentDate = selectedDate,
                    appointmentTime = selectedTime,
                    appointmentDateTime = parseDateTime(selectedDate, selectedTime),
                    appointmentType = selectedAppointmentType,
                    reason = etReason.text.toString().trim(),
                    notes = etNotes.text.toString().trim(),
                    estimatedDuration = 30,
                    status = "Scheduled"
                )
                
                btnBookAppointment.isEnabled = true
                btnBookAppointment.text = "Book Appointment"
                showConfirmationDialog(appointment)
                
            } catch (e: Exception) {
                Toast.makeText(this@AppointmentBookingActivity, "Error checking availability: ${e.message}", Toast.LENGTH_SHORT).show()
                btnBookAppointment.isEnabled = true
                btnBookAppointment.text = "Book Appointment"
            }
        }
    }
    
    private fun parseDateTime(date: String, time: String): Long {
        val dateTimeString = "$date $time"
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        return sdf.parse(dateTimeString)?.time ?: 0L
    }
    
    private fun showConfirmationDialog(appointment: Appointment) {
        val message = """
            Appointment Details:
            
            Veterinarian: ${appointment.vetName}
            Address: ${appointment.vetAddress}
            Phone: ${appointment.vetPhone}
            
            Pet: ${appointment.petName}
            Date: ${AppointmentManager.formatDateForDisplay(appointment.appointmentDate)}
            Time: ${AppointmentManager.formatTimeForDisplay(appointment.appointmentTime)}
            Type: ${appointment.appointmentType}
            Reason: ${appointment.reason}
            ${if (appointment.notes.isNotEmpty()) "Notes: ${appointment.notes}" else ""}
            
            Would you like to confirm this appointment?
        """.trimIndent()
        
        AlertDialog.Builder(this)
            .setTitle("Confirm Appointment")
            .setMessage(message)
            .setPositiveButton("Confirm") { _, _ ->
                saveAppointment(appointment)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun saveAppointment(appointment: Appointment) {
        lifecycleScope.launch {
            try {
                btnBookAppointment.isEnabled = false
                btnBookAppointment.text = "Booking..."
                
                val result = AppointmentManager.createAppointment(appointment)
                if (result.isSuccess) {
                    showSuccessDialog()
                } else {
                    Toast.makeText(this@AppointmentBookingActivity, "Failed to book appointment: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@AppointmentBookingActivity, "Error booking appointment: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                btnBookAppointment.isEnabled = true
                btnBookAppointment.text = "Book Appointment"
            }
        }
    }
    
    private fun showSuccessDialog() {
        val message = """
            🎉 Appointment Successfully Booked!
            
            Your appointment has been confirmed and saved to your account.
            
            📅 Date: ${AppointmentManager.formatDateForDisplay(selectedDate)}
            ⏰ Time: ${AppointmentManager.formatTimeForDisplay(selectedTime)}
            🏥 Veterinarian: $vetName
            🐾 Pet: ${selectedPet?.name}
            📋 Type: $selectedAppointmentType
            
            You can view and manage your appointments from the main menu.
            The veterinary clinic will contact you for any updates.
        """.trimIndent()
        
        AlertDialog.Builder(this)
            .setTitle("✅ Appointment Confirmed!")
            .setMessage(message)
            .setPositiveButton("View My Appointments") { _, _ ->
                // Navigate to appointments
                val intent = Intent(this, AppointmentsActivity::class.java)
                startActivity(intent)
                setResult(RESULT_OK)
                finish()
            }
            .setNegativeButton("Done") { _, _ ->
                setResult(RESULT_OK)
                finish()
            }
            .setCancelable(false)
            .show()
    }
} 