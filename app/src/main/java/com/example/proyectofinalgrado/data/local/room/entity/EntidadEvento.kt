package com.example.proyectofinalgrado.data.local.room.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entidad local para persistir eventos sociales creados por los usuarios.
 *
 * Sirve como cache del modulo de eventos para que la interfaz pueda seguir
 * mostrando la agenda incluso despues de una sincronizacion previa.
 */
@Entity(
    tableName = "events",
    foreignKeys = [
        ForeignKey(
            entity = EntidadUsuario::class,
            parentColumns = ["userId"],
            childColumns = ["hostUserId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["hostUserId"]),
        Index(value = ["scheduledAt"])
    ]
)
data class EntidadEvento(
    @PrimaryKey
    val eventId: String = "",
    val hostUserId: String = "",
    val title: String = "",
    val description: String? = null,
    val gameId: String? = null,
    val locationName: String? = null,
    val address: String? = null,
    val city: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val scheduledAt: Long = 0L,
    val maxParticipants: Int? = null,
    val status: String = "planned",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)
