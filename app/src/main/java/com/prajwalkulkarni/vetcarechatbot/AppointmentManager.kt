package com.prajwalkulkarni.vetcarechatbot

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

object AppointmentManager {
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    
    suspend fun createAppointment(appointment: Appointment): Result<String> {
        return try {
            val currentUser = auth.currentUser
            if (currentUser == null) {
                return Result.failure(Exception("User not authenticated"))
            }
            
            val appointmentId = db.collection("appointments").document().id
            val appointmentWithId = appointment.copy(
                id = appointmentId,
                userId = currentUser.uid,
                createdAt = getCurrentDateTime(),
                updatedAt = getCurrentDateTime()
            )
            
            db.collection("appointments").document(appointmentId).set(appointmentWithId).await()
            Result.success(appointmentId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getUserAppointments(): Result<List<Appointment>> {
        return try {
            val currentUser = auth.currentUser
            if (currentUser == null) {
                return Result.failure(Exception("User not authenticated"))
            }
            
            val snapshot = db.collection("appointments")
                .whereEqualTo("userId", currentUser.uid)
                .orderBy("appointmentDateTime", Query.Direction.ASCENDING)
                .get()
                .await()
            
            val appointments = snapshot.documents.mapNotNull { document ->
                try {
                    document.toObject(Appointment::class.java)
                } catch (e: Exception) {
                    null
                }
            }
            
            Result.success(appointments)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getUpcomingAppointments(): Result<List<Appointment>> {
        return try {
            val currentUser = auth.currentUser
            if (currentUser == null) {
                return Result.failure(Exception("User not authenticated"))
            }
            
            val currentTime = System.currentTimeMillis()
            val snapshot = db.collection("appointments")
                .whereEqualTo("userId", currentUser.uid)
                .get()
                .await()
            
            val appointments = snapshot.documents.mapNotNull { document ->
                try {
                    document.toObject(Appointment::class.java)
                } catch (e: Exception) {
                    null
                }
            }.filter { appointment ->
                appointment.appointmentDateTime > currentTime && 
                appointment.status in listOf("Scheduled", "Confirmed")
            }.sortedBy { it.appointmentDateTime }
            
            Result.success(appointments)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun updateAppointment(appointment: Appointment): Result<Unit> {
        return try {
            val currentUser = auth.currentUser
            if (currentUser == null) {
                return Result.failure(Exception("User not authenticated"))
            }
            
            if (appointment.userId != currentUser.uid) {
                return Result.failure(Exception("Unauthorized access"))
            }
            
            val updatedAppointment = appointment.copy(updatedAt = getCurrentDateTime())
            db.collection("appointments").document(appointment.id).set(updatedAppointment).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun cancelAppointment(appointmentId: String): Result<Unit> {
        return try {
            val currentUser = auth.currentUser
            if (currentUser == null) {
                return Result.failure(Exception("User not authenticated"))
            }
            
            val appointmentRef = db.collection("appointments").document(appointmentId)
            val appointment = appointmentRef.get().await().toObject(Appointment::class.java)
            
            if (appointment?.userId != currentUser.uid) {
                return Result.failure(Exception("Unauthorized access"))
            }
            
            val updatedAppointment = appointment.copy(
                status = "Cancelled",
                updatedAt = getCurrentDateTime()
            )
            
            appointmentRef.set(updatedAppointment).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getAppointmentById(appointmentId: String): Result<Appointment?> {
        return try {
            val currentUser = auth.currentUser
            if (currentUser == null) {
                return Result.failure(Exception("User not authenticated"))
            }
            
            val document = db.collection("appointments").document(appointmentId).get().await()
            if (!document.exists()) {
                return Result.success(null)
            }
            
            val appointment = document.toObject(Appointment::class.java)
            if (appointment?.userId != currentUser.uid) {
                return Result.failure(Exception("Unauthorized access"))
            }
            
            Result.success(appointment)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun checkAvailability(vetId: String, date: String, time: String): Result<Boolean> {
        return try {
            // First, try to get all appointments for this vet on this date
            val snapshot = db.collection("appointments")
                .whereEqualTo("vetId", vetId)
                .whereEqualTo("appointmentDate", date)
                .get()
                .await()
            
            // Check if any appointment at the same time is already scheduled
            val hasConflict = snapshot.documents.any { document ->
                try {
                    val appointment = document.toObject(Appointment::class.java)
                    appointment?.appointmentTime == time && 
                    appointment?.status in listOf("Scheduled", "Confirmed")
                } catch (e: Exception) {
                    false
                }
            }
            
            Result.success(!hasConflict)
        } catch (e: Exception) {
            // If the query fails due to permissions, assume the slot is available
            // This is a fallback to prevent blocking users from booking appointments
            android.util.Log.w("AppointmentManager", "Availability check failed, assuming slot is available: ${e.message}")
            Result.success(true)
        }
    }
    
    private fun getCurrentDateTime(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        return sdf.format(Date())
    }
    
    private fun parseDateTime(date: String, time: String): Long {
        val dateTimeString = "$date $time"
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        return sdf.parse(dateTimeString)?.time ?: 0L
    }
    
    fun formatDateForDisplay(dateString: String): String {
        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val outputFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            val date = inputFormat.parse(dateString)
            outputFormat.format(date ?: Date())
        } catch (e: Exception) {
            dateString
        }
    }
    
    fun formatTimeForDisplay(timeString: String): String {
        return try {
            val inputFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            val outputFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
            val time = inputFormat.parse(timeString)
            outputFormat.format(time ?: Date())
        } catch (e: Exception) {
            timeString
        }
    }
}
