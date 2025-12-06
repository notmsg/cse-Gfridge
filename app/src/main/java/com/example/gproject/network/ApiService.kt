package com.example.gproject.network

import com.example.gproject.data.IngredientResult
import okhttp3.MultipartBody
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface ApiService {
    @GET("health")
    suspend fun health(): Map<String, String>

    @Multipart
    @POST("parse-ingredient-image")
    suspend fun parseIngredientImage(
        @Part image: MultipartBody.Part,
        @Header("X-API-Key") apiKey: String?
    ): IngredientResult

}
