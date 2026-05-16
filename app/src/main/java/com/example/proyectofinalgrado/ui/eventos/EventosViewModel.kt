package com.example.proyectofinalgrado.ui.eventos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.proyectofinalgrado.data.repository.eventos.DatosCreacionEvento
import com.example.proyectofinalgrado.data.repository.eventos.EventoUiModel
import com.example.proyectofinalgrado.data.repository.eventos.RepositorioEventos
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de la pantalla de eventos y del formulario de creacion. */
data class EventosUiState(
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val eventos: List<EventoUiModel> = emptyList(),
    val titleInput: String = "",
    val dateInput: String = "",
    val locationInput: String = "",
    val descriptionInput: String = "",
    val mensajeError: String? = null,
    val mensajeInfo: String? = null
)

/** Gestiona la lista de eventos y el alta de nuevos encuentros sociales. */
class EventosViewModel(
    private val repositorioEventos: RepositorioEventos,
    private val currentUserId: String
) : ViewModel() {

    private val _estadoUi = MutableStateFlow(EventosUiState())
    val estadoUi: StateFlow<EventosUiState> = _estadoUi.asStateFlow()

    init {
        cargarEventos()
    }

    fun onTitleChange(value: String) {
        _estadoUi.update { it.copy(titleInput = value) }
    }

    fun onDateChange(value: String) {
        _estadoUi.update { it.copy(dateInput = value) }
    }

    fun onLocationChange(value: String) {
        _estadoUi.update { it.copy(locationInput = value) }
    }

    fun onDescriptionChange(value: String) {
        _estadoUi.update { it.copy(descriptionInput = value) }
    }

    fun cargarEventos() {
        viewModelScope.launch {
            _estadoUi.update {
                it.copy(
                    isLoading = true,
                    mensajeError = null,
                    mensajeInfo = null
                )
            }
            runCatching {
                repositorioEventos.listarEventos()
            }.onSuccess { eventos ->
                _estadoUi.update {
                    it.copy(
                        isLoading = false,
                        eventos = eventos
                    )
                }
            }.onFailure { error ->
                _estadoUi.update {
                    it.copy(
                        isLoading = false,
                        mensajeError = error.message ?: "No hemos podido cargar los eventos ahora mismo."
                    )
                }
            }
        }
    }

    fun crearEvento() {
        val estadoActual = _estadoUi.value
        viewModelScope.launch {
            _estadoUi.update {
                it.copy(
                    isSubmitting = true,
                    mensajeError = null,
                    mensajeInfo = null
                )
            }
            runCatching {
                // Se toma una foto del formulario para crear el evento con los
                // datos visibles en el momento de pulsar el boton.
                repositorioEventos.crearEvento(
                    currentUserId = currentUserId,
                    datos = DatosCreacionEvento(
                        title = estadoActual.titleInput,
                        dateText = estadoActual.dateInput,
                        locationName = estadoActual.locationInput,
                        description = estadoActual.descriptionInput
                    )
                )
            }.onSuccess { eventoCreado ->
                _estadoUi.update {
                    it.copy(
                        isSubmitting = false,
                        eventos = listOf(eventoCreado) + it.eventos.sortedBy { evento -> evento.scheduledAt },
                        titleInput = "",
                        dateInput = "",
                        locationInput = "",
                        descriptionInput = "",
                        mensajeInfo = "Evento creado correctamente."
                    )
                }
            }.onFailure { error ->
                _estadoUi.update {
                    it.copy(
                        isSubmitting = false,
                        mensajeError = error.message ?: "No hemos podido crear el evento."
                    )
                }
            }
        }
    }

    companion object {
        fun factory(
            repositorioEventos: RepositorioEventos,
            currentUserId: String
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return EventosViewModel(repositorioEventos, currentUserId) as T
                }
            }
        }
    }
}
