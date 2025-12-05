package com.example.gproject.data

data class RecipeScore(
    val recipe: Recipe,
    val score: Int,
    val hookMessage: String,
    val hookType: HookType
)

enum class HookType {
    OK,         // 요리 가능
    WARN,       // n개 부족
    SUBSTITUTE  // 대체 가능
}