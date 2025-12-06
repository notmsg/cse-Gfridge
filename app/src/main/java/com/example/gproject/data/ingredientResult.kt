package com.example.gproject.data

data class IngredientResult(
    val name: String,
    val category: String,
    val quantity: Int,
    val unit: String,
    val expiry_date: String?,
    val raw_text: String?
)
