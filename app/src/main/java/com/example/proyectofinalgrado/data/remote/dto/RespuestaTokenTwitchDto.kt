package com.example.proyectofinalgrado.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * DTO que representa la respuesta OAuth de Twitch al pedir un token de
 * cliente para poder consumir IGDB.
 */
data class RespuestaTokenTwitchDto(
    @SerializedName("access_token")
    val accessToken: String,
    @SerializedName("expires_in")
    val expiresIn: Long,
    @SerializedName("token_type")
    val tokenType: String
)
