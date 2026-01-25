package com.example.refrigeratorcare

import java.io.Serializable

data class Product(
    val dDay: Int,
    val name: String,
    val expiryDate: String,
    val quantity: Int
) : Serializable
