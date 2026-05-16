package com.example.proyectofinalgrado.data.repository.auth

import com.example.proyectofinalgrado.data.local.room.entity.EntidadUsuario

/**
 * Estados de alto nivel del flujo de autenticacion y recuperacion de sesion.
 */
sealed interface EstadoSesion {
    data object Cargando : EstadoSesion
    data object NoAutenticado : EstadoSesion
    data class Autenticado(
        val uid: String,
        val email: String?,
        val displayName: String?,
        val photoUrl: String?
    ) : EstadoSesion
}

/**
 * Datos adicionales que se recogian en el onboarding de perfil.
 *
 * Aunque el flujo actual crea perfiles base automaticamente, el modelo se
 * conserva para operaciones de completado o migracion.
 */
data class DatosOnboardingPerfil(
    val displayName: String,
    val city: String,
    val country: String,
    val bio: String?
)

/**
 * Representacion del perfil tal y como se almacena en Firebase/Firestore.
 */
data class PerfilRemotoFirebase(
    val uid: String = "",
    val email: String = "",
    val username: String = "",
    val friendCode: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val bio: String? = null,
    val city: String? = null,
    val country: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    /**
     * Convierte el perfil remoto en la entidad local reutilizada por Room.
     */
    fun aEntidadUsuario() = EntidadUsuario(
        userId = uid,
        username = username,
        email = email,
        friendCode = friendCode,
        displayName = displayName,
        photoUrl = photoUrl,
        bio = bio,
        city = city,
        country = country,
        createdAt = createdAt,
        updatedAt = updatedAt,
        friendCodeUpdatedAt = updatedAt,
        lastActiveAt = updatedAt
    )
}
