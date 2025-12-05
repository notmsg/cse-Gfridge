package com.example.gproject.ui.recipe

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gproject.data.HookType
import com.example.gproject.data.Ingredient
import com.example.gproject.data.Recipe
import com.example.gproject.data.RecipeRepository
import com.example.gproject.data.RecipeScore
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class RecipeViewModel : ViewModel() {

    private val _scoredRecipes = MutableLiveData<List<RecipeScore>>()
    val scoredRecipes: LiveData<List<RecipeScore>> = _scoredRecipes

    private val db = Firebase.firestore
    private val fridgeId = "fridge_id"
    fun loadAndScoreRecipes() {
        viewModelScope.launch {
            try {
                val ingredientSnapshot = db.collection("fridges").document(fridgeId)
                    .collection("ingredients").get().await()

                val myIngredientNames = ingredientSnapshot.toObjects(Ingredient::class.java)
                    .map { it.name }
                    .toSet()
                RecipeRepository.myIngredientNames = myIngredientNames

                val allRecipes = RecipeRepository.cachedRecipes
                val categoryMap = RecipeRepository.cachedCategoryMap

                val scoredList = allRecipes.map { recipe ->
                    calculateScore(recipe, myIngredientNames, categoryMap)
                }

                // 점수 낮은 순으로 정렬
                _scoredRecipes.value = scoredList.sortedBy { it.score }

            } catch (e: Exception) {
                Log.e("RecipeViewModel", "Error scoring recipes", e)
            }
        }
    }

    private fun calculateScore(
        recipe: Recipe,
        myIngredients: Set<String>,
        categoryMap: Map<String, String>
    ): RecipeScore {
        var score = 0
        var missingEssentialCount = 0
        var substituteMsg = ""

        recipe.ingredients_list.forEach { needed ->
            val hasIngredient = myIngredients.any {
                it.contains(needed.name, ignoreCase = true) || needed.name.contains(it, ignoreCase = true)
            }

            if (!hasIngredient) {
                if (needed.is_essential) {
                    //필수 재료 없음
                    score += 10
                    missingEssentialCount++
                } else {
                    // 부가 재료 없음
                    val neededCategory = categoryMap[needed.name]
                    val hasSubstitute = myIngredients.any { myItem ->
                        val myCategory = categoryMap[myItem]
                        myCategory != null && myCategory == neededCategory
                    }

                    if (hasSubstitute) {
                        score += 2 // 대체 가능
                        if (substituteMsg.isEmpty()) substituteMsg = "${needed.name} 대신 보유 재료 사용 가능"
                    } else {
                        score += 1 // 대체 불가
                    }
                }
            }
        }

        // Hook 메시지
        val (hookType, message) = when {
            score == 0 -> Pair(HookType.OK, "요리 가능")
            score < 10 && substituteMsg.isNotEmpty() -> Pair(HookType.SUBSTITUTE, substituteMsg)
            else -> Pair(HookType.WARN, "필수 재료 ${missingEssentialCount}개 부족")
        }

        return RecipeScore(recipe, score, message, hookType)
    }
}