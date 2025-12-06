package com.example.gproject.ui.ingredient

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.gproject.data.Ingredient
import com.google.firebase.Firebase
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import java.util.Date
import java.util.Locale

object IngredientInventory {
    private val _ingredients = MutableLiveData<List<Ingredient>>()
    val ingredients: LiveData<List<Ingredient>> get() = _ingredients

    private val db = Firebase.firestore
    private const val TAG = "IngredientInventory"
    private const val FRIDGE_ID = "fridge_id" // TODO: 로그인 후 실제 사용자별로 바꾸기

    init {
        loadIngredientsFromFirestore()
    }

    private fun loadIngredientsFromFirestore() {
        db.collection("fridges").document(FRIDGE_ID).collection("ingredients")
            .orderBy("expiration_date", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.w(TAG, "Listen failed.", e); return@addSnapshotListener
                }
                if (snapshot != null && !snapshot.isEmpty) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(Ingredient::class.java)?.apply { ingredient_id = doc.id }
                    }
                    _ingredients.value = list
                } else {
                    Log.d(TAG, "Current data: null or empty")
                    _ingredients.value = emptyList()
                }
            }
    }

    /** name+category -> 고정 문서 ID 생성(소문자/공백정리) */
    private fun keyFor(name: String, category: String): String {
        fun norm(s: String) = s.trim().lowercase(Locale.KOREA).replace("\\s+".toRegex(), "_")
        return "${norm(name)}__${norm(category)}"
    }

    /** 유통기한 정책: 더 이른 날짜(보수적)를 채택. 필요하면 max로 바꿔도 됨 */
    private fun minDate(a: Date?, b: Date?): Date? = when {
        a == null -> b
        b == null -> a
        else -> if (a.before(b)) a else b
    }

    /** ✅ 업서트: 같은 name+category면 수량/유통기한 병합, 없으면 새로 생성 */
    fun upsertIngredient(item: Ingredient) {
        val col = db.collection("fridges").document(FRIDGE_ID).collection("ingredients")
        val docId = keyFor(item.name, item.category)
        val docRef = col.document(docId)

        db.runTransaction { tr ->
            val snap = tr.get(docRef)
            if (snap.exists()) {
                val old = snap.toObject(Ingredient::class.java)
                val newQty = (old?.quantity ?: 0) + (item.quantity)
                val newExp = minDate(old?.expiration_date, item.expiration_date)

                tr.update(docRef, mapOf(
                    "name" to item.name,                 // 이름/카테고리도 최신값 유지
                    "category" to item.category,
                    "quantity" to newQty,
                    "expiration_date" to newExp
                ))
            } else {
                // 새 문서 생성
                tr.set(docRef, item)
            }
        }.addOnSuccessListener { Log.d(TAG, "업서트 성공: ${item.name}/${item.category}") }
            .addOnFailureListener { e -> Log.w(TAG, "업서트 실패", e) }
    }

    /** 기존 add/remove/edit 필요시 그대로 유지 */
    fun addIngredient(newIngredient: Ingredient) {
        // add가 업서트를 쓰도록 위임해도 되고, 별개로 둘 수도 있음
        upsertIngredient(newIngredient)
    }

    fun removeIngredient(ingredientToRemove: Ingredient) {
        if (ingredientToRemove.ingredient_id.isBlank()) {
            Log.w(TAG, "삭제할 재료의 ID가 없습니다."); return
        }
        db.collection("fridges").document(FRIDGE_ID).collection("ingredients")
            .document(ingredientToRemove.ingredient_id)
            .delete()
            .addOnSuccessListener { Log.d(TAG, "재료 삭제 성공!") }
            .addOnFailureListener { e -> Log.w(TAG, "재료 삭제 실패", e) }
    }

    fun editIngredient(ingredientToEdit: Ingredient) {
        if (ingredientToEdit.ingredient_id.isBlank()) {
            Log.w(TAG, "수정할 재료의 ID가 없습니다."); return
        }
        db.collection("fridges").document(FRIDGE_ID).collection("ingredients")
            .document(ingredientToEdit.ingredient_id)
            .set(ingredientToEdit)
            .addOnSuccessListener { Log.d(TAG, "재료 수정 성공!") }
            .addOnFailureListener { e -> Log.w(TAG, "재료 수정 실패", e) }
    }
}
