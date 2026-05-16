package com.example.proyectofinalgrado.ui.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.proyectofinalgrado.data.local.room.entity.EntidadUsuario
import com.example.proyectofinalgrado.data.repository.RepositorioVideojuegos
import com.example.proyectofinalgrado.data.repository.auth.RepositorioPerfilFirebase
import com.example.proyectofinalgrado.data.repository.social.DatosEdicionPerfil
import com.example.proyectofinalgrado.data.repository.social.PerfilConBiblioteca
import com.example.proyectofinalgrado.data.repository.social.RepositorioPerfiles
import com.example.proyectofinalgrado.data.repository.social.SolicitudAmistadPendiente
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Estado del perfil propio o ajeno mostrado en la zona social. */
data class EstadoUiPerfil(
    val isLoading: Boolean = true,
    val perfil: PerfilConBiblioteca? = null,
    val friendCodeVisible: String? = null,
    val amigos: List<EntidadUsuario> = emptyList(),
    val solicitudesPendientes: List<SolicitudAmistadPendiente> = emptyList(),
    val mensaje: String? = null
)

/**
 * Coordina carga de perfil, biblioteca social, amistades y edicion del perfil
 * del usuario actual.
 */
class PerfilViewModel(
    private val repositorioPerfiles: RepositorioPerfiles,
    private val repositorioPerfilFirebase: RepositorioPerfilFirebase,
    private val repositorioVideojuegos: RepositorioVideojuegos,
    private val currentUserId: String
) : ViewModel() {

    private val _estadoUi = MutableStateFlow(EstadoUiPerfil())
    val estadoUi: StateFlow<EstadoUiPerfil> = _estadoUi.asStateFlow()
    private var perfilJob: Job? = null

    fun cargarPerfil(userId: String = currentUserId) {
        perfilJob?.cancel()
        perfilJob = viewModelScope.launch {
            _estadoUi.value = _estadoUi.value.copy(isLoading = true, mensaje = null)
            runCatching {
                // Antes de observar Room, se intenta refrescar desde remoto para
                // que la pantalla trabaje con el perfil y biblioteca mas recientes.
                repositorioPerfilFirebase.sincronizarPerfilLocal(userId)
                repositorioVideojuegos.sincronizarBibliotecaConRemoto(
                    ownerUserId = userId,
                    uploadLocal = userId == currentUserId
                )
                if (userId != currentUserId) {
                    repositorioPerfiles.obtenerPerfilUsuario(userId)
                }
            }
            repositorioPerfiles.observarPerfilConBiblioteca(userId).collect { perfil ->
                _estadoUi.value = EstadoUiPerfil(
                    isLoading = false,
                    perfil = perfil,
                    friendCodeVisible = perfil?.usuario?.friendCode,
                    amigos = if (userId == currentUserId) {
                        repositorioPerfiles.obtenerAmigosDeUsuario(currentUserId)
                    } else {
                        emptyList()
                    },
                    solicitudesPendientes = if (userId == currentUserId) {
                        repositorioPerfiles.obtenerSolicitudesPendientesRecibidas(currentUserId)
                    } else {
                        emptyList()
                    }
                )
            }
        }
    }

    fun aceptarSolicitud(friendUserId: String) {
        viewModelScope.launch {
            runCatching {
                repositorioPerfiles.aceptarSolicitudAmistad(currentUserId, friendUserId)
            }.onSuccess {
                _estadoUi.value = _estadoUi.value.copy(
                    mensaje = "Solicitud aceptada. Ya sois amigos."
                )
                cargarPerfil()
            }.onFailure { error ->
                _estadoUi.value = _estadoUi.value.copy(
                    mensaje = error.message ?: "No se pudo aceptar la solicitud."
                )
            }
        }
    }

    fun rechazarSolicitud(friendUserId: String) {
        viewModelScope.launch {
            runCatching {
                repositorioPerfiles.rechazarSolicitudAmistad(currentUserId, friendUserId)
            }.onSuccess {
                _estadoUi.value = _estadoUi.value.copy(
                    mensaje = "Solicitud rechazada."
                )
                cargarPerfil()
            }.onFailure { error ->
                _estadoUi.value = _estadoUi.value.copy(
                    mensaje = error.message ?: "No se pudo rechazar la solicitud."
                )
            }
        }
    }

    fun actualizarPerfil(
        displayName: String,
        bio: String,
        city: String,
        country: String
    ) {
        val displayNameLimpio = displayName.trim()
        val bioLimpia = bio.trim().takeIf { it.isNotBlank() }
        val cityLimpia = city.trim().takeIf { it.isNotBlank() }
        val countryLimpio = country.trim().takeIf { it.isNotBlank() }
        val perfilAnterior = _estadoUi.value.perfil

        // Actualizacion optimista: la UI refleja el cambio al instante y solo
        // revierte si la escritura remota falla.
        _estadoUi.value = _estadoUi.value.copy(
            perfil = perfilAnterior?.copy(
                usuario = perfilAnterior.usuario.copy(
                    displayName = displayNameLimpio,
                    bio = bioLimpia,
                    city = cityLimpia,
                    country = countryLimpio
                )
            ),
            friendCodeVisible = perfilAnterior?.usuario?.friendCode,
            mensaje = null
        )

        viewModelScope.launch {
            runCatching {
                repositorioPerfilFirebase.actualizarPerfil(
                    uid = currentUserId,
                    datos = DatosEdicionPerfil(
                        displayName = displayNameLimpio,
                        bio = bioLimpia,
                        city = cityLimpia,
                        country = countryLimpio
                    )
                )
            }.onFailure { error ->
                _estadoUi.value = _estadoUi.value.copy(
                    perfil = perfilAnterior,
                    friendCodeVisible = perfilAnterior?.usuario?.friendCode,
                    mensaje = error.message ?: "No se pudo actualizar el perfil."
                )
            }.onSuccess {
                _estadoUi.value = _estadoUi.value.copy(
                    mensaje = "Perfil actualizado correctamente."
                )
            }
        }
    }

    fun regenerarCodigoAmigo() {
        val perfilAnterior = _estadoUi.value.perfil
        viewModelScope.launch {
            runCatching {
                repositorioPerfilFirebase.regenerarCodigoAmigo(currentUserId)
            }.onFailure { error ->
                _estadoUi.value = _estadoUi.value.copy(
                    perfil = perfilAnterior,
                    friendCodeVisible = perfilAnterior?.usuario?.friendCode,
                    mensaje = error.message ?: "No se pudo regenerar el codigo."
                )
            }.onSuccess { nuevoCodigo ->
                _estadoUi.value = _estadoUi.value.copy(
                    perfil = _estadoUi.value.perfil?.let { perfilActual ->
                        perfilActual.copy(
                            usuario = perfilActual.usuario.copy(friendCode = nuevoCodigo)
                        )
                    },
                    friendCodeVisible = nuevoCodigo,
                    mensaje = "Codigo de amigo regenerado."
                )
            }
        }
    }

    fun limpiarMensaje() {
        _estadoUi.value = _estadoUi.value.copy(mensaje = null)
    }

    companion object {
        fun factory(
            repositorioPerfiles: RepositorioPerfiles,
            repositorioPerfilFirebase: RepositorioPerfilFirebase,
            repositorioVideojuegos: RepositorioVideojuegos,
            currentUserId: String
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return PerfilViewModel(
                        repositorioPerfiles,
                        repositorioPerfilFirebase,
                        repositorioVideojuegos,
                        currentUserId
                    ) as T
                }
            }
        }
    }
}
