package com.example.proyectofinalgrado.ui.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.proyectofinalgrado.data.local.room.entity.EntidadUsuario
import com.example.proyectofinalgrado.data.repository.auth.RepositorioPerfilFirebase
import com.example.proyectofinalgrado.data.repository.social.RepositorioPerfiles
import com.example.proyectofinalgrado.data.repository.social.ResultadoAgregarAmigo
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Estado de la pantalla de busqueda y alta por codigo de amigo. */
data class EstadoUiAgregarAmigo(
    val isLoading: Boolean = false,
    val usuarioEncontrado: EntidadUsuario? = null,
    val mensaje: String? = null,
    val amigoAgregado: EntidadUsuario? = null
)

/** Resuelve busquedas y solicitudes de amistad a partir del codigo publico. */
class AgregarAmigoViewModel(
    private val repositorioPerfiles: RepositorioPerfiles,
    private val repositorioPerfilFirebase: RepositorioPerfilFirebase,
    private val currentUserId: String
) : ViewModel() {

    private val _estadoUi = MutableStateFlow(EstadoUiAgregarAmigo())
    val estadoUi: StateFlow<EstadoUiAgregarAmigo> = _estadoUi.asStateFlow()

    fun buscarPorCodigo(codigo: String) {
        viewModelScope.launch {
            if (codigo.isBlank()) {
                _estadoUi.value = EstadoUiAgregarAmigo(mensaje = "Introduce un codigo de amigo valido.")
                return@launch
            }
            _estadoUi.value = EstadoUiAgregarAmigo(isLoading = true)
            runCatching {
                // Primero se prueba con el perfil remoto "completo" y luego con
                // el repositorio social, que tambien puede tirar de Room.
                repositorioPerfilFirebase.buscarUsuarioPorCodigo(codigo)?.aEntidadUsuario()
                    ?: repositorioPerfiles.buscarUsuarioPorCodigo(codigo)
            }.onSuccess { usuario ->
                _estadoUi.value = if (usuario != null) {
                    EstadoUiAgregarAmigo(usuarioEncontrado = usuario)
                } else {
                    EstadoUiAgregarAmigo(mensaje = "No existe ningun usuario con ese codigo.")
                }
            }.onFailure { error ->
                _estadoUi.value = EstadoUiAgregarAmigo(
                    mensaje = error.aMensajeUiAgregarAmigo()
                )
            }
        }
    }

    fun agregarAmigo(codigo: String) {
        viewModelScope.launch {
            if (codigo.isBlank()) {
                _estadoUi.value = EstadoUiAgregarAmigo(mensaje = "Introduce un codigo antes de agregar.")
                return@launch
            }
            _estadoUi.value = _estadoUi.value.copy(isLoading = true, mensaje = null)
            runCatching {
                repositorioPerfiles.agregarAmigoPorCodigo(currentUserId, codigo)
            }.onSuccess { resultado ->
                _estadoUi.value = when (resultado) {
                    is ResultadoAgregarAmigo.Exito -> {
                        EstadoUiAgregarAmigo(
                            amigoAgregado = resultado.usuarioAgregado,
                            mensaje = if (resultado.solicitudCreada) {
                                "Solicitud de amistad enviada correctamente."
                            } else {
                                "Amigo agregado correctamente."
                            }
                        )
                    }

                    is ResultadoAgregarAmigo.Error -> {
                        EstadoUiAgregarAmigo(mensaje = resultado.mensaje)
                    }
                }
            }.onFailure { error ->
                _estadoUi.value = EstadoUiAgregarAmigo(
                    mensaje = error.aMensajeUiAgregarAmigo()
                )
            }
        }
    }

    fun limpiarEstado() {
        _estadoUi.value = EstadoUiAgregarAmigo()
    }

    companion object {
        fun factory(
            repositorioPerfiles: RepositorioPerfiles,
            repositorioPerfilFirebase: RepositorioPerfilFirebase,
            currentUserId: String
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AgregarAmigoViewModel(
                        repositorioPerfiles,
                        repositorioPerfilFirebase,
                        currentUserId
                    ) as T
                }
            }
        }
    }
}

/** Traduce errores tecnicos de la capa social a mensajes pensados para la UI. */
private fun Throwable.aMensajeUiAgregarAmigo(): String {
    return when (this) {
        is FirebaseNetworkException -> "No hay conexion para procesar la solicitud de amistad."
        is FirebaseFirestoreException -> when (code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Firestore ha rechazado la operacion. Revisa las reglas de seguridad."
            FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
                "Firestore necesita configuracion adicional para completar esta operacion."
            else -> message ?: "No se pudo completar la operacion social en Firebase."
        }
        else -> message ?: "Ha ocurrido un error al procesar la solicitud de amistad."
    }
}
