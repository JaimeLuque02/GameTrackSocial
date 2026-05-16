package com.example.proyectofinalgrado.data.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ClienteRetrofitVideojuegos {

    private const val BASE_URL_IGDB = "https://api.igdb.com/v4/"
    private const val BASE_URL_TWITCH_AUTH = "https://id.twitch.tv/"

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .build()

    val apiVideojuegos: ApiVideojuegosService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_IGDB)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiVideojuegosService::class.java)
    }

    val apiTwitchAuth: ApiTwitchAuthService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_TWITCH_AUTH)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiTwitchAuthService::class.java)
    }
}
