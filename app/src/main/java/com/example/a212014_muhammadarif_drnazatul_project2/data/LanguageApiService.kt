package com.example.a212014_muhammadarif_drnazatul_project2.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

data class LanguageFact(val fact: String)

interface LanguageApiService {
    @GET("fact")
    suspend fun getFact(): LanguageFact

    companion object {
        private const val BASE_URL = "https://catfact.ninja/"

        fun create(): LanguageApiService {
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(LanguageApiService::class.java)
        }
    }
}
