package com.prajwalkulkarni.vetcarechatbot

import android.content.Context
import android.util.Log
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import android.location.Location
import java.net.URLEncoder

class PlacesService(private val context: Context) {
    private val TAG = "PlacesService"
    private val apiKey = context.getString(R.string.google_maps_key)
    private val client = OkHttpClient()

    suspend fun findNearbyVeterinarians(
        location: LatLng,
        radius: Int = 5000,
        openNow: Boolean? = null,
        minRating: Float? = null,
        keyword: String? = null,
        withPhotos: Boolean = false
    ): List<Veterinarian> {
        return withContext(Dispatchers.IO) {
            try {
                Log.d(TAG, "Building Google Places API URL...")
                var url = "https://maps.googleapis.com/maps/api/place/nearbysearch/json" +
                        "?location=${location.latitude},${location.longitude}" +
                        "&radius=$radius" +
                        "&type=veterinary_care" +
                        "&key=$apiKey"
                if (openNow == true) url += "&opennow=true"
                if (!keyword.isNullOrBlank()) url += "&keyword=" + URLEncoder.encode(keyword, "UTF-8")
                
                Log.d(TAG, "Making request to: $url")
                val request = Request.Builder().url(url).build()
                val response = client.newCall(request).execute()
                
                if (!response.isSuccessful) {
                    Log.e(TAG, "API request failed with code: ${response.code}")
                    return@withContext emptyList()
                }
                
                val body = response.body?.string() ?: return@withContext emptyList()
                Log.d(TAG, "API response received, parsing...")
                
                val json = JSONObject(body)
                
                // Check for API errors
                val status = json.optString("status", "UNKNOWN_ERROR")
                if (status != "OK") {
                    Log.e(TAG, "Google Places API error: $status")
                    Log.e(TAG, "Error message: ${json.optString("error_message", "No error message")}")
                    return@withContext emptyList()
                }
                
                val results = json.getJSONArray("results")
                Log.d(TAG, "Found ${results.length()} results from API")
                
                val vets = mutableListOf<Veterinarian>()
                for (i in 0 until results.length()) {
                    try {
                        val item = results.getJSONObject(i)
                        val geometry = item.getJSONObject("geometry").getJSONObject("location")
                        val lat = geometry.getDouble("lat")
                        val lng = geometry.getDouble("lng")
                        val name = item.optString("name", "Unknown Vet")
                        val address = item.optString("vicinity", "Address not available")
                        val placeId = item.optString("place_id", "")
                        val rating = item.optDouble("rating", 4.0).toFloat()
                        val openNowResult = item.optJSONObject("opening_hours")?.optBoolean("open_now") ?: false

                        // Calculate distance in km
                        val resultsArray = FloatArray(1)
                        Location.distanceBetween(
                            location.latitude, location.longitude,
                            lat, lng,
                            resultsArray
                        )
                        val distanceKm = resultsArray[0] / 1000.0

                        // Get photo reference if available
                        var photoUrl: String? = null
                        val photosArray = item.optJSONArray("photos")
                        if (photosArray != null && photosArray.length() > 0) {
                            val photoRef = photosArray.getJSONObject(0).optString("photo_reference", null)
                            if (!photoRef.isNullOrBlank()) {
                                photoUrl = "https://maps.googleapis.com/maps/api/place/photo?maxwidth=400&photoreference=$photoRef&key=$apiKey"
                                Log.d(TAG, "Found photo for $name: $photoUrl")
                            } else {
                                Log.d(TAG, "No photo reference for $name")
                            }
                        } else {
                            Log.d(TAG, "No photos array for $name")
                        }

                        val vet = Veterinarian(
                            id = placeId,
                            name = name,
                            address = address,
                            phone = "", // Not available in Nearby Search
                            email = "",
                            rating = rating,
                            distance = distanceKm,
                            location = LatLng(lat, lng),
                            specialties = listOf("General Practice"),
                            isOpen = openNowResult,
                            openingHours = "",
                            website = null,
                            photoUrl = photoUrl
                        )
                        vets.add(vet)
                        Log.d(TAG, "Added vet: $name at distance ${String.format("%.2f", distanceKm)} km")
                    } catch (e: Exception) {
                        Log.e(TAG, "Error parsing vet item $i", e)
                        // Continue with next item
                    }
                }
                
                // Apply minRating and withPhotos filters after fetching
                val filteredVets = vets.filter { vet ->
                    (minRating == null || vet.rating >= minRating) &&
                    (!withPhotos || !vet.photoUrl.isNullOrBlank())
                }
                
                Log.d(TAG, "Returning ${filteredVets.size} filtered veterinarians")
                filteredVets
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching real veterinarians", e)
                emptyList()
            }
        }
    }

    suspend fun fetchPhoneNumber(placeId: String): String? {
        return withContext(Dispatchers.IO) {
            val url = "https://maps.googleapis.com/maps/api/place/details/json" +
                    "?place_id=$placeId" +
                    "&fields=formatted_phone_number" +
                    "&key=$apiKey"
            val request = Request.Builder().url(url).build()
            try {
                val response = client.newCall(request).execute()
                val body = response.body?.string() ?: return@withContext null
                val json = JSONObject(body)
                val result = json.optJSONObject("result")
                result?.optString("formatted_phone_number")
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching phone number for $placeId", e)
                null
            }
        }
    }
} 