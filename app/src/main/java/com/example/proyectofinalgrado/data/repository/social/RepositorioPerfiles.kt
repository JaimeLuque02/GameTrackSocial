package com.example.proyectofinalgrado.data.repository.social

import com.example.proyectofinalgrado.data.local.room.dao.AmistadDao
import com.example.proyectofinalgrado.data.local.room.dao.UsuarioDao
import com.example.proyectofinalgrado.data.local.room.dao.VideojuegoDao
import com.example.proyectofinalgrado.data.local.room.entity.EntidadUsuario
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await

/**
 * Repositorio social de perfiles y amistades.
 *
 * Combina Room para lectura fluida en pantalla con Firestore para perfiles
 * compartidos, busqueda por codigo y solicitudes de amistad.
 */
class RepositorioPerfiles(
    private val usuarioDao: UsuarioDao,
    private val videojuegoDao: VideojuegoDao,
    private val amistadDao: AmistadDao,
    private val firestore: FirebaseFirestore
) {
    private val usersCollection = firestore.collection("users")
    private val friendshipsCollection = firestore.collection("friendships")

    /** Une el perfil local y su biblioteca para que la UI observe un solo flujo. */
    fun observarPerfilConBiblioteca(userId: String): Flow<PerfilConBiblioteca?> {
        return combine(
            usuarioDao.observarPorId(userId),
            videojuegoDao.observarBibliotecaDeUsuario(userId)
        ) { usuario, videojuegos ->
            usuario?.let {
                PerfilConBiblioteca(
                    usuario = it,
                    videojuegos = videojuegos
                )
            }
        }
    }

    suspend fun obtenerMiPerfil(userId: String): PerfilConBiblioteca {
        val usuario = requireNotNull(usuarioDao.obtenerPorId(userId)) {
            "No se encontro el perfil del usuario actual."
        }
        val videojuegos = videojuegoDao.obtenerBibliotecaDeUsuario(userId)
        return PerfilConBiblioteca(usuario = usuario, videojuegos = videojuegos)
    }

    suspend fun obtenerPerfilUsuario(userId: String): PerfilConBiblioteca {
        val usuario = requireNotNull(obtenerUsuarioLocalORemoto(userId)) {
            "No se encontro el perfil solicitado."
        }
        val videojuegos = videojuegoDao.obtenerBibliotecaDeUsuario(userId)
        return PerfilConBiblioteca(usuario = usuario, videojuegos = videojuegos)
    }

    suspend fun actualizarPerfil(userId: String, datos: DatosEdicionPerfil) {
        require(datos.displayName.isNotBlank()) { "El nombre visible no puede estar vacio." }
        usuarioDao.actualizarPerfil(
            userId = userId,
            displayName = datos.displayName.trim(),
            bio = datos.bio?.trim()?.takeIf { it.isNotBlank() },
            city = datos.city?.trim()?.takeIf { it.isNotBlank() },
            country = datos.country?.trim()?.takeIf { it.isNotBlank() },
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun regenerarCodigoAmigo(userId: String): String {
        error("La regeneracion del codigo de amigo ya no esta disponible.")
    }

    suspend fun buscarUsuarioPorCodigo(codigo: String): EntidadUsuario? {
        usuarioDao.obtenerPorCodigoAmigo(codigo.trim().uppercase())?.let { return it }
        val snapshot = usersCollection
            .whereEqualTo("friendCode", codigo.trim().uppercase())
            .limit(1)
            .get()
            .await()
        val usuario = snapshot.documents.firstOrNull()?.toObject(EntidadUsuarioRemota::class.java)?.aEntidadUsuario()
        if (usuario != null) {
            usuarioDao.guardarTodos(listOf(usuario))
        }
        return usuario
    }

    suspend fun agregarAmigoPorCodigo(
        currentUserId: String,
        friendCode: String
    ): ResultadoAgregarAmigo {
        val usuarioActual = requireNotNull(obtenerUsuarioLocalORemoto(currentUserId)) {
            "No se encontro el usuario actual."
        }
        val usuarioDestino = buscarUsuarioPorCodigo(friendCode)
            ?: return ResultadoAgregarAmigo.Error("No existe ningun usuario con ese codigo de amigo.")

        if (usuarioActual.userId == usuarioDestino.userId) {
            return ResultadoAgregarAmigo.Error("No puedes agregarte a ti mismo.")
        }

        val relationId = buildRelationId(usuarioActual.userId, usuarioDestino.userId)
        val relationDoc = friendshipsCollection.document(relationId).get().await()
        val relacionExistente = relationDoc.toObject(RelacionAmistadRemota::class.java)

        if (relacionExistente != null) {
            val yaAceptada = relacionExistente.status == EstadoAmistad.ACEPTADA
            val pendienteRecibida = relacionExistente.status == EstadoAmistad.PENDIENTE &&
                relacionExistente.requestedByUserId == usuarioDestino.userId
            return when {
                yaAceptada -> ResultadoAgregarAmigo.Error("Ese usuario ya esta en tu red de amigos.")
                pendienteRecibida -> ResultadoAgregarAmigo.Error("Ya tienes una solicitud pendiente de ese usuario. Aceptala desde Social.")
                else -> ResultadoAgregarAmigo.Error("Ya existe una solicitud pendiente entre vosotros.")
            }
        }

        // La amistad se guarda con un id estable basado en ambos usuarios para
        // evitar duplicados aunque la peticion llegue desde lados distintos.
        val now = System.currentTimeMillis()
        val relacionNueva = RelacionAmistadRemota(
            id = relationId,
            userIds = listOf(usuarioActual.userId, usuarioDestino.userId).sorted(),
            requestedByUserId = usuarioActual.userId,
            status = EstadoAmistad.PENDIENTE,
            createdAt = now,
            updatedAt = now
        )
        friendshipsCollection.document(relationId).set(relacionNueva).await()

        return ResultadoAgregarAmigo.Exito(
            usuarioAgregado = usuarioDestino,
            solicitudCreada = true
        )
    }

    suspend fun obtenerAmigosDeUsuario(userId: String): List<EntidadUsuario> {
        return friendshipsCollection
            .whereArrayContains("userIds", userId)
            .get()
            .await()
            .documents
            .mapNotNull { it.toObject(RelacionAmistadRemota::class.java) }
            .filter { it.status == EstadoAmistad.ACEPTADA }
            .mapNotNull { relacion ->
                val amigoId = relacion.userIds.firstOrNull { it != userId } ?: return@mapNotNull null
                obtenerUsuarioLocalORemoto(amigoId)
            }
    }

    suspend fun obtenerSolicitudesPendientesRecibidas(userId: String): List<SolicitudAmistadPendiente> {
        return friendshipsCollection
            .whereArrayContains("userIds", userId)
            .get()
            .await()
            .documents
            .mapNotNull { it.toObject(RelacionAmistadRemota::class.java) }
            .filter {
                it.status == EstadoAmistad.PENDIENTE &&
                    it.requestedByUserId.isNotBlank() &&
                    it.requestedByUserId != userId
            }
            .mapNotNull { relacion ->
                val amigoId = relacion.userIds.firstOrNull { it != userId } ?: return@mapNotNull null
                obtenerUsuarioLocalORemoto(amigoId)?.let { usuario ->
                    SolicitudAmistadPendiente(
                        usuario = usuario,
                        requestedByUserId = relacion.requestedByUserId,
                        createdAt = relacion.createdAt
                    )
                }
            }
    }

    suspend fun aceptarSolicitudAmistad(currentUserId: String, friendUserId: String) {
        val relationId = buildRelationId(currentUserId, friendUserId)
        val relationRef = friendshipsCollection.document(relationId)
        val relation = relationRef.get().await().toObject(RelacionAmistadRemota::class.java)
        require(relation?.status == EstadoAmistad.PENDIENTE) {
            "No existe una solicitud pendiente para este usuario."
        }
        relationRef.update(
            mapOf(
                "status" to EstadoAmistad.ACEPTADA,
                "updatedAt" to System.currentTimeMillis()
            )
        ).await()
    }

    suspend fun rechazarSolicitudAmistad(currentUserId: String, friendUserId: String) {
        val relationId = buildRelationId(currentUserId, friendUserId)
        friendshipsCollection.document(relationId).delete().await()
    }

    /** Fuente de verdad prioritaria: Room si ya existe, Firestore como respaldo. */
    private suspend fun obtenerUsuarioLocalORemoto(userId: String): EntidadUsuario? {
        usuarioDao.obtenerPorId(userId)?.let { return it }
        val snapshot = usersCollection.document(userId).get().await()
        val usuario = snapshot.toObject(EntidadUsuarioRemota::class.java)?.aEntidadUsuario()
        if (usuario != null) {
            usuarioDao.guardarTodos(listOf(usuario))
        }
        return usuario
    }

    private fun buildRelationId(userA: String, userB: String): String {
        return listOf(userA, userB).sorted().joinToString("__")
    }
}

/** Estados remotos usados para diferenciar amistad aceptada o pendiente. */
object EstadoAmistad {
    const val ACEPTADA = "accepted"
    const val PENDIENTE = "pending"
}

/** Adaptador privado entre el documento remoto de Firestore y la entidad Room. */
private data class EntidadUsuarioRemota(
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
