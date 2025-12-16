package com.prajwalkulkarni.vetcarechatbot

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class AppointmentsActivity : AppCompatActivity() {
    
    private lateinit var recyclerView: RecyclerView
    private lateinit var appointmentsAdapter: AppointmentsAdapter
    private lateinit var tvNoAppointments: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var auth: FirebaseAuth
    
    private val appointments = mutableListOf<Appointment>()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_appointments)
        
        auth = FirebaseAuth.getInstance()
        
        // Check if user is authenticated
        val currentUser = auth.currentUser
        if (currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        
        initializeViews()
        setupRecyclerView()
        loadAppointments()
    }
    
    private fun initializeViews() {
        recyclerView = findViewById(R.id.recyclerViewAppointments)
        tvNoAppointments = findViewById(R.id.tvNoAppointments)
        progressBar = findViewById(R.id.progressBar)
        
        findViewById<ImageButton>(R.id.btnBack).setOnClickListener {
            finish()
        }
    }
    
    private fun setupRecyclerView() {
        appointmentsAdapter = AppointmentsAdapter(appointments) { appointment ->
            showAppointmentDetails(appointment)
        }
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = appointmentsAdapter
    }
    
    private fun loadAppointments() {
        lifecycleScope.launch {
            try {
                progressBar.visibility = ProgressBar.VISIBLE
                tvNoAppointments.visibility = TextView.GONE
                
                val result = AppointmentManager.getUserAppointments()
                if (result.isSuccess) {
                    appointments.clear()
                    appointments.addAll(result.getOrNull() ?: emptyList())
                    appointmentsAdapter.notifyDataSetChanged()
                    
                    if (appointments.isEmpty()) {
                        tvNoAppointments.visibility = TextView.VISIBLE
                        tvNoAppointments.text = """
                            📅 No Appointments Found
                            
                            You haven't booked any appointments yet.
                            
                            To book an appointment:
                            1. Go to "Find Veterinarians" from the menu
                            2. Select a veterinarian
                            3. Tap "Book Appointment"
                            4. Fill in the details and confirm
                            
                            Your appointments will appear here once booked.
                        """.trimIndent()
                    } else {
                        tvNoAppointments.visibility = TextView.GONE
                    }
                } else {
                    Toast.makeText(this@AppointmentsActivity, "Failed to load appointments: ${result.exceptionOrNull()?.message}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@AppointmentsActivity, "Error loading appointments: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                progressBar.visibility = ProgressBar.GONE
            }
        }
    }
    
    private fun showAppointmentDetails(appointment: Appointment) {
        val message = """
            Appointment Details:
            
            Veterinarian: ${appointment.vetName}
            Address: ${appointment.vetAddress}
            Phone: ${appointment.vetPhone}
            
            Pet: ${appointment.petName}
            Date: ${AppointmentManager.formatDateForDisplay(appointment.appointmentDate)}
            Time: ${AppointmentManager.formatTimeForDisplay(appointment.appointmentTime)}
            Type: ${appointment.appointmentType}
            Status: ${Appointment.getStatusText(appointment.status)}
            Reason: ${appointment.reason}
            ${if (appointment.notes.isNotEmpty()) "Notes: ${appointment.notes}" else ""}
        """.trimIndent()
        
        val builder = AlertDialog.Builder(this)
            .setTitle("Appointment Details")
            .setMessage(message)
            .setPositiveButton("OK", null)
        
        // Add cancel option for scheduled appointments
        if (appointment.status == "Scheduled" || appointment.status == "Confirmed") {
            builder.setNegativeButton("Cancel Appointment") { _, _ ->
                showCancelConfirmation(appointment)
            }
        }
        
        builder.show()
    }
    
    private fun showCancelConfirmation(appointment: Appointment) {
        AlertDialog.Builder(this)
            .setTitle("Cancel Appointment")
            .setMessage("Are you sure you want to cancel this appointment? This action cannot be undone.")
            .setPositiveButton("Yes, Cancel") { _, _ ->
                cancelAppointment(appointment)
            }
            .setNegativeButton("No", null)
            .show()
    }
    
    private fun cancelAppointment(appointment: Appointment) {
        lifecycleScope.launch {
            try {
                val result = AppointmentManager.cancelAppointment(appointment.id)
                if (result.isSuccess) {
                    Toast.makeText(this@AppointmentsActivity, "Appointment cancelled successfully", Toast.LENGTH_SHORT).show()
                    loadAppointments() // Refresh the list
                } else {
                    Toast.makeText(this@AppointmentsActivity, "Failed to cancel appointment: ${result.exceptionOrNull()?.message}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@AppointmentsActivity, "Error cancelling appointment: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    override fun onResume() {
        super.onResume()
        loadAppointments() // Refresh when returning to this activity
    }
}

class AppointmentsAdapter(
    private val appointments: List<Appointment>,
    private val onAppointmentClick: (Appointment) -> Unit
) : RecyclerView.Adapter<AppointmentsAdapter.AppointmentViewHolder>() {
    
    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): AppointmentViewHolder {
        val view = android.view.LayoutInflater.from(parent.context)
            .inflate(R.layout.item_appointment, parent, false)
        return AppointmentViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: AppointmentViewHolder, position: Int) {
        holder.bind(appointments[position])
    }
    
    override fun getItemCount(): Int = appointments.size
    
    inner class AppointmentViewHolder(itemView: android.view.View) : RecyclerView.ViewHolder(itemView) {
        private val tvVetName: TextView = itemView.findViewById(R.id.tvVetName)
        private val tvPetName: TextView = itemView.findViewById(R.id.tvPetName)
        private val tvDate: TextView = itemView.findViewById(R.id.tvDate)
        private val tvTime: TextView = itemView.findViewById(R.id.tvTime)
        private val tvType: TextView = itemView.findViewById(R.id.tvType)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        private val tvReason: TextView = itemView.findViewById(R.id.tvReason)
        
        fun bind(appointment: Appointment) {
            tvVetName.text = appointment.vetName
            tvPetName.text = appointment.petName
            tvDate.text = AppointmentManager.formatDateForDisplay(appointment.appointmentDate)
            tvTime.text = AppointmentManager.formatTimeForDisplay(appointment.appointmentTime)
            tvType.text = appointment.appointmentType
            tvStatus.text = Appointment.getStatusText(appointment.status)
            tvReason.text = appointment.reason
            
            // Set status color
            val statusColor = itemView.context.getColor(Appointment.getStatusColor(appointment.status))
            tvStatus.setTextColor(statusColor)
            
            itemView.setOnClickListener {
                onAppointmentClick(appointment)
            }
        }
    }
}
