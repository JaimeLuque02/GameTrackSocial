package com.example.proyectofinalgrado.ui.intercambio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.proyectofinalgrado.data.repository.chat.MensajeChat
import com.example.proyectofinalgrado.data.repository.chat.ParticipanteChat
import com.example.proyectofinalgrado.data.repository.chat.RepositorioChat
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/** Estado del chat privado con un amigo concreto. */
data class EstadoUiChat(
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
    val participante: ParticipanteChat? = null,
    val mensajes: List<MensajeChat> = emptyList(),
    val mensajeError: String? = null
)

/** Gestiona la escucha del chat y el envio de nuevos mensajes. */
class ChatViewModel(
    private val repositorioChat: RepositorioChat,
    private val currentUserId: String
) : ViewModel() {

    private val _estadoUi = MutableStateFlow(EstadoUiChat())
    val estadoUi: StateFlow<EstadoUiChat> = _estadoUi.asStateFlow()

    private var chatJob: Job? = null

    fun iniciarChat(friendUserId: String) {
        if (currentUserId.isBlank()) {
            _estadoUi.value = EstadoUiChat(
                isLoading = false,
                mensajeError = "No hay una sesion activa para abrir el chat."
            )
            return
        }

        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            _estadoUi.value = _estadoUi.value.copy(isLoading = true, mensajeError = null)

            // La cabecera del chat se intenta resolver aparte para poder mostrar
            // nombre/foto aunque aun no hayan llegado mensajes.
            runCatching {
                repositorioChat.obtenerParticipante(friendUserId)
            }.onSuccess { participante ->
                _estadoUi.value = _estadoUi.value.copy(participante = participante)
            }.onFailure { error ->
                _estadoUi.value = _estadoUi.value.copy(
                    participante = null,
                    mensajeError = error.aMensajeUiChat()
                )
            }

            repositorioChat.observarMensajes(currentUserId, friendUserId)
                .catch { error ->
                    _estadoUi.value = _estadoUi.value.copy(
                        isLoading = false,
                        mensajeError = error.aMensajeUiChat()
                    )
                }
                .collect { mensajes ->
                    _estadoUi.value = _estadoUi.value.copy(
                        isLoading = false,
                        mensajes = mensajes,
                        mensajeError = null
                    )
                }
        }
    }

    fun enviarMensaje(friendUserId: String, cuerpo: String, onSent: () -> Unit) {
        if (_estadoUi.value.isSending) return

        viewModelScope.launch {
            _estadoUi.value = _estadoUi.value.copy(isSending = true, mensajeError = null)
            runCatching {
                repositorioChat.enviarMensaje(currentUserId, friendUserId, cuerpo)
            }.onSuccess {
                _estadoUi.value = _estadoUi.value.copy(isSending = false)
                onSent()
            }.onFailure { error ->
                _estadoUi.value = _estadoUi.value.copy(
                    isSending = false,
                    mensajeError = error.aMensajeUiChat()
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
                    return ChatViewModel(repositorioChat, currentUserId) as T
                }
            }
        }
    }
}

/** Traduce errores de Firebase a textos breves y accionables en pantalla. */
private fun Throwable.aMensajeUiChat(): String {
    return when (this) {
        is FirebaseNetworkException ->
            "No hay conexion para cargar el chat en este momento."
        is FirebaseFirestoreException -> when (code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Firestore ha rechazado el acceso al chat. Revisa las reglas de seguridad."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "El servicio de chat no esta disponible temporalmente."
            else -> message ?: "No se pudo completar la operacion de chat."
        }
        else -> message ?: "Ha ocurrido un error al abrir el chat."
    }
}
