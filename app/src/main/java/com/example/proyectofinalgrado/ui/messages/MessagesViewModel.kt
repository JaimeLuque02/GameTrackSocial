package com.example.proyectofinalgrado.ui.messages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.proyectofinalgrado.data.repository.chat.RepositorioChat
import com.example.proyectofinalgrado.data.repository.chat.ResumenConversacionChat
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/** Estado de la bandeja de conversaciones. */
data class EstadoUiMensajes(
    val isLoading: Boolean = true,
    val conversaciones: List<ResumenConversacionChat> = emptyList(),
    val mensajeError: String? = null
)

/** Observa la lista de conversaciones del usuario autenticado. */
class MessagesViewModel(
    private val repositorioChat: RepositorioChat,
    private val currentUserId: String
) : ViewModel() {

    private val _estadoUi = MutableStateFlow(EstadoUiMensajes())
    val estadoUi: StateFlow<EstadoUiMensajes> = _estadoUi.asStateFlow()

    /** Activa la escucha en tiempo real de la bandeja de mensajes. */
    fun cargarConversaciones() {
        if (currentUserId.isBlank()) {
            _estadoUi.value = EstadoUiMensajes(
                isLoading = false,
                mensajeError = "No hay una sesion activa para cargar tus mensajes."
            )
            return
        }

        viewModelScope.launch {
            repositorioChat.observarConversaciones(currentUserId)
                .catch { error ->
                    _estadoUi.value = _estadoUi.value.copy(
                        isLoading = false,
                        mensajeError = error.aMensajeUiMensajes()
                    )
                }
                .collect { conversaciones ->
                    _estadoUi.value = EstadoUiMensajes(
                        isLoading = false,
                        conversaciones = conversaciones,
                        mensajeError = null
                    )
                }
        }
    }

    companion object {
        fun factory(
            repositorioChat: RepositorioChat,
            currentUserId: String
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MessagesViewModel(repositorioChat, currentUserId) as T
                }
            }
        }
    }
}

/** Traduce errores tecnicos de Firebase a mensajes de UI mas entendibles. */
private fun Throwable.aMensajeUiMensajes(): String {
    return when (this) {
        is FirebaseNetworkException ->
            "No hay conexion para cargar tus conversaciones en este momento."
        is FirebaseFirestoreException -> when (code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Firestore ha rechazado el acceso a tus conversaciones. Revisa las reglas de seguridad."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "El servicio de mensajes no esta disponible temporalmente."
            else -> message ?: "No se pudieron cargar tus conversaciones."
        }
        else -> message ?: "Ha ocurrido un error al abrir la bandeja de mensajes."
    }
}
