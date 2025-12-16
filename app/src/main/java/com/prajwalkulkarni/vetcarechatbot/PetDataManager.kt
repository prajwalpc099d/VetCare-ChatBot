package com.prajwalkulkarni.vetcarechatbot

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.toObject
import com.google.firebase.firestore.ktx.firestore
import kotlinx.coroutines.tasks.await

object PetDataManager {
    private val pets = mutableListOf<Pet>()
    private val healthRecords = mutableListOf<HealthRecord>()
    private val db = FirebaseFirestore.getInstance()
    private val TAG = "PetDataManager"

    suspend fun addPet(pet: Pet): Boolean {
        return try {
            pets.add(pet)
            db.collection("pets").document(pet.id).set(pet).await()
            Log.d(TAG, "Pet added successfully: ${pet.name}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error adding pet to Firestore", e)
            pets.remove(pet) // Remove from local list if Firestore fails
            false
        }
    }

    suspend fun removePet(petId: String): Boolean {
        return try {
            pets.removeAll { it.id == petId }
            healthRecords.removeAll { it.petId == petId }
            db.collection("pets").document(petId).delete().await()
            // Also delete associated health records
            val recordsToDelete = db.collection("healthRecords").whereEqualTo("petId", petId).get().await()
            for (doc in recordsToDelete.documents) {
                doc.reference.delete().await()
            }
            Log.d(TAG, "Pet removed successfully: $petId")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error removing pet from Firestore", e)
            false
        }
    }

    fun getPets(): List<Pet> {
        return pets.toList()
    }

    fun getPetsForUser(userId: String): List<Pet> {
        return pets.filter { it.ownerId == userId }
    }

    suspend fun addHealthRecord(record: HealthRecord): Boolean {
        return try {
            healthRecords.add(record)
            db.collection("healthRecords").document(record.id).set(record).await()
            Log.d(TAG, "Health record added successfully: ${record.title}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error adding health record to Firestore", e)
            healthRecords.remove(record) // Remove from local list if Firestore fails
            false
        }
    }

    fun getHealthRecordsForPet(petId: String): List<HealthRecord> {
        return healthRecords.filter { it.petId == petId }
    }

    fun getAllHealthRecords(): List<HealthRecord> {
        return healthRecords.toList()
    }

    fun getHealthRecordsForUser(userId: String): List<HealthRecord> {
        val userPetIds = pets.filter { it.ownerId == userId }.map { it.id }
        return healthRecords.filter { it.petId in userPetIds }
    }

    fun clearAllData() {
        pets.clear()
        healthRecords.clear()
    }

    suspend fun updatePet(updatedPet: Pet): Boolean {
        return try {
            val index = pets.indexOfFirst { it.id == updatedPet.id }
            if (index != -1) {
                pets[index] = updatedPet
                db.collection("pets").document(updatedPet.id).set(updatedPet).await()
                Log.d(TAG, "Pet updated successfully: ${updatedPet.name}")
                true
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error updating pet in Firestore", e)
            false
        }
    }

    fun getPetById(petId: String): Pet? {
        return pets.find { it.id == petId }
    }

    fun getPetByName(name: String): Pet? {
        return pets.find { it.name.equals(name, ignoreCase = true) }
    }

    suspend fun loadPetsForCurrentUser(): Boolean {
        return try {
            val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return false
            Log.d(TAG, "Loading pets for user: $userId")
            
            val snapshot = db.collection("pets").whereEqualTo("ownerId", userId).get().await()
            pets.clear()
            for (doc in snapshot.documents) {
                val pet = doc.toObject(Pet::class.java)
                if (pet != null) {
                    pets.add(pet)
                    Log.d(TAG, "Loaded pet: ${pet.name}")
                }
            }
            
            // Also load health records for these pets
            val petIds = pets.map { it.id }
            if (petIds.isNotEmpty()) {
                val recordsSnapshot = db.collection("healthRecords")
                    .whereIn("petId", petIds)
                    .get().await()
                
                healthRecords.clear()
                for (doc in recordsSnapshot.documents) {
                    val record = doc.toObject(HealthRecord::class.java)
                    if (record != null) {
                        healthRecords.add(record)
                        Log.d(TAG, "Loaded health record: ${record.title}")
                    }
                }
            }
            
            Log.d(TAG, "Successfully loaded ${pets.size} pets and ${healthRecords.size} health records")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error loading pets from Firestore", e)
            false
        }
    }
} 