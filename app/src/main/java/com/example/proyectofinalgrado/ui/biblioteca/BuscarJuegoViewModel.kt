package com.example.proyectofinalgrado.ui.biblioteca

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.proyectofinalgrado.data.repository.RepositorioVideojuegos
import com.example.proyectofinalgrado.data.repository.ResultadoBusquedaVideojuego
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de la busqueda manual en el catalogo remoto. */
data class BuscarJuegoUiState(
    val consulta: String = "",
    val isLoading: Boolean = false,
    val resultados: List<ResultadoBusquedaVideojuego> = emptyList(),
    val juegosEnBiblioteca: Set<String> = emptySet(),
    val mensajeError: String? = null,
    val mensajeInfo: String? = null,
    val ultimoJuegoAnadido: String? = null
)

/**
 * Orquesta la busqueda en IGDB y el guardado posterior en la biblioteca del
 * usuario actual.
 */
class BuscarJuegoViewModel(
    private val repositorioVideojuegos: RepositorioVideojuegos,
    private val currentUserId: String,
    initialQuery: String = ""
) : ViewModel() {

    private val _estadoUi = MutableStateFlow(
        BuscarJuegoUiState(consulta = initialQuery.trim())
    )
    val estadoUi: StateFlow<BuscarJuegoUiState> = _estadoUi.asStateFlow()

    init {
        if (_estadoUi.value.consulta.isNotBlank()) {
            buscar()
        }
    }

    fun actualizarConsulta(nuevaConsulta: String) {
        _estadoUi.update {
            it.copy(
                consulta = nuevaConsulta,
                mensajeError = null,
                mensajeInfo = null
            )
        }
    }

    fun buscar() {
        val consulta = estadoUi.value.consulta.trim()
        if (consulta.isBlank()) {
            _estadoUi.update {
                it.copy(
                    mensajeError = "Escribe el nombre de un juego para buscarlo.",
                    resultados = emptyList(),
                    juegosEnBiblioteca = emptySet()
                )
            }
            return
        }

        viewModelScope.launch {
            _estadoUi.update {
                it.copy(
                    isLoading = true,
                    mensajeError = null,
                    mensajeInfo = null,
                    ultimoJuegoAnadido = null
                )
            }
            runCatching {
                val resultados = repositorioVideojuegos.buscarEnIgdb(consulta)
                val juegosEnBiblioteca = resultados
                    .map { it.externalGameId }
                    .filter { externalGameId ->
                        repositorioVideojuegos.estaEnBiblioteca(
                            ownerUserId = currentUserId,
                            externalGameId = externalGameId
                        )
                    }
                    .toSet()
                resultados to juegosEnBiblioteca
            }.onSuccess { (resultados, juegosEnBiblioteca) ->
                _estadoUi.update {
                    it.copy(
                        isLoading = false,
                        resultados = resultados,
                        juegosEnBiblioteca = juegosEnBiblioteca,
                        mensajeInfo = if (resultados.isEmpty()) {
                            "No hemos encontrado resultados para \"$consulta\"."
                        } else {
                            null
                        }
                    )
                }
            }.onFailure { error ->
                _estadoUi.update {
                    it.copy(
                        isLoading = false,
                        resultados = emptyList(),
                        juegosEnBiblioteca = emptySet(),
                        mensajeError = error.message ?: "No hemos podido consultar IGDB ahora mismo."
                    )
                }
            }
        }
    }

    fun anadirJuego(juego: ResultadoBusquedaVideojuego) {
        viewModelScope.launch {
            _estadoUi.update {
                it.copy(
                    isLoading = true,
                    mensajeError = null,
                    mensajeInfo = null,
                    ultimoJuegoAnadido = null
                )
            }
            runCatching {
                repositorioVideojuegos.anadirJuegoABiblioteca(
                    ownerUserId = currentUserId,
                    juegoSeleccionado = juego
                )
            }.onSuccess { seAnadio ->
                _estadoUi.update {
                    it.copy(
                        isLoading = false,
                        juegosEnBiblioteca = it.juegosEnBiblioteca + juego.externalGameId,
                        mensajeInfo = if (seAnadio) {
                            "\"${juego.title}\" se ha añadido a tu biblioteca."
                        } else {
                            "\"${juego.title}\" ya estaba en tu biblioteca."
                        },
                        ultimoJuegoAnadido = if (seAnadio) juego.title else null
                    )
                }
            }.onFailure { error ->
                _estadoUi.update {
                    it.copy(
                        isLoading = false,
                        mensajeError = error.message ?: "No hemos podido guardar el juego en tu biblioteca."
                    )
                }
            }
        }
    }

    fun quitarJuego(juego: ResultadoBusquedaVideojuego) {
        viewModelScope.launch {
            _estadoUi.update {
                it.copy(
                    isLoading = true,
                    mensajeError = null,
                    mensajeInfo = null,
                    ultimoJuegoAnadido = null
                )
            }
            runCatching {
                repositorioVideojuegos.quitarJuegoDeBiblioteca(
                    ownerUserId = currentUserId,
                    externalGameId = juego.externalGameId
                )
            }.onSuccess { seElimino ->
                _estadoUi.update {
                    it.copy(
                        isLoading = false,
                        juegosEnBiblioteca = if (seElimino) {
                            it.juegosEnBiblioteca - juego.externalGameId
                        } else {
                            it.juegosEnBiblioteca
                        },
                        mensajeInfo = if (seElimino) {
                            "\"${juego.title}\" se ha quitado de tu biblioteca."
                        } else {
                            "\"${juego.title}\" ya no estaba en tu biblioteca."
                        }
                    )
                }
            }.onFailure { error ->
                _estadoUi.update {
                    it.copy(
                        isLoading = false,
                        mensajeError = error.message ?: "No hemos podido quitar el juego de tu biblioteca."
                    )
                }
            }
        }
    }

    fun limpiarMensajes() {
        _estadoUi.update {
            it.copy(
                mensajeError = null,
                mensajeInfo = null,
                ultimoJuegoAnadido = null
            )
        }
    }

    companion object {
        fun factory(
            repositorioVideojuegos: RepositorioVideojuegos,
            currentUserId: String,
            initialQuery: String = ""
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return BuscarJuegoViewModel(
                        repositorioVideojuegos = repositorioVideojuegos,
                        currentUserId = currentUserId,
                        initialQuery = initialQuery
                    ) as T
                }
            }
        }
    }
}
