package com.prajwalkulkarni.vetcarechatbot

import java.util.*

data class HealthRecord(
    val id: String = UUID.randomUUID().toString(),
    val petId: String = "",
    val type: String = "", // "vaccination", "medication", "appointment", "checkup"
    val title: String = "",
    val description: String = "",
    val date: String = "",
    val nextDue: String? = null,
    val vetName: String? = null
) {
    // No-argument constructor for Firestore
    constructor() : this(
        id = UUID.randomUUID().toString(),
        petId = "",
        type = "",
        title = "",
        description = "",
        date = "",
        nextDue = null,
        vetName = null
    )
} 