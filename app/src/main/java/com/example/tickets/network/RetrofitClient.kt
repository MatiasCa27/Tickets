package com.example.tickets.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    private const val USUARIOS_BASE_URL: String = "https://api-mpaz.onrender.com/"
    private const val TICKETS_BASE_URL: String = "https://api-mpaz-1.onrender.com/"
    private const val IMGBB_BASE_URL: String = "https://api.imgbb.com/"

    private const val TIMEOUT_SECONDS: Long = 60L

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    private val usuariosService: UsuariosApiService by lazy {
        Retrofit.Builder()
            .baseUrl(USUARIOS_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(UsuariosApiService::class.java)
    }

    private val ticketsService: TicketsApiService by lazy {
        Retrofit.Builder()
            .baseUrl(TICKETS_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TicketsApiService::class.java)
    }

    private val imgBbService: ImgBbApiService by lazy {
        Retrofit.Builder()
            .baseUrl(IMGBB_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ImgBbApiService::class.java)
    }

    fun getUsuariosApiService(): UsuariosApiService = usuariosService

    fun getTicketsApiService(): TicketsApiService = ticketsService

    fun getImgBbApiService(): ImgBbApiService = imgBbService
}
