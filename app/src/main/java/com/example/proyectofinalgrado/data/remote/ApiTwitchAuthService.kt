package com.example.proyectofinalgrado.data.remote

import com.example.proyectofinalgrado.data.remote.dto.RespuestaTokenTwitchDto
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Servicio Retrofit minimo para solicitar el token de aplicacion necesario
 * antes de consultar el catalogo de IGDB.
 */
interface ApiTwitchAuthService {

    @POST("oauth2/token")
    suspend fun solicitarTokenCliente(
        @Query("client_id") clientId: String,
        @Query("client_secret") clientSecret: String,
        @Query("grant_type") grantType: String = "client_credentials"
    ): RespuestaTokenTwitchDto
}
