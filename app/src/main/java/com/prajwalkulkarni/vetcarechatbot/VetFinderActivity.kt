package com.prajwalkulkarni.vetcarechatbot

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import android.widget.ImageButton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*
import com.google.firebase.auth.FirebaseAuth
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.LinearLayout
import android.widget.Button
import com.google.android.material.bottomsheet.BottomSheetDialog
import android.widget.SeekBar
import android.widget.CheckBox
import android.widget.RadioGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.RatingBar
import com.bumptech.glide.Glide

class VetFinderActivity : AppCompatActivity(), OnMapReadyCallback {
    
    private lateinit var mMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var recyclerView: RecyclerView
    private lateinit var vetAdapter: VetAdapter
    private var currentLocation: LatLng? = null
    private val veterinarians = mutableListOf<Veterinarian>()
    private lateinit var auth: FirebaseAuth
    private lateinit var progressBar: ProgressBar
    private lateinit var tvVetCount: TextView
    private lateinit var llNoResults: LinearLayout
    private var currentSearchRadius = 5000 // 5km default
    private var filterOpenNow: Boolean? = null
    private var filterMinRating: Float? = null
    private var filterKeyword: String? = null
    private var filterWithPhotos: Boolean = false
    private var selectedVetId: String? = null
    private val markerMap = mutableMapOf<String, com.google.android.gms.maps.model.Marker>()
    
    companion object {
        private const val LOCATION_PERMISSION_REQUEST_CODE = 1001
        private const val TAG = "VetFinderActivity"
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_vet_finder)
        
        auth = FirebaseAuth.getInstance()
        
        // Check if user is authenticated
        val currentUser = auth.currentUser
        if (currentUser == null) {
            // User is not authenticated, redirect to LoginActivity
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        
        // Initialize location services
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        
        // Initialize map
        try {
            val mapFragment = supportFragmentManager
                .findFragmentById(R.id.map) as SupportMapFragment
            mapFragment.getMapAsync(this)
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing map fragment", e)
            Toast.makeText(this, "Map not available. Using list view only.", Toast.LENGTH_LONG).show()
        }
        
        // Initialize RecyclerView
        recyclerView = findViewById(R.id.recyclerViewVets)
        recyclerView.layoutManager = LinearLayoutManager(this)
        vetAdapter = VetAdapter(
            veterinarians = veterinarians,
            onVetDetailsClick = { vet ->
                // Handle vet details click - show details dialog
                selectedVetId = vet.id
                highlightVetOnMap(vet)
                showVetDetailsDialog(vet)
            },
            onBookAppointmentClick = { vet ->
                // Handle book appointment click - open appointment booking
                openAppointmentBooking(vet)
            },
            onVetBound = { vet, _ ->
                // Optionally, could highlight if needed
            }
        )
        recyclerView.adapter = vetAdapter
        
        // Initialize UI elements
        progressBar = findViewById(R.id.progressBar)
        tvVetCount = findViewById(R.id.tvVetCount)
        llNoResults = findViewById(R.id.llNoResults)
        
        // Floating action button for location
        findViewById<ImageButton>(R.id.fabMyLocation).setOnClickListener {
            getCurrentLocation()
        }
        
        // Refresh button
        findViewById<ImageButton>(R.id.fabRefresh).setOnClickListener {
            if (currentLocation != null) {
                findNearbyVets()
            } else {
                getCurrentLocation()
            }
        }
        
        // Increase radius button
        findViewById<Button>(R.id.btnIncreaseRadius).setOnClickListener {
            currentSearchRadius *= 2 // Double the search radius
            findNearbyVets()
        }

        findViewById<ImageButton>(R.id.btnFilter).setOnClickListener {
            showFilterDialog()
        }
        
        // Test button for debugging - long press on refresh to show mock data
        findViewById<ImageButton>(R.id.fabRefresh).setOnLongClickListener {
            Log.d(TAG, "Long press detected - showing mock data for testing")
            showMockDataForTesting()
            true
        }
        
        // Check permissions and get location
        checkLocationPermission()
    }
    
    private fun checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            getCurrentLocation()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                LOCATION_PERMISSION_REQUEST_CODE
            )
        }
    }
    
    private fun getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
                location?.let {
                    currentLocation = LatLng(it.latitude, it.longitude)
                    mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLocation!!, 12f))
                    findNearbyVets()
                }
            }
        }
    }
    
    private fun showFilterDialog() {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.filter_dialog, null)
        dialog.setContentView(view)

        val seekRadius = view.findViewById<SeekBar>(R.id.seekRadius)
        val tvRadiusValue = view.findViewById<TextView>(R.id.tvRadiusValue)
        val cbOpenNow = view.findViewById<CheckBox>(R.id.cbOpenNow)
        val rgMinRating = view.findViewById<RadioGroup>(R.id.rgMinRating)
        val etKeyword = view.findViewById<EditText>(R.id.etKeyword)
        val cbWithPhotos = view.findViewById<CheckBox>(R.id.cbWithPhotos)
        val btnApply = view.findViewById<Button>(R.id.btnApplyFilters)

        // Set initial values
        seekRadius.progress = (currentSearchRadius / 1000).coerceIn(2, 20)
        tvRadiusValue.text = "${seekRadius.progress} km"
        cbOpenNow.isChecked = filterOpenNow == true
        cbWithPhotos.isChecked = filterWithPhotos
        etKeyword.setText(filterKeyword ?: "")
        when (filterMinRating) {
            3.0f -> rgMinRating.check(R.id.rbRating3)
            3.5f -> rgMinRating.check(R.id.rbRating35)
            4.0f -> rgMinRating.check(R.id.rbRating4)
            4.5f -> rgMinRating.check(R.id.rbRating45)
        }

        seekRadius.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                tvRadiusValue.text = "$progress km"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        btnApply.setOnClickListener {
            currentSearchRadius = seekRadius.progress * 1000
            filterOpenNow = if (cbOpenNow.isChecked) true else null
            filterWithPhotos = cbWithPhotos.isChecked
            filterKeyword = etKeyword.text.toString().takeIf { it.isNotBlank() }
            filterMinRating = when (rgMinRating.checkedRadioButtonId) {
                R.id.rbRating3 -> 3.0f
                R.id.rbRating35 -> 3.5f
                R.id.rbRating4 -> 4.0f
                R.id.rbRating45 -> 4.5f
                else -> null
            }
            dialog.dismiss()
            findNearbyVets()
        }
        dialog.show()
    }
    
    private fun findNearbyVets() {
        currentLocation?.let { location ->
            Log.d(TAG, "Starting vet search at location: ${location.latitude}, ${location.longitude}")
            Log.d(TAG, "Search radius: ${currentSearchRadius}m")
            
            // Show loading indicator
            progressBar.visibility = View.VISIBLE
            tvVetCount.text = "Searching..."
            llNoResults.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
            
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    Log.d(TAG, "Calling VetService.findNearbyVets...")
                    val nearbyVets = VetService.findNearbyVets(
                        location,
                        this@VetFinderActivity,
                        currentSearchRadius,
                        filterOpenNow,
                        filterMinRating,
                        filterKeyword,
                        filterWithPhotos
                    )
                    
                    Log.d(TAG, "Found ${nearbyVets.size} veterinarians")
                    
                    withContext(Dispatchers.Main) {
                        veterinarians.clear()
                        veterinarians.addAll(nearbyVets)
                        vetAdapter.notifyDataSetChanged()
                        addMarkersToMap()
                        
                        // Fetch phone numbers for each vet
                        fetchPhoneNumbersForVets()
                        
                        // Update vet count
                        tvVetCount.text = "${nearbyVets.size} found"
                        
                        // Hide loading indicator
                        progressBar.visibility = View.GONE
                        
                        if (nearbyVets.isEmpty()) {
                            llNoResults.visibility = View.VISIBLE
                            recyclerView.visibility = View.GONE
                            Toast.makeText(this@VetFinderActivity, "No veterinarians found within ${currentSearchRadius/1000}km. Try increasing the search radius.", Toast.LENGTH_LONG).show()
                        } else {
                            llNoResults.visibility = View.GONE
                            recyclerView.visibility = View.VISIBLE
                            Toast.makeText(this@VetFinderActivity, "Found ${nearbyVets.size} veterinarians within ${currentSearchRadius/1000}km", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error finding nearby vets", e)
                    withContext(Dispatchers.Main) {
                        // Hide loading indicator
                        progressBar.visibility = View.GONE
                        tvVetCount.text = "0 found"
                        llNoResults.visibility = View.VISIBLE
                        recyclerView.visibility = View.GONE
                        
                        val errorMessage = when {
                            e.message?.contains("network", ignoreCase = true) == true -> 
                                "Network error. Please check your internet connection."
                            e.message?.contains("api", ignoreCase = true) == true -> 
                                "API error. Please try again later."
                            else -> "Error finding veterinarians: ${e.localizedMessage}"
                        }
                        Toast.makeText(this@VetFinderActivity, errorMessage, Toast.LENGTH_LONG).show()
                    }
                }
            }
        } ?: run {
            Log.e(TAG, "Current location is null")
            Toast.makeText(this, "Location not available. Please enable location services.", Toast.LENGTH_LONG).show()
        }
    }

    private fun fetchPhoneNumbersForVets() {
        val context = this@VetFinderActivity
        veterinarians.forEachIndexed { index, vet ->
            if (vet.phone.isBlank() && vet.id.isNotBlank()) {
                CoroutineScope(Dispatchers.IO).launch {
                    val phone = VetService.fetchPhoneNumber(context, vet.id)
                    if (!phone.isNullOrBlank()) {
                        val updatedVet = vet.copy(phone = phone)
                        withContext(Dispatchers.Main) {
                            veterinarians[index] = updatedVet
                            vetAdapter.notifyItemChanged(index)
                        }
                    }
                }
            }
        }
    }
    
    private fun addMarkersToMap() {
        try {
            mMap.clear()
            markerMap.clear()
            veterinarians.forEach { vet ->
                val marker = mMap.addMarker(
                    MarkerOptions()
                        .position(vet.location)
                        .title(vet.name)
                        .snippet("${vet.address}\n${"%.2f".format(vet.distance)} km away")
                )
                marker?.tag = vet
                if (marker != null) {
                    markerMap[vet.id] = marker
                }
            }
            // Highlight selected vet if any
            selectedVetId?.let { id ->
                veterinarians.find { it.id == id }?.let { highlightVetOnMap(it) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error adding markers to map", e)
            // Continue with list view only
        }
    }
    
    private fun highlightVetOnMap(vet: Veterinarian) {
        val marker = markerMap[vet.id]
        marker?.showInfoWindow()
        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(vet.location, 15f))
    }
    
    private fun showVetDetailsDialog(vet: Veterinarian) {
        val dialog = android.app.AlertDialog.Builder(this)
        val dialogView = layoutInflater.inflate(R.layout.vet_details_dialog, null)
        dialog.setView(dialogView)
        
        val alertDialog = dialog.create()
        
        // Set vet information
        val imgVetPhoto = dialogView.findViewById<ImageView>(R.id.imgVetPhoto)
        val tvVetName = dialogView.findViewById<TextView>(R.id.tvVetName)
        val tvVetAddress = dialogView.findViewById<TextView>(R.id.tvVetAddress)
        val tvVetDistance = dialogView.findViewById<TextView>(R.id.tvVetDistance)
        val tvVetRating = dialogView.findViewById<TextView>(R.id.tvVetRating)
        val tvVetStatus = dialogView.findViewById<TextView>(R.id.tvVetStatus)
        val tvVetSpecialties = dialogView.findViewById<TextView>(R.id.tvVetSpecialties)
        val tvVetPhone = dialogView.findViewById<TextView>(R.id.tvVetPhone)
        val llPhoneContainer = dialogView.findViewById<LinearLayout>(R.id.llPhoneContainer)
        val ratingBarVet = dialogView.findViewById<RatingBar>(R.id.ratingBarVet)
        val btnCallVet = dialogView.findViewById<Button>(R.id.btnCallVet)
        val btnBookAppointment = dialogView.findViewById<Button>(R.id.btnBookAppointment)
        val btnClose = dialogView.findViewById<Button>(R.id.btnClose)
        
        // Set basic information
        tvVetName.text = vet.name
        tvVetAddress.text = vet.address
        tvVetDistance.text = "${String.format("%.1f", vet.distance)} km away"
        tvVetRating.text = "${vet.rating}/5"
        tvVetSpecialties.text = vet.specialties.joinToString(", ")
        ratingBarVet.rating = vet.rating
        
        // Set status
        if (vet.isOpen) {
            tvVetStatus.text = "Open"
            tvVetStatus.setTextColor(getColor(android.R.color.holo_green_dark))
        } else {
            tvVetStatus.text = "Closed"
            tvVetStatus.setTextColor(getColor(android.R.color.holo_red_dark))
        }
        
        // Load vet photo
        if (!vet.photoUrl.isNullOrBlank()) {
            Log.d(TAG, "Loading vet photo in dialog: ${vet.photoUrl}")
            Glide.with(this)
                .load(vet.photoUrl)
                .placeholder(R.drawable.ic_vet_placeholder)
                .error(R.drawable.ic_vet_placeholder)
                .centerCrop()
                .into(imgVetPhoto)
        } else {
            Log.d(TAG, "No photo URL for vet in dialog, showing placeholder")
            imgVetPhoto.setImageResource(R.drawable.ic_vet_placeholder)
        }
        
        // Handle phone number
        if (!vet.phone.isNullOrBlank()) {
            tvVetPhone.text = vet.phone
            llPhoneContainer.visibility = View.VISIBLE
            btnCallVet.visibility = View.VISIBLE
            
            btnCallVet.setOnClickListener {
                val intent = Intent(Intent.ACTION_DIAL)
                intent.data = android.net.Uri.parse("tel:${vet.phone}")
                startActivity(intent)
            }
        } else {
            llPhoneContainer.visibility = View.GONE
            btnCallVet.visibility = View.GONE
        }
        
        // Book appointment button
        btnBookAppointment.setOnClickListener {
            alertDialog.dismiss()
            openAppointmentBooking(vet)
        }
        
        // Close button
        btnClose.setOnClickListener {
            alertDialog.dismiss()
        }
        
        alertDialog.show()
    }
    
    private fun openAppointmentBooking(vet: Veterinarian) {
        val intent = Intent(this, AppointmentBookingActivity::class.java)
        intent.putExtra("vet_id", vet.id)
        intent.putExtra("vet_name", vet.name)
        intent.putExtra("vet_address", vet.address)
        intent.putExtra("vet_phone", vet.phone)
        startActivity(intent)
    }
    
    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        
        try {
            // Set default location (can be any city)
            val defaultLocation = LatLng(37.7749, -122.4194) // San Francisco
            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(defaultLocation, 10f))
            
            // Enable location button if permission granted
            if (ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                mMap.isMyLocationEnabled = true
            }
            
            // Handle marker clicks
            mMap.setOnMarkerClickListener { marker ->
                val vet = marker.tag as? Veterinarian
                vet?.let { 
                    selectedVetId = it.id
                    showVetDetailsDialog(it)
                }
                true
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing map", e)
            Toast.makeText(this, "Map initialization failed. Using list view only.", Toast.LENGTH_LONG).show()
        }
    }
    
    private fun showMockDataForTesting() {
        Log.d(TAG, "Showing mock data for testing")
        currentLocation?.let { location ->
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val mockVets = VetService.generateMockVets(location)
                    withContext(Dispatchers.Main) {
                        veterinarians.clear()
                        veterinarians.addAll(mockVets)
                        vetAdapter.notifyDataSetChanged()
                        addMarkersToMap()
                        tvVetCount.text = "${mockVets.size} found (Mock Data)"
                        progressBar.visibility = View.GONE
                        llNoResults.visibility = View.GONE
                        recyclerView.visibility = View.VISIBLE
                        Toast.makeText(this@VetFinderActivity, "Showing mock data for testing", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error showing mock data", e)
                }
            }
        } ?: run {
            Toast.makeText(this, "Location not available for mock data", Toast.LENGTH_SHORT).show()
        }
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                getCurrentLocation()
            } else {
                Toast.makeText(this, "Location permission required to find nearby veterinarians", Toast.LENGTH_LONG).show()
            }
        }
    }
} 