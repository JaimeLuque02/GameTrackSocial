package com.example.proyectofinalgrado.ui.auth

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyectofinalgrado.di.ContenedorApp
import com.example.proyectofinalgrado.ui.components.EmptyStatePanel
import com.example.proyectofinalgrado.ui.components.GameTrackCard
import com.example.proyectofinalgrado.ui.components.ProfileHeader
import com.example.proyectofinalgrado.ui.components.StatusBadge
import com.example.proyectofinalgrado.ui.theme.NeonAmber
import com.example.proyectofinalgrado.ui.theme.NeonCyan
import com.example.proyectofinalgrado.ui.theme.NeonGreen
import com.example.proyectofinalgrado.ui.theme.NeonViolet

/**
 * Decide si mostrar carga, acceso o la app completa segun el estado expuesto
 * por [AuthViewModel].
 */
@Composable
fun AuthRootScreen(
    contenedorApp: ContenedorApp,
    onSignedOutAndReady: @Composable (AuthViewModel, Context) -> Unit
) {
    val context = LocalContext.current
    val viewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.factory(
            repositorioAuth = contenedorApp.repositorioAuth,
            repositorioPerfilFirebase = contenedorApp.repositorioPerfilFirebase
        )
    )
    val estado by viewModel.estadoUi.collectAsStateWithLifecycle()

    when (estado.stage) {
        AppAuthStage.Loading -> AuthLoadingScreen()
        AppAuthStage.NeedsAuth -> AuthGateScreen(
            estado = estado,
            onSetMode = viewModel::setMode,
            onLogin = viewModel::loginWithEmail,
            onRegister = viewModel::registerWithEmail,
            onGoogle = { viewModel.loginWithGoogle(context) },
            onClearMessage = viewModel::clearMessage
        )
        is AppAuthStage.Ready -> onSignedOutAndReady(viewModel, context)
    }
}

/** Pantalla simple mientras Firebase resuelve la sesion actual. */
@Composable
private fun AuthLoadingScreen() {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.Center
    ) {
        GameTrackCard(accent = NeonCyan) {
            Row(
                modifier = Modifier.padding(20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator()
                Text("Preparando tu sesion y sincronizando GameTrack Social.")
            }
        }
    }
}

/** Pantalla de entrada con login por email o Google. */
@Composable
private fun AuthGateScreen(
    estado: AuthUiState,
    onSetMode: (AuthMode) -> Unit,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String) -> Unit,
    onGoogle: () -> Unit,
    onClearMessage: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(28.dp))

        ProfileHeader(
            title = "Acceso a GameTrack Social",
            subtitle = "Entra con email o Google y recupera tu biblioteca, perfil y sesion real."
        )

        GameTrackCard(accent = NeonViolet) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onSetMode(AuthMode.LOGIN); onClearMessage() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Login")
                    }
                    Button(
                        onClick = { onSetMode(AuthMode.REGISTER); onClearMessage() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Registro")
                    }
                }
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Email") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Contrasena") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation()
                )
                Button(
                    onClick = {
                        // El formulario reutiliza la misma UI y solo cambia la
                        // accion final segun el modo activo.
                        if (estado.mode == AuthMode.LOGIN) onLogin(email, password) else onRegister(email, password)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (estado.mode == AuthMode.LOGIN) "Iniciar sesion" else "Crear cuenta")
                }
                Button(
                    onClick = onGoogle,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Continuar con Google")
                }
            }
        }

        if (estado.isSubmitting) {
            EmptyStatePanel(
                title = "Procesando acceso",
                body = "Estamos autenticando tu cuenta en Firebase."
            )
        }

        estado.message?.let {
            StatusBadge(
                text = it,
                accent = if (it.contains("correctamente", ignoreCase = true)) NeonGreen else NeonAmber
            )
        }
    }
}
