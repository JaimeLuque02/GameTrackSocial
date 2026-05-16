package com.example.proyectofinalgrado.data.local.room.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Entidad local que representa una relacion social entre dos usuarios.
 *
 * Se reutiliza para guardar tanto solicitudes pendientes como amistades ya
 * aceptadas dentro de Room.
 */
@Entity(
    tableName = "friendships",
    primaryKeys = ["userId", "friendUserId"],
    foreignKeys = [
        ForeignKey(
            entity = EntidadUsuario::class,
            parentColumns = ["userId"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = EntidadUsuario::class,
            parentColumns = ["userId"],
            childColumns = ["friendUserId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["userId"]),
        Index(value = ["friendUserId"]),
        Index(value = ["status"])
    ]
)
data class EntidadAmistad(
    val userId: String = "",
    val friendUserId: String = "",
    val requestedByUserId: String = "",
    val status: String = "pending",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)
