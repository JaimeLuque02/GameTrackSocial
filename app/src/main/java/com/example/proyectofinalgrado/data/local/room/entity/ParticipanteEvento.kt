package com.example.proyectofinalgrado.data.local.room.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Tabla intermedia que relaciona usuarios y eventos para saber quien participa
 * en cada quedada publicada.
 */
@Entity(
    tableName = "event_participants",
    primaryKeys = ["eventId", "userId"],
    foreignKeys = [
        ForeignKey(
            entity = EntidadEvento::class,
            parentColumns = ["eventId"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = EntidadUsuario::class,
            parentColumns = ["userId"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["eventId"]),
        Index(value = ["userId"])
    ]
)
data class ParticipanteEvento(
    val eventId: String = "",
    val userId: String = "",
    val role: String = "guest",
    val joinedAt: Long = 0L
)
