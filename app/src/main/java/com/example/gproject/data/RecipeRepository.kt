package com.example.gproject.data

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.tasks.await

data class RecipeJsonModel(
    val title: String,
    val steps: String
)

object RecipeRepository {

    var cachedRecipes: List<Recipe> = emptyList()

    var cachedCategoryMap: Map<String, String> = emptyMap()

    private val db = Firebase.firestore
    var myIngredientNames: Set<String> = emptySet()
    suspend fun fetchInitialData(context: Context) {
        try {
            val stepsMapByTitle = loadStepsFromAssets(context)

            val categorySnapshot = db.collection("ingredients").get().await()

            // ingredients 카테고리 맵으로 변환
            cachedCategoryMap = categorySnapshot.documents.associate { doc ->
                val name = doc.getString("name") ?: doc.id
                val category = doc.getString("category") ?: "기타"
                name to category
            }
            Log.d("RecipeRepository", "Category Map Loaded: ${cachedCategoryMap.size} items")


            val recipeSnapshot = db.collection("recipes").get().await()

            // 레시피 정보 + 조리 순서
            cachedRecipes = recipeSnapshot.documents.mapNotNull { doc ->
                val firestoreRecipe = doc.toObject(Recipe::class.java)
                val recipeId = doc.id
                val title = firestoreRecipe?.title ?: ""

                val stepText = stepsMapByTitle[title] ?: "조리 순서 정보가 없습니다."

                firestoreRecipe?.copy(
                    id = recipeId,
                    steps = stepText
                )
            }
            Log.d("RecipeRepository", "Recipes Loaded: ${cachedRecipes.size} items")

        } catch (e: Exception) {
            e.printStackTrace()
            Log.e("RecipeRepository", "Failed to load initial data", e)
        }
    }

    private fun loadStepsFromAssets(context: Context): Map<String, String> {
        return try {
            val jsonString = context.assets.open("recipe_steps.json")
                .bufferedReader()
                .use { it.readText() }

            val type = object : TypeToken<List<RecipeJsonModel>>() {}.type
            val jsonList: List<RecipeJsonModel> = Gson().fromJson(jsonString, type)

            jsonList.associate { it.title to it.steps }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyMap()
        }
    }
}