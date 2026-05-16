package com.example.proyectofinalgrado.data.local.room.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entidad principal de usuario dentro de la base de datos local.
 *
 * Mantiene una copia del perfil social autenticado o de los perfiles de
 * amigos para que otras pantallas puedan reutilizar estos datos rapidamente.
 */
@Entity(
    tableName = "users",
    indices = [
        Index(value = ["email"], unique = true),
        Index(value = ["username"], unique = true),
        Index(value = ["friendCode"], unique = true)
    ]
)
data class EntidadUsuario(
    @PrimaryKey
    val userId: String = "",
    val username: String = "",
    val email: String = "",
    val friendCode: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val bio: String? = null,
    val city: String? = null,
    val country: String? = null,
    val isPrivate: Boolean = false,
    val friendCodeUpdatedAt: Long? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val lastActiveAt: Long? = null
)
