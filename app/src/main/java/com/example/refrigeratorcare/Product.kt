package com.example.refrigeratorcare

import java.io.Serializable

data class Product(
    val id: Int = 0,
    val dDay: Int,
    val name: String,
    val expiryDate: String,
    val quantity: Int
) : Serializable
