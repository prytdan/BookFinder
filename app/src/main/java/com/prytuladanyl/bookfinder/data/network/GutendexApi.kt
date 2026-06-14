package com.prytuladanyl.bookfinder.data.network

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface GutendexApi {
    @GET("books/")
    suspend fun searchBooks(
        @Query("search") query: String,
        @Query("languages") language: String? = null,
    ): GutendexResponseDto

    @GET("books/{id}")
    suspend fun getBook(@Path("id") id: Int): BookDto
}
