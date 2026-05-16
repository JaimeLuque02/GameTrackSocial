package com.example.proyectofinalgrado.data.local.room.relation

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation
import com.example.proyectofinalgrado.data.local.room.entity.EntidadAmistad
import com.example.proyectofinalgrado.data.local.room.entity.EntidadEvento
import com.example.proyectofinalgrado.data.local.room.entity.EntidadUsuario
import com.example.proyectofinalgrado.data.local.room.entity.ParticipanteEvento

/**
 * Relacion Room que agrupa un usuario con los eventos que organiza.
 */
data class UsuarioConEventosOrganizados(
    @Embedded val usuario: EntidadUsuario,
    @Relation(
        parentColumn = "userId",
        entityColumn = "hostUserId"
    )
    val eventosOrganizados: List<EntidadEvento>
)

/**
 * Relacion Room que combina el usuario base con sus registros de amistad y la
 * lista de amigos resuelta para la interfaz.
 */
data class UsuarioConAmigos(
    @Embedded val usuario: EntidadUsuario,
    @Relation(
        parentColumn = "userId",
        entityColumn = "userId"
    )
    val amistades: List<EntidadAmistad>,
    @Relation(
        parentColumn = "userId",
        entityColumn = "userId",
        associateBy = Junction(
            value = EntidadAmistad::class,
            parentColumn = "userId",
            entityColumn = "friendUserId"
        )
    )
    val amigos: List<EntidadUsuario>
)

/**
 * Relacion Room utilizada para recuperar un evento junto a todos sus
 * participantes asociados.
 */
data class EventoConParticipantes(
    @Embedded val evento: EntidadEvento,
    @Relation(
        parentColumn = "eventId",
        entityColumn = "eventId",
        associateBy = Junction(
            value = ParticipanteEvento::class,
            parentColumn = "eventId",
            entityColumn = "userId"
        )
    )
    val participantes: List<EntidadUsuario>
)
