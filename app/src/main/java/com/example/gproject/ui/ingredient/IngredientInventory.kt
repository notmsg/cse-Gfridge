package com.example.gproject.ui.ingredient

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.gproject.data.Ingredient
import com.google.firebase.Firebase
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore


object IngredientInventory {
    private val _ingredients = MutableLiveData<List<Ingredient>>()
    val ingredients: LiveData<List<Ingredient>> get() = _ingredients

    // Firestore 데이터베이스 인스턴스
    private val db = Firebase.firestore

    private const val TAG = "IngredientInventory"

    // 로그인 구현 후 실제 사용자의 냉장고 ID로 교체
    private const val FRIDGE_ID = "fridge_id"

    init {
        loadIngredientsFromFirestore()
    }

    private fun loadIngredientsFromFirestore() {
        // 1. 데이터 경로 설정 및 유통기한(expiration) 순으로 정렬
        db.collection("fridges").document(FRIDGE_ID).collection("ingredients")
            .orderBy("expiration_date", Query.Direction.ASCENDING) // 오름차순 정렬
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.w(TAG, "Listen failed.", e)
                    return@addSnapshotListener
                }

                if (snapshot != null && !snapshot.isEmpty) {
                    val ingredientList = mutableListOf<Ingredient>()
                    for (document in snapshot.documents) {
                        // Firestore 문서를 Ingredient 객체로 변환
                        val ingredient = document.toObject(Ingredient::class.java)
                        if (ingredient != null) {
                            // 객체의 id 필드에 문서의 고유 ID를 덮어쓰기
                            ingredient.ingredient_id = document.id
                            ingredientList.add(ingredient)
                        }
                    }
                    // LiveData에 최종 리스트 할당해서 UI 자동 업데이트
                    _ingredients.value = ingredientList
                } else {
                    // 데이터 없는 경우 초기화
                    Log.d(TAG, "Current data: null or empty")
                    _ingredients.value = emptyList()
                }
            }
    }

    fun addIngredient(newIngredient: Ingredient) {
        db.collection("fridges").document(FRIDGE_ID).collection("ingredients")
            .add(newIngredient)
            .addOnSuccessListener { Log.d(TAG, "재료 추가 성공!") }
            .addOnFailureListener { e -> Log.w(TAG, "재료 추가 실패", e) }
    }

    fun removeIngredient(ingredientToRemove: Ingredient) {
        if (ingredientToRemove.ingredient_id.isBlank()) {
            Log.w(TAG, "삭제할 재료의 ID가 없습니다.")
            return
        }
        db.collection("fridges").document(FRIDGE_ID).collection("ingredients")
            .document(ingredientToRemove.ingredient_id)
            .delete()
            .addOnSuccessListener { Log.d(TAG, "재료 삭제 성공!") }
            .addOnFailureListener { e -> Log.w(TAG, "재료 삭제 실패", e) }
    }

    fun editIngredient(ingredientToEdit: Ingredient) {
        if (ingredientToEdit.ingredient_id.isBlank()) {
            Log.w(TAG, "수정할 재료의 ID가 없습니다.")
            return
        }
        db.collection("fridges").document(FRIDGE_ID).collection("ingredients")
            .document(ingredientToEdit.ingredient_id)
            .set(ingredientToEdit) // set은 문서를 통째로 덮어씁니다.
            .addOnSuccessListener { Log.d(TAG, "재료 수정 성공!") }
            .addOnFailureListener { e -> Log.w(TAG, "재료 수정 실패", e) }
    }
}