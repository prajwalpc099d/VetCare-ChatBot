package com.prajwalkulkarni.vetcarechatbot

import java.util.*

data class Pet(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val species: String = "",
    val breed: String = "",
    val age: String = "",
    val weight: String = "",
    val ownerId: String = ""
) {
    // No-argument constructor for Firestore
    constructor() : this(
        id = UUID.randomUUID().toString(),
        name = "",
        species = "",
        breed = "",
        age = "",
        weight = "",
        ownerId = ""
    )
} 