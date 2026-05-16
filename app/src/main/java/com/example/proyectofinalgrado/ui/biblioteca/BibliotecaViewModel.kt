package com.example.proyectofinalgrado.ui.biblioteca

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.proyectofinalgrado.data.local.room.dao.VideojuegoDao
import com.example.proyectofinalgrado.data.local.room.entity.EntidadVideojuego
import com.example.proyectofinalgrado.data.repository.RepositorioVideojuegos
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Estado simple de la biblioteca local mostrada en pantalla. */
data class BibliotecaUiState(
    val videojuegos: List<EntidadVideojuego> = emptyList()
)

/**
 * Expone la biblioteca del usuario como flujo de Room y lanza una
 * sincronizacion inicial con Firestore.
 */
class BibliotecaViewModel(
    videojuegoDao: VideojuegoDao,
    private val repositorioVideojuegos: RepositorioVideojuegos,
    private val ownerUserId: String
) : ViewModel() {

    val estadoUi: StateFlow<BibliotecaUiState> = videojuegoDao.observarBibliotecaDeUsuario(ownerUserId)
        .map { BibliotecaUiState(videojuegos = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BibliotecaUiState()
        )

    init {
        viewModelScope.launch {
            // La UI lee de Room; esta sincronizacion actualiza esa copia con la
            // ultima version remota sin bloquear la carga inicial.
            runCatching {
                repositorioVideojuegos.sincronizarBibliotecaConRemoto(
                    ownerUserId = ownerUserId,
                    uploadLocal = true
                )
            }
        }
    }

    companion object {
        fun factory(
            videojuegoDao: VideojuegoDao,
            repositorioVideojuegos: RepositorioVideojuegos,
            ownerUserId: String
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return BibliotecaViewModel(videojuegoDao, repositorioVideojuegos, ownerUserId) as T
                }
            }
        }
    }
}
