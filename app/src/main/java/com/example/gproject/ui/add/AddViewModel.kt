package com.example.gproject.ui.add

import androidx.lifecycle.ViewModel
import com.example.gproject.data.Ingredient
import com.example.gproject.ui.ingredient.IngredientInventory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AddViewModel : ViewModel() {

    fun addIngredient(name: String, category: String, quantity: Int, expirationDate: Date?) {

        val newIngredient = Ingredient(
            // id 필드는 Firestore 자동 생성
            name = name,
            category = category,
            quantity = quantity,
            expiration_date = expirationDate
        )

        // IngredientInventory로 전달
        IngredientInventory.addIngredient(newIngredient)
    }
}