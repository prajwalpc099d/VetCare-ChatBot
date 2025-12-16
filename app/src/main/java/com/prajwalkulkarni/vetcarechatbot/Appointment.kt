package com.prajwalkulkarni.vetcarechatbot

import java.text.SimpleDateFormat
import java.util.*

data class Appointment(
    val id: String = "",
    val userId: String = "",
    val vetId: String = "",
    val vetName: String = "",
    val vetAddress: String = "",
    val vetPhone: String = "",
    val petId: String = "",
    val petName: String = "",
    val appointmentDate: String = "", // Format: "yyyy-MM-dd"
    val appointmentTime: String = "", // Format: "HH:mm"
    val appointmentDateTime: Long = 0L, // Unix timestamp for sorting
    val appointmentType: String = "", // "Checkup", "Vaccination", "Emergency", "Surgery", "Grooming", "Other"
    val reason: String = "",
    val notes: String = "",
    val status: String = "Scheduled", // "Scheduled", "Confirmed", "Completed", "Cancelled", "Rescheduled"
    val createdAt: String = "",
    val updatedAt: String = "",
    val reminderSent: Boolean = false,
    val estimatedDuration: Int = 30, // in minutes
    val cost: Double = 0.0,
    val paymentStatus: String = "Pending" // "Pending", "Paid", "Refunded"
) {
    companion object {
        fun getAppointmentTypes(): List<String> {
            return listOf(
                "General Checkup",
                "Vaccination",
                "Emergency",
                "Surgery",
                "Grooming",
                "Dental Care",
                "Behavioral Consultation",
                "Follow-up Visit",
                "Other"
            )
        }
        
        fun getTimeSlots(): List<String> {
            return listOf(
                "09:00", "09:30", "10:00", "10:30", "11:00", "11:30",
                "12:00", "12:30", "13:00", "13:30", "14:00", "14:30",
                "15:00", "15:30", "16:00", "16:30", "17:00", "17:30"
            )
        }
        
        fun formatDateTime(date: String, time: String): String {
            return "$date at $time"
        }
        
        fun getStatusColor(status: String): Int {
            return when (status.lowercase()) {
                "scheduled" -> android.R.color.holo_blue_dark
                "confirmed" -> android.R.color.holo_green_dark
                "completed" -> android.R.color.holo_green_light
                "cancelled" -> android.R.color.holo_red_dark
                "rescheduled" -> android.R.color.holo_orange_dark
                else -> android.R.color.darker_gray
            }
        }
        
        fun getStatusText(status: String): String {
            return when (status.lowercase()) {
                "scheduled" -> "Scheduled"
                "confirmed" -> "Confirmed"
                "completed" -> "Completed"
                "cancelled" -> "Cancelled"
                "rescheduled" -> "Rescheduled"
                else -> status
            }
        }
    }
}