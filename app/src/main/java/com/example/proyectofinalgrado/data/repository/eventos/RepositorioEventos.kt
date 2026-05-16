package com.example.proyectofinalgrado.data.repository.eventos

import com.example.proyectofinalgrado.data.local.room.dao.UsuarioDao
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

/** Evento listo para ser pintado por la interfaz. */
data class EventoUiModel(
    val eventId: String,
    val title: String,
    val description: String?,
    val locationName: String?,
    val scheduledAt: Long,
    val hostUserId: String,
    val hostDisplayName: String,
    val createdAt: Long
)

/** Datos minimos que aporta el usuario al crear un evento. */
data class DatosCreacionEvento(
    val title: String,
    val dateText: String,
    val locationName: String?,
    val description: String?
)

/**
 * Gestiona eventos sociales en Firestore.
 *
 * Su responsabilidad es validar la entrada, resolver el nombre visible del
 * anfitrion y traducir la fecha escrita por el usuario a un timestamp real.
 */
class RepositorioEventos(
    private val firestore: FirebaseFirestore,
    private val usuarioDao: UsuarioDao,
    private val firebaseAuth: FirebaseAuth
) {
    private val eventosCollection = firestore.collection("events")

    suspend fun listarEventos(): List<EventoUiModel> {
        return eventosCollection
            .orderBy("scheduledAt")
            .get()
            .await()
            .documents
            .mapNotNull { documento ->
                documento.toObject(EventoRemoto::class.java)
                    ?.copy(eventId = documento.id)
                    ?.aUiModel()
            }
    }

    suspend fun crearEvento(currentUserId: String, datos: DatosCreacionEvento): EventoUiModel {
        require(currentUserId.isNotBlank()) { "Necesitas iniciar sesion para crear eventos." }
        require(datos.title.isNotBlank()) { "El titulo del evento es obligatorio." }

        // Se intenta sacar el nombre del anfitrion primero de Room y, si aun no
        // esta sincronizado, se usa la sesion actual de Firebase como respaldo.
        val scheduledAt = parsearFecha(datos.dateText)
        val hostDisplayName = obtenerNombreVisibleHost(currentUserId)
        val now = System.currentTimeMillis()
        val eventId = UUID.randomUUID().toString()
        val eventoRemoto = EventoRemoto(
            eventId = eventId,
            hostUserId = currentUserId,
            hostDisplayName = hostDisplayName,
            title = datos.title.trim(),
            description = datos.description?.trim()?.takeIf { it.isNotBlank() },
            locationName = datos.locationName?.trim()?.takeIf { it.isNotBlank() },
            scheduledAt = scheduledAt,
            status = "planned",
            createdAt = now,
            updatedAt = now
        )

        eventosCollection.document(eventId).set(eventoRemoto).await()
        return eventoRemoto.aUiModel()
    }

    private suspend fun obtenerNombreVisibleHost(currentUserId: String): String {
        val usuarioLocal = usuarioDao.obtenerPorId(currentUserId)
        if (usuarioLocal != null) {
            return usuarioLocal.displayName.ifBlank { usuarioLocal.username.ifBlank { "Jugador" } }
        }

        val usuarioFirebase = firebaseAuth.currentUser
        return when {
            !usuarioFirebase?.displayName.isNullOrBlank() -> usuarioFirebase?.displayName.orEmpty()
            !usuarioFirebase?.email.isNullOrBlank() -> usuarioFirebase?.email.orEmpty().substringBefore("@")
            else -> "Jugador anfitrion"
        }
    }

    /** Acepta fecha completa o solo dia para hacer mas flexible el formulario. */
    private fun parsearFecha(dateText: String): Long {
        val formatoCompleto = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        formatoCompleto.isLenient = false
        val formatoSimple = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        formatoSimple.isLenient = false

        val fecha = runCatching { formatoCompleto.parse(dateText.trim()) }
            .getOrNull()
            ?: runCatching { formatoSimple.parse(dateText.trim()) }.getOrNull()

        requireNotNull(fecha) {
            "Introduce la fecha como dd/MM/yyyy o dd/MM/yyyy HH:mm."
        }
        return fecha.time
    }
}

/** Representacion tal como se guarda el evento en Firestore. */
private data class EventoRemoto(
    val eventId: String = "",
    val hostUserId: String = "",
    val hostDisplayName: String = "",
    val title: String = "",
    val description: String? = null,
    val locationName: String? = null,
    val scheduledAt: Long = 0L,
    val status: String = "planned",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    fun aUiModel(): EventoUiModel {
        return EventoUiModel(
            eventId = eventId,
            title = title,
            description = description,
            locationName = locationName,
            scheduledAt = scheduledAt,
            hostUserId = hostUserId,
            hostDisplayName = hostDisplayName,
            createdAt = createdAt
        )
    }
}
