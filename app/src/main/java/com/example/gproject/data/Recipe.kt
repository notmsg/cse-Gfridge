package com.example.gproject.data

data class Recipe(
    val id: String = "", 
    val title: String = "",
    val difficulty: String = "",
    val time: String = "",
    val imageUrl: String = "",
    val steps: String = "",
    val ingredients_list: List<RecipeIngredient> = emptyList()
)

data class RecipeIngredient(
    val id: String = "",
    val name: String = "",
    val amount: String = "",
    val is_essential: Boolean = true
)