package com.example.proyectofinalgrado.ui.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.proyectofinalgrado.data.repository.auth.EstadoSesion
import com.example.proyectofinalgrado.data.repository.auth.RepositorioAuthFirebase
import com.example.proyectofinalgrado.data.repository.auth.RepositorioPerfilFirebase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Modo del formulario de acceso: entrar o crear cuenta. */
enum class AuthMode {
    LOGIN,
    REGISTER
}

/** Etapas globales por las que pasa la app antes de mostrar el contenido. */
sealed interface AppAuthStage {
    data object Loading : AppAuthStage
    data object NeedsAuth : AppAuthStage
    data class Ready(val session: EstadoSesion.Autenticado) : AppAuthStage
}

/** Estado de la pantalla de autenticacion. */
data class AuthUiState(
    val stage: AppAuthStage = AppAuthStage.Loading,
    val mode: AuthMode = AuthMode.LOGIN,
    val isSubmitting: Boolean = false,
    val message: String? = null
)

/**
 * Coordina login, registro y cierre de sesion.
 *
 * Tambien prepara el perfil inicial en Firebase/Room para que el resto de la
 * app siempre arranque con los datos sociales minimos disponibles.
 */
class AuthViewModel(
    private val repositorioAuth: RepositorioAuthFirebase,
    private val repositorioPerfilFirebase: RepositorioPerfilFirebase
) : ViewModel() {

    private val _estadoUi = MutableStateFlow(AuthUiState())
    val estadoUi: StateFlow<AuthUiState> = _estadoUi.asStateFlow()

    init {
        observarSesion()
    }

    private fun observarSesion() {
        viewModelScope.launch {
            repositorioAuth.observarSesion().collect { sesion ->
                when (sesion) {
                    EstadoSesion.Cargando -> {
                        _estadoUi.update { it.copy(stage = AppAuthStage.Loading) }
                    }
                    EstadoSesion.NoAutenticado -> {
                        _estadoUi.update {
                            it.copy(
                                stage = AppAuthStage.NeedsAuth,
                                isSubmitting = false
                            )
                        }
                    }
                    is EstadoSesion.Autenticado -> {
                        _estadoUi.update { it.copy(stage = AppAuthStage.Loading) }
                        // Al autenticarse, la app garantiza que exista un perfil
                        // remoto y sincroniza una copia local antes de continuar.
                        val resultado = runCatching {
                            repositorioPerfilFirebase.crearPerfilAutomaticoSiNoExiste(
                                uid = sesion.uid,
                                email = sesion.email,
                                displayName = sesion.displayName,
                                photoUrl = sesion.photoUrl
                            )
                            repositorioPerfilFirebase.sincronizarPerfilLocal(sesion.uid)
                        }
                        if (resultado.isSuccess) {
                            _estadoUi.update {
                                it.copy(
                                    stage = AppAuthStage.Ready(sesion),
                                    isSubmitting = false,
                                    message = null
                                )
                            }
                        } else {
                            _estadoUi.update {
                                it.copy(
                                    stage = AppAuthStage.NeedsAuth,
                                    isSubmitting = false,
                                    message = resultado.exceptionOrNull()?.message
                                        ?: "No se pudo preparar tu perfil inicial."
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun setMode(mode: AuthMode) {
        _estadoUi.update { it.copy(mode = mode, message = null) }
    }

    fun loginWithEmail(email: String, password: String) {
        enviarOperacion {
            repositorioAuth.iniciarSesionConEmail(email, password)
        }
    }

    fun registerWithEmail(email: String, password: String) {
        enviarOperacion {
            repositorioAuth.registrarConEmail(email, password)
        }
    }

    fun loginWithGoogle(context: Context) {
        enviarOperacion {
            repositorioAuth.iniciarSesionConGoogle(context)
        }
    }

    fun signOut(context: Context) {
        enviarOperacion {
            repositorioAuth.cerrarSesion(context)
        }
    }

    fun clearMessage() {
        _estadoUi.update { it.copy(message = null) }
    }

    /**
     * Envoltorio comun para operaciones de auth con un mismo tratamiento de
     * carga y mensajes para la UI.
     */
    private fun enviarOperacion(block: suspend () -> Unit) {
        viewModelScope.launch {
            _estadoUi.update {
                it.copy(isSubmitting = true, message = null)
            }
            runCatching { block() }
                .onFailure { error ->
                    _estadoUi.update {
                        it.copy(
                            isSubmitting = false,
                            message = error.message ?: "No se pudo completar la operacion."
                        )
                    }
                }
                .onSuccess {
                    _estadoUi.update {
                        it.copy(
                            isSubmitting = false,
                            message = "Operacion completada correctamente."
                        )
                    }
                }
        }
    }

    companion object {
        fun factory(
            repositorioAuth: RepositorioAuthFirebase,
            repositorioPerfilFirebase: RepositorioPerfilFirebase
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AuthViewModel(repositorioAuth, repositorioPerfilFirebase) as T
                }
            }
        }
    }
}
