package com.prajwalkulkarni.vetcarechatbot

import android.content.Context
import android.util.Log
import com.google.android.gms.maps.model.LatLng
import kotlin.random.Random

object VetService {
    
    private const val TAG = "VetService"
    private var placesService: PlacesService? = null
    
    fun initialize(context: Context) {
        if (placesService == null) {
            placesService = PlacesService(context)
        }
    }
    
    suspend fun findNearbyVets(
        location: LatLng,
        context: Context,
        radius: Int = 5000,
        openNow: Boolean? = null,
        minRating: Float? = null,
        keyword: String? = null,
        withPhotos: Boolean = false
    ): List<Veterinarian> {
        return try {
            Log.d(TAG, "Initializing VetService...")
            initialize(context)
            
            Log.d(TAG, "Calling PlacesService.findNearbyVeterinarians...")
            val result = placesService?.findNearbyVeterinarians(location, radius, openNow, minRating, keyword, withPhotos)
            
            if (result.isNullOrEmpty()) {
                Log.w(TAG, "No results from PlacesService, trying fallback with mock data")
                // Fallback to mock data if API fails
                generateMockVets(location)
            } else {
                Log.d(TAG, "Found ${result.size} veterinarians from PlacesService")
                result
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error finding nearby vets, using fallback", e)
            // Fallback to mock data on error
            generateMockVets(location)
        }
    }
    
    suspend fun fetchPhoneNumber(context: Context, placeId: String): String? {
        initialize(context)
        return placesService?.fetchPhoneNumber(placeId)
    }
    
    fun generateMockVets(userLocation: LatLng): List<Veterinarian> {
        val mockVets = mutableListOf<Veterinarian>()
        
        // Generate some mock veterinarians around the user's location
        val mockLocations = listOf(
            LatLng(userLocation.latitude + 0.01, userLocation.longitude + 0.01),
            LatLng(userLocation.latitude - 0.008, userLocation.longitude + 0.005),
            LatLng(userLocation.latitude + 0.005, userLocation.longitude - 0.01),
            LatLng(userLocation.latitude - 0.012, userLocation.longitude - 0.008),
            LatLng(userLocation.latitude + 0.015, userLocation.longitude + 0.003)
        )
        
        val vetNames = listOf(
            "Paws & Care Veterinary Clinic",
            "Animal Wellness Center",
            "Pet Care Veterinary Hospital",
            "Companion Animal Clinic",
            "VetCare Animal Hospital"
        )
        
        val addresses = listOf(
            "123 Main Street, Downtown",
            "456 Oak Avenue, Westside",
            "789 Pine Road, Eastside",
            "321 Elm Street, Northside",
            "654 Maple Drive, Southside"
        )
        
        val phones = listOf(
            "+1-555-0101",
            "+1-555-0102",
            "+1-555-0103",
            "+1-555-0104",
            "+1-555-0105"
        )
        
        val specialties = listOf(
            listOf("General Practice", "Surgery", "Dental Care"),
            listOf("Emergency Care", "Internal Medicine", "Radiology"),
            listOf("Preventive Care", "Vaccinations", "Microchipping"),
            listOf("Orthopedics", "Physical Therapy", "Rehabilitation"),
            listOf("Dermatology", "Allergy Treatment", "Nutrition")
        )
        
        // Sample veterinary clinic images from Unsplash
        val photoUrls = listOf(
            "https://images.unsplash.com/photo-1551601651-2a8555f1a136?w=400&h=300&fit=crop",
            "https://images.unsplash.com/photo-1583337130417-3346a1be7dee?w=400&h=300&fit=crop",
            "https://images.unsplash.com/photo-1601758228041-f3b2795255f1?w=400&h=300&fit=crop",
            "https://images.unsplash.com/photo-1576091160399-112ba8d25d1f?w=400&h=300&fit=crop",
            "https://images.unsplash.com/photo-1583337130417-3346a1be7dee?w=400&h=300&fit=crop"
        )
        
        mockLocations.forEachIndexed { index, location ->
            val distance = calculateDistance(userLocation, location)
            val isOpen = Random.nextInt(0, 2) == 1 // Random open/closed status
            
            val vet = Veterinarian(
                id = "vet_$index",
                name = vetNames[index],
                address = addresses[index],
                phone = phones[index],
                email = "contact@${vetNames[index].lowercase().replace(" ", "").replace("&", "")}.com",
                rating = Random.nextDouble(3.5, 5.0).toFloat(),
                distance = distance,
                location = location,
                specialties = specialties[index],
                isOpen = isOpen,
                openingHours = "Mon-Fri: 8:00 AM - 6:00 PM, Sat: 9:00 AM - 4:00 PM",
                website = null,
                photoUrl = photoUrls[index]
            )
            mockVets.add(vet)
        }
        
        // Sort by distance
        return mockVets.sortedBy { it.distance }
    }
    
    private fun calculateDistance(location1: LatLng, location2: LatLng): Double {
        val lat1 = Math.toRadians(location1.latitude)
        val lat2 = Math.toRadians(location2.latitude)
        val deltaLat = Math.toRadians(location2.latitude - location1.latitude)
        val deltaLon = Math.toRadians(location2.longitude - location1.longitude)
        
        val a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2) +
                Math.cos(lat1) * Math.cos(lat2) *
                Math.sin(deltaLon / 2) * Math.sin(deltaLon / 2)
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        
        // Earth's radius in kilometers
        val earthRadius = 6371.0
        return earthRadius * c
    }
} 