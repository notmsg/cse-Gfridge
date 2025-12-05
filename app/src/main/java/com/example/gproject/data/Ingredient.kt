package com.example.gproject.data

import com.google.firebase.firestore.Exclude
import java.util.Date

data class Ingredient(
    @get:Exclude var ingredient_id: String = "",

    var name: String = "",
    var category: String = "",
    var quantity: Int = 0,
    var expiration_date: Date? = null
)