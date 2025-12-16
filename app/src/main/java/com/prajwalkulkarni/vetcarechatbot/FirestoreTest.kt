package com.prajwalkulkarni.vetcarechatbot

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

object FirestoreTest {
    private const val TAG = "FirestoreTest"
    
    suspend fun testPetDeserialization() {
        try {
            val db = FirebaseFirestore.getInstance()
            
            // Test creating a pet
            val testPet = Pet(
                name = "Test Pet",
                species = "Dog",
                breed = "Golden Retriever",
                age = "3",
                weight = "25.5",
                ownerId = "test-user-id"
            )
            
            // Save to Firestore
            db.collection("test_pets").document(testPet.id).set(testPet).await()
            Log.d(TAG, "Test pet saved successfully")
            
            // Read from Firestore (this is where the deserialization error was occurring)
            val doc = db.collection("test_pets").document(testPet.id).get().await()
            val retrievedPet = doc.toObject(Pet::class.java)
            
            if (retrievedPet != null) {
                Log.d(TAG, "Pet deserialization successful: ${retrievedPet.name}")
            } else {
                Log.e(TAG, "Pet deserialization failed")
            }
            
            // Clean up test data
            db.collection("test_pets").document(testPet.id).delete().await()
            
        } catch (e: Exception) {
            Log.e(TAG, "Firestore test failed", e)
        }
    }
    
    suspend fun testHealthRecordDeserialization() {
        try {
            val db = FirebaseFirestore.getInstance()
            
            // Test creating a health record
            val testRecord = HealthRecord(
                petId = "test-pet-id",
                type = "vaccination",
                title = "Rabies Vaccine",
                description = "Annual rabies vaccination",
                date = "2024-01-15",
                nextDue = "2025-01-15",
                vetName = "Dr. Smith"
            )
            
            // Save to Firestore
            db.collection("test_records").document(testRecord.id).set(testRecord).await()
            Log.d(TAG, "Test health record saved successfully")
            
            // Read from Firestore
            val doc = db.collection("test_records").document(testRecord.id).get().await()
            val retrievedRecord = doc.toObject(HealthRecord::class.java)
            
            if (retrievedRecord != null) {
                Log.d(TAG, "Health record deserialization successful: ${retrievedRecord.title}")
            } else {
                Log.e(TAG, "Health record deserialization failed")
            }
            
            // Clean up test data
            db.collection("test_records").document(testRecord.id).delete().await()
            
        } catch (e: Exception) {
            Log.e(TAG, "Health record Firestore test failed", e)
        }
    }
} 