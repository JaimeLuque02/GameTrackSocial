package com.example.proyectofinalgrado.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.proyectofinalgrado.data.repository.JuegoCatalogoUiModel
import com.example.proyectofinalgrado.data.repository.RepositorioVideojuegos
import com.example.proyectofinalgrado.data.repository.SeccionCatalogoUiModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de la pantalla principal con varias secciones del catalogo. */
data class HomeUiState(
    val isLoading: Boolean = true,
    val secciones: List<SeccionCatalogoUiModel> = emptyList(),
    val mensajeError: String? = null
)

/** Estado de una seccion concreta del catalogo. */
data class CatalogSectionUiState(
    val isLoading: Boolean = true,
    val title: String = "",
    val juegos: List<JuegoCatalogoUiModel> = emptyList(),
    val mensajeError: String? = null
)

/** Estado del detalle de un juego y su relacion con la biblioteca del usuario. */
data class GameDetailUiState(
    val isLoading: Boolean = true,
    val juego: JuegoCatalogoUiModel? = null,
    val mensajeError: String? = null,
    val mensajeInfo: String? = null,
    val yaEnBiblioteca: Boolean = false,
    val procesandoBiblioteca: Boolean = false
)

/** Carga las secciones destacadas del catalogo para la home. */
class HomeViewModel(
    private val repositorioVideojuegos: RepositorioVideojuegos
) : ViewModel() {

    private val _estadoUi = MutableStateFlow(HomeUiState())
    val estadoUi: StateFlow<HomeUiState> = _estadoUi.asStateFlow()

    init {
        cargarCatalogo()
    }

    fun cargarCatalogo() {
        viewModelScope.launch {
            _estadoUi.update { it.copy(isLoading = true, mensajeError = null) }
            runCatching {
                repositorioVideojuegos.obtenerSeccionesCatalogo()
            }.onSuccess { secciones ->
                _estadoUi.value = HomeUiState(isLoading = false, secciones = secciones)
            }.onFailure { error ->
                _estadoUi.value = HomeUiState(
                    isLoading = false,
                    mensajeError = error.message ?: "No hemos podido cargar el catalogo ahora mismo."
                )
            }
        }
    }

    companion object {
        fun factory(repositorioVideojuegos: RepositorioVideojuegos): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(repositorioVideojuegos) as T
                }
            }
        }
    }
}

/** Carga todos los juegos de una categoria del catalogo. */
class CatalogSectionViewModel(
    private val repositorioVideojuegos: RepositorioVideojuegos
) : ViewModel() {

    private val _estadoUi = MutableStateFlow(CatalogSectionUiState())
    val estadoUi: StateFlow<CatalogSectionUiState> = _estadoUi.asStateFlow()

    fun cargarSeccion(sectionId: String) {
        val title = RepositorioVideojuegos.seccionesCatalogo.firstOrNull { it.id == sectionId }?.title
            ?: "Catalogo"
        viewModelScope.launch {
            _estadoUi.value = CatalogSectionUiState(isLoading = true, title = title)
            runCatching {
                repositorioVideojuegos.obtenerJuegosPorSeccion(sectionId)
            }.onSuccess { juegos ->
                _estadoUi.value = CatalogSectionUiState(
                    isLoading = false,
                    title = title,
                    juegos = juegos
                )
            }.onFailure { error ->
                _estadoUi.value = CatalogSectionUiState(
                    isLoading = false,
                    title = title,
                    mensajeError = error.message ?: "No hemos podido abrir esta seccion."
                )
            }
        }
    }

    companion object {
        fun factory(repositorioVideojuegos: RepositorioVideojuegos): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CatalogSectionViewModel(repositorioVideojuegos) as T
                }
            }
        }
    }
}

/**
 * Gestiona la ficha de detalle de un juego y las acciones de anadir/quitar de
 * la biblioteca personal.
 */
class GameDetailViewModel(
    private val repositorioVideojuegos: RepositorioVideojuegos,
    private val currentUserId: String
) : ViewModel() {

    private val _estadoUi = MutableStateFlow(GameDetailUiState())
    val estadoUi: StateFlow<GameDetailUiState> = _estadoUi.asStateFlow()

    fun cargarJuego(gameId: String) {
        viewModelScope.launch {
            // El detalle necesita tanto la informacion remota del juego como
            // saber si ya esta en la biblioteca actual del usuario.
            _estadoUi.value = GameDetailUiState(isLoading = true)
            runCatching {
                val juego = repositorioVideojuegos.obtenerDetalleJuego(gameId)
                    ?: throw IllegalStateException("No hemos encontrado el juego solicitado.")
                val yaEnBiblioteca = repositorioVideojuegos.estaEnBiblioteca(
                    ownerUserId = currentUserId,
                    externalGameId = gameId
                )
                juego to yaEnBiblioteca
            }.onSuccess { (juego, yaEnBiblioteca) ->
                _estadoUi.value = GameDetailUiState(
                    isLoading = false,
                    juego = juego,
                    yaEnBiblioteca = yaEnBiblioteca
                )
            }.onFailure { error ->
                _estadoUi.value = GameDetailUiState(
                    isLoading = false,
                    mensajeError = error.message ?: "No hemos podido cargar la ficha del juego."
                )
            }
        }
    }

    fun anadirABiblioteca() {
        val juego = estadoUi.value.juego ?: return
        if (estadoUi.value.yaEnBiblioteca) return

        viewModelScope.launch {
            _estadoUi.update {
                it.copy(
                    procesandoBiblioteca = true,
                    mensajeError = null,
                    mensajeInfo = null
                )
            }
            runCatching {
                repositorioVideojuegos.anadirJuegoABiblioteca(currentUserId, juego)
            }.onSuccess { anadido ->
                _estadoUi.update {
                    it.copy(
                        procesandoBiblioteca = false,
                        yaEnBiblioteca = anadido || it.yaEnBiblioteca,
                        mensajeInfo = if (anadido) {
                            "\"${juego.title}\" se ha añadido a tu biblioteca."
                        } else {
                            "\"${juego.title}\" ya estaba en tu biblioteca."
                        }
                    )
                }
            }.onFailure { error ->
                _estadoUi.update {
                    it.copy(
                        procesandoBiblioteca = false,
                        mensajeError = error.message ?: "No hemos podido añadir el juego a tu biblioteca."
                    )
                }
            }
        }
    }

    /** Sigue el mismo patron que el alta, pero reflejando la retirada del juego. */
    fun quitarDeBiblioteca() {
        val juego = estadoUi.value.juego ?: return

        viewModelScope.launch {
            _estadoUi.update {
                it.copy(
                    procesandoBiblioteca = true,
                    mensajeError = null,
                    mensajeInfo = null
                )
            }
            runCatching {
                repositorioVideojuegos.quitarJuegoDeBiblioteca(
                    ownerUserId = currentUserId,
                    externalGameId = juego.externalGameId
                )
            }.onSuccess { eliminado ->
                _estadoUi.update {
                    it.copy(
                        procesandoBiblioteca = false,
                        yaEnBiblioteca = if (eliminado) false else it.yaEnBiblioteca,
                        mensajeInfo = if (eliminado) {
                            "\"${juego.title}\" se ha quitado de tu biblioteca."
                        } else {
                            "\"${juego.title}\" ya no estaba en tu biblioteca."
                        }
                    )
                }
            }.onFailure { error ->
                _estadoUi.update {
                    it.copy(
                        procesandoBiblioteca = false,
                        mensajeError = error.message ?: "No hemos podido quitar el juego de tu biblioteca."
                    )
                }
            }
        }
    }

    companion object {
        fun factory(
            repositorioVideojuegos: RepositorioVideojuegos,
            currentUserId: String
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return GameDetailViewModel(repositorioVideojuegos, currentUserId) as T
                }
            }
        }
    }
}
