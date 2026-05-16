package com.example.proyectofinalgrado.data.repository.auth

import com.example.proyectofinalgrado.data.local.room.dao.UsuarioDao
import com.example.proyectofinalgrado.data.repository.social.DatosEdicionPerfil
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Gestiona el perfil social remoto del usuario en Firestore y mantiene una
 * copia basica en Room para acceso rapido desde la UI.
 */
class RepositorioPerfilFirebase(
    private val firestore: FirebaseFirestore,
    private val usuarioDao: UsuarioDao
) {
    private val usersCollection = firestore.collection("users")

    suspend fun existePerfil(uid: String): Boolean {
        return usersCollection.document(uid).get().await().exists()
    }

    suspend fun crearPerfilInicial(
        uid: String,
        email: String,
        photoUrl: String?,
        datos: DatosOnboardingPerfil
    ) {
        val now = System.currentTimeMillis()
        val friendCode = generarCodigoAmigoUnico()
        val perfil = PerfilRemotoFirebase(
            uid = uid,
            email = email,
            username = generarUsername(datos.displayName, email),
            friendCode = friendCode,
            displayName = datos.displayName.trim(),
            photoUrl = photoUrl,
            bio = datos.bio?.trim()?.takeIf { it.isNotBlank() },
            city = datos.city.trim(),
            country = datos.country.trim(),
            createdAt = now,
            updatedAt = now
        )
        usersCollection.document(uid).set(perfil).await()
        usuarioDao.guardarTodos(listOf(perfil.aEntidadUsuario()))
    }

    suspend fun crearPerfilAutomaticoSiNoExiste(
        uid: String,
        email: String?,
        displayName: String?,
        photoUrl: String?
    ): PerfilRemotoFirebase {
        // Este flujo cubre el alta "sin onboarding": si alguien entra con
        // Google o email por primera vez, se le crea un perfil minimo usable.
        val existente = usersCollection.document(uid).get().await()
        val perfilExistente = existente.toObject(PerfilRemotoFirebase::class.java)
        if (perfilExistente != null) {
            usuarioDao.guardarTodos(listOf(perfilExistente.aEntidadUsuario()))
            return perfilExistente
        }

        val emailSeguro = email.orEmpty()
        val nombreBase = displayName?.trim()?.takeIf { it.isNotBlank() }
            ?: emailSeguro.substringBefore("@")
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                .ifBlank { "Jugador" }
        val now = System.currentTimeMillis()
        val perfilNuevo = PerfilRemotoFirebase(
            uid = uid,
            email = emailSeguro,
            username = generarUsername(nombreBase, emailSeguro),
            friendCode = generarCodigoAmigoUnico(),
            displayName = nombreBase,
            photoUrl = photoUrl,
            bio = null,
            city = null,
            country = null,
            createdAt = now,
            updatedAt = now
        )
        usersCollection.document(uid).set(perfilNuevo).await()
        usuarioDao.guardarTodos(listOf(perfilNuevo.aEntidadUsuario()))
        return perfilNuevo
    }

    suspend fun sincronizarPerfilLocal(uid: String): PerfilRemotoFirebase? {
        val snapshot = usersCollection.document(uid).get().await()
        val perfil = snapshot.toObject(PerfilRemotoFirebase::class.java) ?: return null
        usuarioDao.guardarTodos(listOf(perfil.aEntidadUsuario()))
        return perfil
    }

    suspend fun actualizarPerfil(uid: String, datos: DatosEdicionPerfil) {
        require(datos.displayName.isNotBlank()) { "El nombre visible no puede estar vacio." }
        val now = System.currentTimeMillis()
        val displayName = datos.displayName.trim()
        val bio = datos.bio?.trim()?.takeIf { it.isNotBlank() }
        val city = datos.city?.trim()?.takeIf { it.isNotBlank() }
        val country = datos.country?.trim()?.takeIf { it.isNotBlank() }
        val updates = mapOf(
            "displayName" to displayName,
            "bio" to bio,
            "city" to city,
            "country" to country,
            "updatedAt" to now
        )
        usersCollection.document(uid).update(updates).await()
        usuarioDao.actualizarPerfil(
            userId = uid,
            displayName = displayName,
            bio = bio,
            city = city,
            country = country,
            updatedAt = now
        )
    }

    suspend fun regenerarCodigoAmigo(uid: String): String {
        val nuevoCodigo = generarCodigoAmigoUnico()
        val now = System.currentTimeMillis()
        usersCollection.document(uid).update(
            mapOf(
                "friendCode" to nuevoCodigo,
                "updatedAt" to now
            )
        ).await()
        usuarioDao.actualizarCodigoAmigo(
            userId = uid,
            friendCode = nuevoCodigo,
            updatedAt = now
        )
        return nuevoCodigo
    }

    suspend fun buscarUsuarioPorCodigo(codigo: String): PerfilRemotoFirebase? {
        val snapshot = usersCollection
            .whereEqualTo("friendCode", codigo.trim().uppercase())
            .limit(1)
            .get()
            .await()
        val perfil = snapshot.documents.firstOrNull()?.toObject(PerfilRemotoFirebase::class.java)
        if (perfil != null) {
            usuarioDao.guardarTodos(listOf(perfil.aEntidadUsuario()))
        }
        return perfil
    }

    /**
     * Reintenta varias veces porque el codigo de amigo debe ser unico en
     * Firestore antes de guardarlo en el perfil.
     */
    private suspend fun generarCodigoAmigoUnico(): String {
        repeat(10) {
            val candidate = "GT-${UUID.randomUUID().toString().take(8).uppercase()}"
            val existe = usersCollection
                .whereEqualTo("friendCode", candidate)
                .limit(1)
                .get()
                .await()
                .documents
                .isNotEmpty()
            if (!existe) return candidate
        }
        throw IllegalStateException("No se pudo generar un codigo de amigo unico.")
    }

    /** Genera un alias tecnico legible a partir del nombre visible o el email. */
    private fun generarUsername(displayName: String, email: String): String {
        val semilla = displayName.ifBlank { email.substringBefore("@") }
            .lowercase()
            .replace(Regex("[^a-z0-9]"), "")
            .take(18)
            .ifBlank { "player" }
        return "$semilla${(1000..9999).random()}"
    }
}
