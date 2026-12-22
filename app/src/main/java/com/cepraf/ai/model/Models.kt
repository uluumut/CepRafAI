package com.cepraf.ai.model

import java.io.Serializable

data class UserProfile(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val role: String = "USER",
    val isActive: Boolean = true
) : Serializable

data class Book(
    var id: String = "",
    val title: String = "",
    val author: String = "",
    val description: String = "",
    val priceTry: Double = 0.0,
    val stock: Int = 0,
    val imageUrl: String = "",
    val isAvailable: Boolean = true
) : Serializable

data class CartItem(
    val book: Book = Book(),
    var quantity: Int = 1
) : Serializable

data class Order(
    var id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val itemsSummary: String = "",
    val totalTry: Double = 0.0,
    val status: String = "Beklemede",
    val timestamp: Long = System.currentTimeMillis()
) : Serializable