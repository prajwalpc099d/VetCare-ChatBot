package com.prajwalkulkarni.vetcarechatbot

import com.google.android.gms.maps.model.LatLng

data class Veterinarian(
    val id: String,
    val name: String,
    val address: String,
    val phone: String,
    val email: String,
    val rating: Float,
    val distance: Double,
    val location: LatLng,
    val specialties: List<String>,
    val isOpen: Boolean,
    val openingHours: String,
    val website: String? = null,
    val photoUrl: String? = null
) 