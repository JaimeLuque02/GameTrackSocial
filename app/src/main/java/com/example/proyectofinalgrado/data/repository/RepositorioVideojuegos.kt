package com.example.proyectofinalgrado.data.repository

import com.example.proyectofinalgrado.data.local.room.dao.VideojuegoDao
import com.example.proyectofinalgrado.data.local.room.entity.EntidadVideojuego
import com.example.proyectofinalgrado.data.local.room.entity.EstadoIntercambioVideojuego
import com.example.proyectofinalgrado.data.remote.ApiTwitchAuthService
import com.example.proyectofinalgrado.data.remote.ApiVideojuegosService
import com.example.proyectofinalgrado.data.remote.dto.RespuestaVideojuegoIgdbDto
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QueryDocumentSnapshot
import kotlinx.coroutines.tasks.await
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID

/** Resultado simple de una busqueda libre en IGDB. */
data class ResultadoBusquedaVideojuego(
    val externalGameId: String,
    val externalSource: String,
    val title: String,
    val coverUrl: String?,
    val releaseDate: Long?,
    val genre: String?,
    val platform: String?,
    val description: String? = null
)

/** Modelo que consume la UI para listar juegos del catalogo o su detalle. */
data class JuegoCatalogoUiModel(
    val externalGameId: String,
    val title: String,
    val coverUrl: String?,
    val releaseDate: Long?,
    val genre: String?,
    val platform: String?,
    val description: String? = null
)

/** Seccion del catalogo principal con un titulo y una lista corta de juegos. */
data class SeccionCatalogoUiModel(
    val sectionId: String,
    val title: String,
    val juegos: List<JuegoCatalogoUiModel>
)

/**
 * Repositorio que une tres mundos:
 * - Catalogo remoto de IGDB
 * - Biblioteca remota en Firestore
 * - Copia local en Room
 */
class RepositorioVideojuegos(
    private val apiVideojuegosService: ApiVideojuegosService,
    private val apiTwitchAuthService: ApiTwitchAuthService,
    private val videojuegoDao: VideojuegoDao,
    private val monitorConexion: MonitorConexion,
    private val firestore: FirebaseFirestore,
    private val clientId: String,
    private val clientSecret: String
) {
    private var accessTokenCache: String? = null
    private var accessTokenExpiresAtMillis: Long = 0L
    private val cacheGeneros = mutableMapOf<String, Long>()
    private val cacheTemas = mutableMapOf<String, Long>()

    /** Busca juegos en IGDB por texto libre. */
    suspend fun buscarEnIgdb(nombre: String): List<ResultadoBusquedaVideojuego> {
        validarAccesoIgdb()

        val consultaIgdb = construirConsultaIgdb(nombre)
        return apiVideojuegosService.consultarJuegos(
            clientId = clientId,
            authorization = "Bearer ${obtenerTokenAcceso()}",
            consulta = consultaIgdb
        ).map { it.aResultadoBusqueda() }
    }

    /** Construye las secciones principales que se muestran en inicio. */
    suspend fun obtenerSeccionesCatalogo(): List<SeccionCatalogoUiModel> {
        validarAccesoIgdb()
        return seccionesCatalogo.map { seccion ->
            SeccionCatalogoUiModel(
                sectionId = seccion.id,
                title = seccion.title,
                juegos = obtenerJuegosPorSeccion(seccion.id).take(10)
            )
        }
    }

    /** Resuelve una sola seccion del catalogo segun el filtro definido. */
    suspend fun obtenerJuegosPorSeccion(sectionId: String): List<JuegoCatalogoUiModel> {
        validarAccesoIgdb()
        val seccion = seccionesCatalogo.firstOrNull { it.id == sectionId }
            ?: throw IllegalArgumentException("Seccion no soportada: $sectionId")

        val consulta = when (seccion.filtro) {
            is FiltroCatalogo.Populares -> construirConsultaPopulares(seccion.limit)
            is FiltroCatalogo.Genero -> construirConsultaGenero(
                genreId = resolverGeneroId(seccion.filtro.slug),
                limit = seccion.limit
            )
            is FiltroCatalogo.Tema -> construirConsultaTema(
                themeId = resolverTemaId(seccion.filtro.slug),
                limit = seccion.limit
            )
        }

        return apiVideojuegosService.consultarJuegos(
            clientId = clientId,
            authorization = "Bearer ${obtenerTokenAcceso()}",
            consulta = consulta
        ).map { it.aJuegoCatalogo() }
    }

    /** Recupera el detalle completo de un juego concreto desde IGDB. */
    suspend fun obtenerDetalleJuego(externalGameId: String): JuegoCatalogoUiModel? {
        validarAccesoIgdb()
        val consulta = """
            fields name, genres.name, cover.url, first_release_date, platforms.name, summary;
            where id = $externalGameId;
            limit 1;
        """.trimIndent().toIgdbBody()

        return apiVideojuegosService.consultarJuegos(
            clientId = clientId,
            authorization = "Bearer ${obtenerTokenAcceso()}",
            consulta = consulta
        ).firstOrNull()?.aJuegoCatalogo()
    }

    /**
     * Inserta un juego en la biblioteca si aun no existe ni en local ni en
     * remoto para este usuario.
     */
    suspend fun anadirJuegoABiblioteca(
        ownerUserId: String,
        juegoSeleccionado: JuegoCatalogoUiModel
    ): Boolean {
        val existente = videojuegoDao.obtenerPorOwnerYExternalGameId(
            ownerUserId = ownerUserId,
            externalGameId = juegoSeleccionado.externalGameId
        )
        if (existente != null) return false

        val juegoRemotoExistente = obtenerJuegoRemotoPorExternalGameId(
            ownerUserId = ownerUserId,
            externalGameId = juegoSeleccionado.externalGameId
        )
        if (juegoRemotoExistente != null) {
            videojuegoDao.guardarTodos(listOf(juegoRemotoExistente))
            return false
        }

        val now = System.currentTimeMillis()
        val juego = EntidadVideojuego(
            gameId = UUID.randomUUID().toString(),
            externalGameId = juegoSeleccionado.externalGameId,
            externalSource = "IGDB",
            ownerUserId = ownerUserId,
            title = juegoSeleccionado.title,
            description = juegoSeleccionado.description,
            coverUrl = juegoSeleccionado.coverUrl,
            releaseDate = juegoSeleccionado.releaseDate,
            genre = juegoSeleccionado.genre,
            platform = juegoSeleccionado.platform,
            disponibleParaIntercambio = false,
            estadoIntercambio = EstadoIntercambioVideojuego.DISPONIBLE,
            createdAt = now,
            updatedAt = now
        )
        videojuegoDao.guardarTodos(listOf(juego))
        guardarJuegoEnRemoto(juego)
        return true
    }

    /** Sobrecarga para reutilizar el mismo guardado desde los resultados de busqueda. */
    suspend fun anadirJuegoABiblioteca(
        ownerUserId: String,
        juegoSeleccionado: ResultadoBusquedaVideojuego
    ): Boolean = anadirJuegoABiblioteca(
        ownerUserId = ownerUserId,
        juegoSeleccionado = juegoSeleccionado.aJuegoCatalogo()
    )

    suspend fun estaEnBiblioteca(
        ownerUserId: String,
        externalGameId: String
    ): Boolean {
        val juegoLocal = videojuegoDao.obtenerPorOwnerYExternalGameId(
            ownerUserId = ownerUserId,
            externalGameId = externalGameId
        )
        if (juegoLocal != null) return true

        return obtenerJuegoRemotoPorExternalGameId(
            ownerUserId = ownerUserId,
            externalGameId = externalGameId
        ) != null
    }

    /** Elimina el juego de Room y tambien de la subcoleccion remota del usuario. */
    suspend fun quitarJuegoDeBiblioteca(
        ownerUserId: String,
        externalGameId: String
    ): Boolean {
        val juegoRemotoExistente = obtenerJuegoRemotoPorExternalGameId(
            ownerUserId = ownerUserId,
            externalGameId = externalGameId
        )
        val existeLocal = videojuegoDao.obtenerPorOwnerYExternalGameId(
            ownerUserId = ownerUserId,
            externalGameId = externalGameId
        ) != null

        if (!existeLocal && juegoRemotoExistente == null) return false

        videojuegoDao.eliminarPorOwnerYExternalGameId(
            ownerUserId = ownerUserId,
            externalGameId = externalGameId
        )

        val documentos = bibliotecaCollection(ownerUserId)
            .whereEqualTo("externalGameId", externalGameId)
            .get()
            .await()
            .documents

        if (documentos.isNotEmpty()) {
            val batch = firestore.batch()
            documentos.forEach { documento -> batch.delete(documento.reference) }
            batch.commit().await()
        }

        return true
    }

    /**
     * Sincroniza la biblioteca remota con la local.
     *
     * Si el remoto aun esta vacio y [uploadLocal] es true, sube primero la
     * copia local para no perder el trabajo previo del usuario.
     */
    suspend fun sincronizarBibliotecaConRemoto(
        ownerUserId: String,
        uploadLocal: Boolean
    ) {
        var snapshot = bibliotecaCollection(ownerUserId).get().await()
        if (uploadLocal && snapshot.isEmpty) {
            videojuegoDao.obtenerBibliotecaDeUsuario(ownerUserId)
                .distinctBy { it.ownerUserId to it.externalGameId }
                .forEach { guardarJuegoEnRemoto(it) }
            snapshot = bibliotecaCollection(ownerUserId).get().await()
        }

        val juegosRemotos = deduplicarSnapshotBiblioteca(
            ownerUserId = ownerUserId,
            documents = snapshot.documents.filterIsInstance<QueryDocumentSnapshot>()
        )
        videojuegoDao.eliminarBibliotecaDeUsuario(ownerUserId)
        if (juegosRemotos.isNotEmpty()) {
            videojuegoDao.guardarTodos(juegosRemotos)
        }
    }

    /** Reutiliza el token de Twitch mientras siga vigente para no pedir uno en cada consulta. */
    private suspend fun obtenerTokenAcceso(): String {
        val now = System.currentTimeMillis()
        val tokenActual = accessTokenCache
        if (!tokenActual.isNullOrBlank() && now < accessTokenExpiresAtMillis) {
            return tokenActual
        }

        val token = apiTwitchAuthService.solicitarTokenCliente(
            clientId = clientId,
            clientSecret = clientSecret
        )
        accessTokenCache = token.accessToken
        // Dejamos margen para no apurar el vencimiento justo durante una busqueda.
        accessTokenExpiresAtMillis = now + ((token.expiresIn - 60).coerceAtLeast(60) * 1_000)
        return token.accessToken
    }

    /** Valida lo minimo necesario antes de consultar IGDB. */
    private fun validarAccesoIgdb() {
        if (!monitorConexion.estaConectado()) {
            throw IllegalStateException("No hay conexion a internet para consultar el catalogo.")
        }
        require(clientId.isNotBlank()) { "Falta configurar igdb.clientId en local.properties." }
        require(clientSecret.isNotBlank()) { "Falta configurar igdb.clientSecret en local.properties." }
    }

    private fun construirConsultaIgdb(nombre: String) = """
        fields name, genres.name, cover.url, first_release_date, platforms.name, summary;
        search "$nombre";
        where version_parent = null;
        limit 20;
    """.trimIndent().toIgdbBody()

    private fun construirConsultaPopulares(limit: Int) = """
        fields name, genres.name, cover.url, first_release_date, platforms.name, summary;
        where version_parent = null
          & cover != null
          & total_rating_count > 40;
        sort total_rating_count desc;
        limit $limit;
    """.trimIndent().toIgdbBody()

    private fun construirConsultaGenero(genreId: Long, limit: Int) = """
        fields name, genres.name, cover.url, first_release_date, platforms.name, summary;
        where version_parent = null
          & cover != null
          & genres = ($genreId);
        sort total_rating_count desc;
        limit $limit;
    """.trimIndent().toIgdbBody()

    private fun construirConsultaTema(themeId: Long, limit: Int) = """
        fields name, genres.name, cover.url, first_release_date, platforms.name, summary;
        where version_parent = null
          & cover != null
          & themes = ($themeId);
        sort total_rating_count desc;
        limit $limit;
    """.trimIndent().toIgdbBody()

    private suspend fun resolverGeneroId(slug: String): Long {
        cacheGeneros[slug]?.let { return it }
        val consulta = """fields id,name,slug; where slug = "$slug"; limit 1;""".toIgdbBody()
        val genero = apiVideojuegosService.consultarGeneros(
            clientId = clientId,
            authorization = "Bearer ${obtenerTokenAcceso()}",
            consulta = consulta
        ).firstOrNull() ?: throw IllegalStateException("No hemos podido resolver el genero $slug en IGDB.")
        cacheGeneros[slug] = genero.id
        return genero.id
    }

    /** Guarda el identificador de IGDB para no repetir consultas de taxonomias ya resueltas. */
    private suspend fun resolverTemaId(slug: String): Long {
        cacheTemas[slug]?.let { return it }
        val consulta = """fields id,name,slug; where slug = "$slug"; limit 1;""".toIgdbBody()
        val tema = apiVideojuegosService.consultarTemas(
            clientId = clientId,
            authorization = "Bearer ${obtenerTokenAcceso()}",
            consulta = consulta
        ).firstOrNull() ?: throw IllegalStateException("No hemos podido resolver el tema $slug en IGDB.")
        cacheTemas[slug] = tema.id
        return tema.id
    }

    private fun RespuestaVideojuegoIgdbDto.aResultadoBusqueda(): ResultadoBusquedaVideojuego {
        val urlPortada = portada?.url
            ?.let { if (it.startsWith("//")) "https:$it" else it }
            ?.replace("t_thumb", "t_cover_big")

        return ResultadoBusquedaVideojuego(
            externalGameId = id.toString(),
            externalSource = "IGDB",
            title = titulo,
            coverUrl = urlPortada,
            releaseDate = fechaLanzamiento,
            genre = generos?.joinToString(", ") { it.nombre },
            platform = plataformas?.joinToString(", ") { it.nombre },
            description = resumen
        )
    }

    private fun RespuestaVideojuegoIgdbDto.aJuegoCatalogo(): JuegoCatalogoUiModel {
        val urlPortada = portada?.url
            ?.let { if (it.startsWith("//")) "https:$it" else it }
            ?.replace("t_thumb", "t_cover_big")

        return JuegoCatalogoUiModel(
            externalGameId = id.toString(),
            title = titulo,
            coverUrl = urlPortada,
            releaseDate = fechaLanzamiento,
            genre = generos?.joinToString(", ") { it.nombre },
            platform = plataformas?.joinToString(", ") { it.nombre },
            description = resumen
        )
    }

    private fun ResultadoBusquedaVideojuego.aJuegoCatalogo() = JuegoCatalogoUiModel(
        externalGameId = externalGameId,
        title = title,
        coverUrl = coverUrl,
        releaseDate = releaseDate,
        genre = genre,
        platform = platform,
        description = description
    )

    private fun String.toIgdbBody() = toRequestBody("text/plain".toMediaType())

    /** Sube la version "limpia" del juego a la biblioteca remota del usuario. */
    private suspend fun guardarJuegoEnRemoto(juego: EntidadVideojuego) {
        bibliotecaCollection(juego.ownerUserId)
            .document(juego.gameId)
            .set(VideojuegoBibliotecaRemoto.desdeEntidad(juego))
            .await()
    }

    private suspend fun obtenerJuegoRemotoPorExternalGameId(
        ownerUserId: String,
        externalGameId: String
    ): EntidadVideojuego? {
        val documentos = bibliotecaCollection(ownerUserId)
            .whereEqualTo("externalGameId", externalGameId)
            .get()
            .await()
            .documents
            .filterIsInstance<QueryDocumentSnapshot>()

        return deduplicarSnapshotBiblioteca(
            ownerUserId = ownerUserId,
            documents = documentos
        ).firstOrNull()
    }

    /**
     * Firestore puede contener duplicados por importaciones o escrituras
     * repetidas. Este paso elige una version canonica y limpia el resto.
     */
    private suspend fun deduplicarSnapshotBiblioteca(
        ownerUserId: String,
        documents: List<QueryDocumentSnapshot>
    ): List<EntidadVideojuego> {
        if (documents.isEmpty()) return emptyList()

        val agrupados = documents
            .mapNotNull { documento ->
                documento.toObject(VideojuegoBibliotecaRemoto::class.java)
                    ?.aEntidadVideojuego()
                    ?.takeIf { it.ownerUserId == ownerUserId }
                    ?.let { documento to it }
            }
            .groupBy { (_, juego) ->
                juego.externalGameId.ifBlank { juego.gameId }
            }

        val duplicadosAEliminar = mutableListOf<QueryDocumentSnapshot>()
        val juegosCanonicos = agrupados.values.mapNotNull { entradas ->
            val canonica = entradas.maxWithOrNull(
                compareBy<Pair<QueryDocumentSnapshot, EntidadVideojuego>> { it.second.updatedAt }
                    .thenBy { it.second.createdAt }
                    .thenBy { it.second.gameId }
            ) ?: return@mapNotNull null

            duplicadosAEliminar += entradas
                .filterNot { it.first.id == canonica.first.id }
                .map { it.first }

            canonica.second
        }

        if (duplicadosAEliminar.isNotEmpty()) {
            val batch = firestore.batch()
            duplicadosAEliminar.forEach { documento -> batch.delete(documento.reference) }
            batch.commit().await()
        }

        return juegosCanonicos.sortedBy { it.title.lowercase() }
    }

    private fun bibliotecaCollection(ownerUserId: String) = firestore
        .collection("users")
        .document(ownerUserId)
        .collection("library")

    companion object {
        /** Definicion central de las secciones visibles en la home. */
        val seccionesCatalogo = listOf(
            DefinicionSeccionCatalogo("populares", "Populares", FiltroCatalogo.Populares),
            DefinicionSeccionCatalogo("action", "Accion", FiltroCatalogo.Tema("action")),
            DefinicionSeccionCatalogo("adventure", "Aventura", FiltroCatalogo.Genero("adventure")),
            DefinicionSeccionCatalogo("rpg", "RPG", FiltroCatalogo.Genero("role-playing-rpg")),
            DefinicionSeccionCatalogo("horror", "Terror", FiltroCatalogo.Tema("horror")),
            DefinicionSeccionCatalogo("shooter", "Shooter", FiltroCatalogo.Genero("shooter")),
            DefinicionSeccionCatalogo("racing", "Carreras", FiltroCatalogo.Genero("racing")),
            DefinicionSeccionCatalogo("indie", "Indie", FiltroCatalogo.Genero("indie"))
        )
    }
}

/** Version remota del juego guardado dentro de la biblioteca del usuario. */
private data class VideojuegoBibliotecaRemoto(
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
) {
    fun aEntidadVideojuego() = EntidadVideojuego(
        gameId = gameId,
        externalGameId = externalGameId,
        externalSource = externalSource,
        ownerUserId = ownerUserId,
        title = title,
        description = description,
        coverUrl = coverUrl,
        releaseDate = releaseDate,
        genre = genre,
        platform = platform,
        developer = developer,
        publisher = publisher,
        criticRating = criticRating,
        disponibleParaIntercambio = disponibleParaIntercambio,
        estadoIntercambio = estadoIntercambio,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun desdeEntidad(juego: EntidadVideojuego) = VideojuegoBibliotecaRemoto(
            gameId = juego.gameId,
            externalGameId = juego.externalGameId,
            externalSource = juego.externalSource,
            ownerUserId = juego.ownerUserId,
            title = juego.title,
            description = juego.description,
            coverUrl = juego.coverUrl,
            releaseDate = juego.releaseDate,
            genre = juego.genre,
            platform = juego.platform,
            developer = juego.developer,
            publisher = juego.publisher,
            criticRating = juego.criticRating,
            disponibleParaIntercambio = juego.disponibleParaIntercambio,
            estadoIntercambio = juego.estadoIntercambio,
            createdAt = juego.createdAt,
            updatedAt = juego.updatedAt
        )
    }
}

/** Describe cada seccion del catalogo y el filtro que la alimenta. */
data class DefinicionSeccionCatalogo(
    val id: String,
    val title: String,
    val filtro: FiltroCatalogo,
    val limit: Int = 24
)

/** Tipos de filtro que se traducen a consultas concretas de IGDB. */
sealed interface FiltroCatalogo {
    data object Populares : FiltroCatalogo
    data class Genero(val slug: String) : FiltroCatalogo
    data class Tema(val slug: String) : FiltroCatalogo
}
