package com.example.a212014_muhammadarif_drnazatul_project2.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

data class TranslationResponse(
    val responseData: TranslationData
)

data class TranslationData(
    val translatedText: String
)

interface LanguageApiService {
    @GET("https://api.mymemory.translated.net/get")
    suspend fun translate(
        @Query("q") text: String,
        @Query("langpair") langPair: String = "en|ms"
    ): TranslationResponse

    companion object {
        private const val BASE_URL = "https://api.mymemory.translated.net/"

        fun create(): LanguageApiService {
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(LanguageApiService::class.java)
        }
    }
}
