package com.example.gproject.data

import java.text.SimpleDateFormat
import java.util.*

private val df = SimpleDateFormat("yyyy-MM-dd", Locale.KOREA).apply {
    timeZone = TimeZone.getTimeZone("Asia/Seoul")
}

private fun parseDateOrNull(s: String?): Date? =
    try { if (s.isNullOrBlank()) null else df.parse(s) } catch (_: Exception) { null }

/** 서버 응답(IngredientResult) → 앱 재고(Ingredient) */
fun IngredientResult.toIngredient(): Ingredient =
    Ingredient(
        name = name.ifBlank { "우유" },          // 서버 기본값 방어
        category = category.ifBlank { "유제품" },
        quantity = if (quantity > 0) quantity else 1,
        expiration_date = parseDateOrNull(expiry_date)
    )
