package com.example.proyectofinalgrado.data.remote

import com.example.proyectofinalgrado.data.remote.dto.RespuestaVideojuegoIgdbDto
import com.example.proyectofinalgrado.data.remote.dto.TaxonomiaIgdbDto
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST

/**
 * Servicio Retrofit que concentra las consultas de catalogo contra IGDB.
 *
 * La app utiliza estos endpoints para buscar juegos y resolver taxonomias
 * auxiliares como generos o temas.
 */
interface ApiVideojuegosService {

    @Headers("Accept: application/json")
    @POST("games")
    suspend fun consultarJuegos(
        @Header("Client-ID") clientId: String,
        @Header("Authorization") authorization: String,
        @Body consulta: RequestBody
    ): List<RespuestaVideojuegoIgdbDto>

    @Headers("Accept: application/json")
    @POST("genres")
    suspend fun consultarGeneros(
        @Header("Client-ID") clientId: String,
        @Header("Authorization") authorization: String,
        @Body consulta: RequestBody
    ): List<TaxonomiaIgdbDto>

    @Headers("Accept: application/json")
    @POST("themes")
    suspend fun consultarTemas(
        @Header("Client-ID") clientId: String,
        @Header("Authorization") authorization: String,
        @Body consulta: RequestBody
    ): List<TaxonomiaIgdbDto>
}
