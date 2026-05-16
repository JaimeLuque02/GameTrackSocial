package com.example.proyectofinalgrado.data.repository.social

import com.example.proyectofinalgrado.data.local.room.dao.AmistadDao
import com.example.proyectofinalgrado.data.local.room.dao.UsuarioDao
import com.example.proyectofinalgrado.data.local.room.dao.VideojuegoDao
import com.example.proyectofinalgrado.data.local.room.entity.EntidadAmistad
import com.example.proyectofinalgrado.data.local.room.entity.EntidadUsuario
import com.example.proyectofinalgrado.data.local.room.entity.EntidadVideojuego
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas unitarias del repositorio social.
 *
 * Usan DAOs falsos muy pequenos para centrarse en reglas de negocio basicas
 * como carga de perfil, busqueda por codigo y validaciones de amistad.
 */
class RepositorioPerfilesTest {

    @Test
    fun cargarPerfilYBibliotecaPropia_funcionaCorrectamente() = runBlocking {
        val repo = crearRepositorio()

        val perfil = repo.obtenerMiPerfil("usuarioA")

        assertEquals("usuarioA", perfil.usuario.userId)
        assertEquals(1, perfil.videojuegos.size)
        assertEquals("game-a-1", perfil.videojuegos.first().gameId)
    }

    @Test
    fun buscarUsuarioPorCodigo_validoDevuelveUsuario() = runBlocking {
        val repo = crearRepositorio()

        val usuario = repo.buscarUsuarioPorCodigo("GT-MARTA02")

        assertEquals("usuarioB", usuario?.userId)
    }

    @Test
    fun agregarAmigo_rechazaCodigoPropio() = runBlocking {
        val repo = crearRepositorio()

        val resultado = repo.agregarAmigoPorCodigo("usuarioA", "GT-JAIME01")

        assertTrue(resultado is ResultadoAgregarAmigo.Error)
    }

    @Test
    fun regenerarCodigoAmigo_cambiaYSeMantieneUnico() = runBlocking {
        val repo = crearRepositorio()

        val codigoAnterior = repo.obtenerMiPerfil("usuarioA").usuario.friendCode
        val nuevoCodigo = repo.regenerarCodigoAmigo("usuarioA")

        assertTrue(nuevoCodigo.startsWith("GT-"))
        assertTrue(nuevoCodigo != codigoAnterior)
        assertEquals(nuevoCodigo, repo.obtenerMiPerfil("usuarioA").usuario.friendCode)
    }

    private fun crearRepositorio(): RepositorioPerfiles {
        val usuarios = mutableMapOf(
            "usuarioA" to usuario("usuarioA", "GT-JAIME01"),
            "usuarioB" to usuario("usuarioB", "GT-MARTA02")
        )
        val videojuegos = listOf(
            juego("game-a-1", "usuarioA"),
            juego("game-b-1", "usuarioB")
        )
        val amistades = mutableListOf<EntidadAmistad>()

        return RepositorioPerfiles(
            usuarioDao = FakeUsuarioDao(usuarios),
            videojuegoDao = FakeVideojuegoDao(videojuegos),
            amistadDao = FakeAmistadDao(amistades)
        )
    }

    private fun usuario(userId: String, friendCode: String) = EntidadUsuario(
        userId = userId,
        username = userId,
        email = "$userId@example.com",
        friendCode = friendCode,
        displayName = userId
    )

    private fun juego(gameId: String, ownerUserId: String) = EntidadVideojuego(
        gameId = gameId,
        externalGameId = gameId,
        externalSource = "demo",
        ownerUserId = ownerUserId,
        title = gameId
    )
}

/** Doble de UsuarioDao con almacenamiento en memoria para pruebas. */
private class FakeUsuarioDao(
    private val usuarios: MutableMap<String, EntidadUsuario>
) : UsuarioDao {
    override suspend fun guardarTodos(usuarios: List<EntidadUsuario>) {
        usuarios.forEach { this.usuarios[it.userId] = it }
    }

    override suspend fun contarUsuarios(): Int = usuarios.size

    override suspend fun obtenerTodos(): List<EntidadUsuario> = usuarios.values.toList()

    override fun observarTodos(): Flow<List<EntidadUsuario>> = MutableStateFlow(usuarios.values.toList())

    override suspend fun obtenerPorId(userId: String): EntidadUsuario? = usuarios[userId]

    override fun observarPorId(userId: String): Flow<EntidadUsuario?> = MutableStateFlow(usuarios[userId])

    override suspend fun obtenerPorCodigoAmigo(friendCode: String): EntidadUsuario? {
        return usuarios.values.firstOrNull { it.friendCode == friendCode }
    }

    override suspend fun actualizarPerfil(
        userId: String,
        displayName: String,
        bio: String?,
        city: String?,
        country: String?,
        updatedAt: Long
    ) {
        usuarios[userId] = requireNotNull(usuarios[userId]).copy(
            displayName = displayName,
            bio = bio,
            city = city,
            country = country,
            updatedAt = updatedAt
        )
    }

    override suspend fun actualizarCodigoAmigo(userId: String, friendCode: String, updatedAt: Long) {
        usuarios[userId] = requireNotNull(usuarios[userId]).copy(
            friendCode = friendCode,
            friendCodeUpdatedAt = updatedAt,
            updatedAt = updatedAt
        )
    }
}

/** Doble de VideojuegoDao que solo cubre las operaciones usadas en los tests. */
private class FakeVideojuegoDao(
    private val videojuegos: List<EntidadVideojuego>
) : VideojuegoDao {
    override suspend fun obtenerPorId(gameId: String): EntidadVideojuego? = videojuegos.firstOrNull { it.gameId == gameId }

    override suspend fun obtenerPorIds(gameIds: List<String>): List<EntidadVideojuego> =
        videojuegos.filter { it.gameId in gameIds }

    override suspend fun contarVideojuegos(): Int = videojuegos.size

    override fun observarTodos(): Flow<List<EntidadVideojuego>> = MutableStateFlow(videojuegos)

    override fun observarBibliotecaDeUsuario(ownerUserId: String): Flow<List<EntidadVideojuego>> =
        MutableStateFlow(videojuegos.filter { it.ownerUserId == ownerUserId })

    override suspend fun obtenerBibliotecaDeUsuario(ownerUserId: String): List<EntidadVideojuego> =
        videojuegos.filter { it.ownerUserId == ownerUserId }

    override fun observarDisponiblesParaIntercambio(): Flow<List<EntidadVideojuego>> = MutableStateFlow(videojuegos)

    override suspend fun buscarPorNombre(nombre: String): List<EntidadVideojuego> = videojuegos

    override suspend fun guardarTodos(videojuegos: List<EntidadVideojuego>) = Unit

    override suspend fun actualizarEstadoIntercambio(
        gameIds: List<String>,
        estadoIntercambio: String,
        disponibleParaIntercambio: Boolean,
        updatedAt: Long
    ) = Unit
}

/** Doble minimo de amistades para aislar el comportamiento del repositorio. */
private class FakeAmistadDao(
    private val amistades: MutableList<EntidadAmistad>
) : AmistadDao {
    override suspend fun guardarTodas(amistades: List<EntidadAmistad>) {
        this.amistades += amistades
    }

    override suspend fun obtenerRelacionEntreUsuarios(userId: String, friendUserId: String): List<EntidadAmistad> {
        return amistades.filter {
            (it.userId == userId && it.friendUserId == friendUserId) ||
                (it.userId == friendUserId && it.friendUserId == userId)
        }
    }

    override suspend fun obtenerAmistadesDeUsuario(userId: String): List<EntidadAmistad> {
        return amistades.filter { it.userId == userId }
    }
}
