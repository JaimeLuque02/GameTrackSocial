package com.example.proyectofinalgrado.data.local.room.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entidad local que modela un videojuego guardado en la biblioteca de un
 * usuario.
 *
 * Aunque conserva algunos campos heredados del modulo de intercambio ya
 * retirado, su responsabilidad actual es servir como cache persistente de la
 * biblioteca personal y publica sincronizada.
 */
@Entity(
    tableName = "video_games",
    indices = [
        Index(value = ["externalGameId"]),
        Index(value = ["title"])
    ]
)
data class EntidadVideojuego(
    @PrimaryKey
    val gameId: String = "",
    val externalGameId: String = "",
    val externalSource: String = "",
    val ownerUserId: String = "",
    val title: String = "",
    val description: String? = null,
    val coverUrl: String? = null,
    val releaseDate: Long? = null,
    val genre: String? = null,
    val platform: String? = null,
    val developer: String? = null,
    val publisher: String? = null,
    val criticRating: Double? = null,
    val disponibleParaIntercambio: Boolean = false,
    val estadoIntercambio: String = EstadoIntercambioVideojuego.DISPONIBLE,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

/**
 * Estados historicos asociados a un videojuego dentro de la biblioteca.
 *
 * Se mantienen por compatibilidad con datos ya persistidos, aunque la app
 * actual ya no expone una mecanica activa de intercambio.
 */
object EstadoIntercambioVideojuego {
    const val DISPONIBLE = "disponible"
    const val EN_PROCESO = "en_proceso"
    const val INTERCAMBIADO = "intercambiado"
}
