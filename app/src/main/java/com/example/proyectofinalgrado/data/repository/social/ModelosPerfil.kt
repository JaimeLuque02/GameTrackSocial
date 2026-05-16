package com.example.proyectofinalgrado.data.repository.social

import com.example.proyectofinalgrado.data.local.room.entity.EntidadUsuario
import com.example.proyectofinalgrado.data.local.room.entity.EntidadVideojuego

/**
 * Estructura de dominio que combina un perfil social con su biblioteca
 * visible para la interfaz.
 */
data class PerfilConBiblioteca(
    val usuario: EntidadUsuario,
    val videojuegos: List<EntidadVideojuego>
)

/**
 * Modelo de una solicitud de amistad recibida pendiente de respuesta.
 */
data class SolicitudAmistadPendiente(
    val usuario: EntidadUsuario,
    val requestedByUserId: String,
    val createdAt: Long
)

/**
 * Representacion remota de una relacion social almacenada en Firestore.
 */
data class RelacionAmistadRemota(
    val id: String = "",
    val userIds: List<String> = emptyList(),
    val requestedByUserId: String = "",
    val status: String = EstadoAmistad.PENDIENTE,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

/**
 * Resultado de alto nivel al intentar agregar un amigo por codigo.
 */
sealed interface ResultadoAgregarAmigo {
    data class Exito(val usuarioAgregado: EntidadUsuario, val solicitudCreada: Boolean) : ResultadoAgregarAmigo
    data class Error(val mensaje: String) : ResultadoAgregarAmigo
}

/**
 * Campos editables del perfil propio dentro de la app.
 */
data class DatosEdicionPerfil(
    val displayName: String,
    val bio: String?,
    val city: String?,
    val country: String?
)
