package com.example.proyectofinalgrado.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * DTO principal con el formato resumido que devuelve IGDB al consultar juegos.
 */
data class RespuestaVideojuegoIgdbDto(
    @SerializedName("id")
    val id: Long,
    @SerializedName("name")
    val titulo: String,
    @SerializedName("genres")
    val generos: List<GeneroIgdbDto>? = null,
    @SerializedName("cover")
    val portada: PortadaIgdbDto? = null,
    @SerializedName("platforms")
    val plataformas: List<PlataformaIgdbDto>? = null,
    @SerializedName("first_release_date")
    val fechaLanzamiento: Long? = null,
    @SerializedName("summary")
    val resumen: String? = null
)

/**
 * DTO para los generos asociados a un juego en IGDB.
 */
data class GeneroIgdbDto(
    @SerializedName("name")
    val nombre: String
)

/**
 * DTO de portada remota usada para construir la URL visual del catalogo.
 */
data class PortadaIgdbDto(
    @SerializedName("url")
    val url: String?
)

/**
 * DTO con el nombre legible de una plataforma soportada por un juego.
 */
data class PlataformaIgdbDto(
    @SerializedName("name")
    val nombre: String
)

/**
 * DTO generico para listas de taxonomias como generos o temas.
 */
data class TaxonomiaIgdbDto(
    @SerializedName("id")
    val id: Long,
    @SerializedName("name")
    val nombre: String,
    @SerializedName("slug")
    val slug: String
)
