package com.example.proyectofinalgrado.ui.social

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyectofinalgrado.data.local.room.entity.EntidadUsuario
import com.example.proyectofinalgrado.data.local.room.entity.EntidadVideojuego
import com.example.proyectofinalgrado.di.ContenedorApp
import com.example.proyectofinalgrado.ui.components.EmptyStatePanel
import com.example.proyectofinalgrado.ui.components.GameTrackCard
import com.example.proyectofinalgrado.ui.components.ProfileHeader
import com.example.proyectofinalgrado.ui.components.StatChip
import com.example.proyectofinalgrado.ui.components.StatusBadge
import com.example.proyectofinalgrado.ui.social.components.FriendProfileLibraryCompactCard
import com.example.proyectofinalgrado.ui.theme.NeonAmber
import com.example.proyectofinalgrado.ui.theme.NeonCyan
import com.example.proyectofinalgrado.ui.theme.NeonGreen
import com.example.proyectofinalgrado.ui.theme.NeonViolet
import com.example.proyectofinalgrado.ui.theme.Surface900
import com.example.proyectofinalgrado.ui.theme.TextPrimary
import com.example.proyectofinalgrado.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

/** Pantalla del perfil propio, con edicion, red social y acceso al codigo amigo. */
@Composable
fun MiPerfilScreen(
    contenedorApp: ContenedorApp,
    onSignOut: () -> Unit,
    onOpenFriendProfile: (String) -> Unit
) {
    val viewModel: PerfilViewModel = viewModel(
        factory = PerfilViewModel.factory(
            repositorioPerfiles = contenedorApp.repositorioPerfiles,
            repositorioPerfilFirebase = contenedorApp.repositorioPerfilFirebase,
            repositorioVideojuegos = contenedorApp.repositorioVideojuegos,
            currentUserId = contenedorApp.currentUserId
        )
    )
    val estado by viewModel.estadoUi.collectAsStateWithLifecycle()
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    var mostrarDialogoCerrarSesion by remember { mutableStateOf(false) }
    var codigoCopiado by remember { mutableStateOf(false) }
    val perfil = estado.perfil

    LaunchedEffect(Unit) {
        viewModel.cargarPerfil()
    }

    LaunchedEffect(estado.mensaje) {
        if (estado.mensaje == "Perfil actualizado correctamente.") {
            Toast.makeText(
                context,
                "Cambios en el perfil realizados correctamente",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LaunchedEffect(codigoCopiado, perfil?.usuario?.friendCode) {
        if (codigoCopiado) {
            delay(1600)
            codigoCopiado = false
        }
    }

    if (mostrarDialogoCerrarSesion) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoCerrarSesion = false },
            title = { Text("Cerrar sesion") },
            text = { Text("¿Seguro que quieres cerrar sesion en GameTrack Social?") },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarDialogoCerrarSesion = false
                        onSignOut()
                    }
                ) {
                    Text("Cerrar sesion")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoCerrarSesion = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    var displayName by remember(perfil?.usuario?.userId, perfil?.usuario?.displayName) {
        mutableStateOf(perfil?.usuario?.displayName.orEmpty())
    }
    var bio by remember(perfil?.usuario?.userId, perfil?.usuario?.bio) {
        mutableStateOf(perfil?.usuario?.bio.orEmpty())
    }
    var city by remember(perfil?.usuario?.userId, perfil?.usuario?.city) {
        mutableStateOf(perfil?.usuario?.city.orEmpty())
    }
    var country by remember(perfil?.usuario?.userId, perfil?.usuario?.country) {
        mutableStateOf(perfil?.usuario?.country.orEmpty())
    }

    // Los campos del formulario se recrean cuando cambia el perfil cargado para
    // evitar mezclar texto viejo con datos de otro usuario o una nueva recarga.
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (perfil != null) {
                    VisualProfileHero(
                        usuario = perfil.usuario,
                        onCopyFriendCode = {
                            clipboardManager.setText(AnnotatedString(perfil.usuario.friendCode))
                            codigoCopiado = true
                            viewModel.limpiarMensaje()
                        },
                        onSignOut = { mostrarDialogoCerrarSesion = true },
                        codigoCopiado = codigoCopiado
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatChip("Juegos", perfil.videojuegos.size.toString(), NeonCyan)
                        StatChip("Amigos", estado.amigos.size.toString(), NeonGreen)
                    }

                    GameTrackCard {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Editar perfil", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Nombre visible") }
                            )
                            OutlinedTextField(
                                value = bio,
                                onValueChange = { bio = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Bio") }
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = city,
                                    onValueChange = { city = it },
                                    modifier = Modifier.weight(1f),
                                    label = { Text("Ciudad") }
                                )
                                OutlinedTextField(
                                    value = country,
                                    onValueChange = { country = it },
                                    modifier = Modifier.weight(1f),
                                    label = { Text("Pais") }
                                )
                            }
                            Button(
                                onClick = { viewModel.actualizarPerfil(displayName, bio, city, country) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Guardar cambios")
                            }
                        }
                    }
                } else if (estado.isLoading) {
                    EmptyStatePanel("Cargando perfil", "Estamos preparando tu zona social.")
                }

                estado.mensaje?.let {
                    StatusBadge(text = it, accent = NeonCyan)
                }
            }
        }

        item {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Mi red", style = MaterialTheme.typography.titleLarge)
                if (estado.amigos.isEmpty()) {
                    EmptyStatePanel(
                        title = "Aun sin amigos",
                        body = "Usa el codigo de amigo para empezar a conectar con otros jugadores."
                    )
                } else {
                    estado.amigos.forEach { amigo ->
                        GameTrackCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(amigo.displayName, style = MaterialTheme.typography.titleMedium)
                                Text("@${amigo.username}")
                                StatusBadge(text = amigo.friendCode, accent = NeonGreen)
                                Button(
                                    onClick = { onOpenFriendProfile(amigo.userId) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Ver biblioteca publica")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Cabecera visual del perfil propio con accesos rapidos. */
@Composable
private fun VisualProfileHero(
    usuario: EntidadUsuario,
    onCopyFriendCode: () -> Unit,
    onSignOut: () -> Unit,
    codigoCopiado: Boolean
) {
    GameTrackCard(accent = NeonViolet) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            NeonViolet.copy(alpha = 0.20f),
                            NeonCyan.copy(alpha = 0.14f),
                            Surface900
                        )
                    )
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        NeonViolet.copy(alpha = 0.85f),
                                        NeonCyan.copy(alpha = 0.85f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = usuario.displayName.take(1).uppercase(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = usuario.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "@${usuario.username}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = usuario.bio?.takeIf { it.isNotBlank() }
                                ?: "Tu espacio personal dentro de GameTrack Social.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatusBadge(text = usuario.friendCode, accent = NeonViolet)
                val ubicacion = listOf(usuario.city, usuario.country)
                    .filterNot { it.isNullOrBlank() }
                    .joinToString(", ")
                if (ubicacion.isNotBlank()) {
                    StatusBadge(text = ubicacion, accent = NeonCyan)
                }
            }

            Button(
                onClick = onCopyFriendCode,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (codigoCopiado) "Codigo copiado" else "Copiar codigo")
            }

            Button(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
            ) {
                Text("Cerrar sesion")
            }
        }
    }
}

/** Pantalla publica del perfil de otro usuario con su biblioteca visible. */
@Composable
fun PerfilUsuarioScreen(
    contenedorApp: ContenedorApp,
    userId: String,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit
) {
    val viewModel: PerfilViewModel = viewModel(
        factory = PerfilViewModel.factory(
            repositorioPerfiles = contenedorApp.repositorioPerfiles,
            repositorioPerfilFirebase = contenedorApp.repositorioPerfilFirebase,
            repositorioVideojuegos = contenedorApp.repositorioVideojuegos,
            currentUserId = contenedorApp.currentUserId
        )
    )
    val estado by viewModel.estadoUi.collectAsStateWithLifecycle()

    LaunchedEffect(userId) {
        viewModel.cargarPerfil(userId)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val perfil = estado.perfil
                if (perfil != null) {
                    FriendProfileHero(
                        usuario = perfil.usuario,
                        onBack = onBack,
                        onOpenChat = { onOpenChat(perfil.usuario.userId) }
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatChip("Juegos", perfil.videojuegos.size.toString(), NeonCyan)
                    }
                    Text("Biblioteca publica", style = MaterialTheme.typography.titleLarge)
                } else if (estado.isLoading) {
                    EmptyStatePanel("Cargando perfil", "Recuperando identidad y biblioteca del usuario.")
                } else {
                    EmptyStatePanel("Perfil no encontrado", "No hemos podido cargar la informacion solicitada.")
                }
            }
        }

        if (estado.perfil != null && estado.perfil?.videojuegos.isNullOrEmpty()) {
            item {
                EmptyStatePanel(
                    title = "Biblioteca vacia",
                    body = "Este jugador aun no tiene videojuegos visibles en su biblioteca publica.",
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        } else if (estado.perfil != null) {
            item {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    estado.perfil?.videojuegos.orEmpty().forEach { videojuego ->
                        VideojuegoPerfilCard(
                            videojuego = videojuego,
                            modifier = Modifier.width(168.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Cabecera del perfil ajeno con accion directa al chat privado. */
@Composable
private fun FriendProfileHero(
    usuario: EntidadUsuario,
    onBack: () -> Unit,
    onOpenChat: () -> Unit
) {
    GameTrackCard(accent = NeonViolet) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            NeonViolet.copy(alpha = 0.16f),
                            NeonCyan.copy(alpha = 0.10f),
                            Surface900
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver"
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = usuario.displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = usuario.bio ?: "Perfil publico del jugador.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatusBadge(text = usuario.friendCode, accent = NeonViolet)
                StatusBadge(text = "@${usuario.username}", accent = NeonCyan)
                val ubicacion = listOf(usuario.city, usuario.country)
                    .filterNot { it.isNullOrBlank() }
                    .joinToString(", ")
                if (ubicacion.isNotBlank()) {
                    StatusBadge(text = ubicacion, accent = NeonGreen)
                }
            }

            Button(
                onClick = onOpenChat,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Abrir chat")
            }
        }
    }
}

/** Pantalla para buscar y enviar solicitudes usando el codigo de amigo. */
@Composable
fun AgregarAmigoScreen(
    contenedorApp: ContenedorApp,
    onBack: () -> Unit
) {
    val viewModel: AgregarAmigoViewModel = viewModel(
        factory = AgregarAmigoViewModel.factory(
            repositorioPerfiles = contenedorApp.repositorioPerfiles,
            repositorioPerfilFirebase = contenedorApp.repositorioPerfilFirebase,
            currentUserId = contenedorApp.currentUserId
        )
    )
    val estado by viewModel.estadoUi.collectAsStateWithLifecycle()
    var codigo by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Volver"
                )
            }
            ProfileHeader(
                title = "Agregar amigo",
                subtitle = "Introduce un codigo de amigo y conecta perfiles con acceso inmediato a su biblioteca.",
                modifier = Modifier.weight(1f)
            )
        }

        GameTrackCard {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = codigo,
                    onValueChange = { codigo = it.uppercase() },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Codigo de amigo") }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.buscarPorCodigo(codigo) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Buscar")
                    }
                    Button(
                        onClick = { viewModel.agregarAmigo(codigo) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Agregar")
                    }
                }
            }
        }

        estado.usuarioEncontrado?.let { usuario ->
            GameTrackCard(accent = NeonGreen) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(usuario.displayName, style = MaterialTheme.typography.titleLarge)
                    Text("@${usuario.username}")
                    StatusBadge(text = usuario.friendCode, accent = NeonGreen)
                    Text(usuario.bio ?: "Sin bio disponible.")
                }
            }
        }

        estado.amigoAgregado?.let { amigo ->
            StatusBadge(text = "${amigo.displayName} se ha agregado a tu red.", accent = NeonGreen)
        }

        estado.mensaje?.let { mensaje ->
            StatusBadge(text = mensaje, accent = if (estado.amigoAgregado != null) NeonGreen else NeonAmber)
        }

        if (estado.isLoading) {
            EmptyStatePanel(
                title = "Procesando solicitud",
                body = "Estamos validando el codigo y comprobando que no exista una relacion duplicada."
            )
        }
    }
}

/** Envoltura visual de cada juego de la biblioteca publica de un amigo. */
@Composable
private fun VideojuegoPerfilCard(
    videojuego: EntidadVideojuego,
    modifier: Modifier = Modifier
) {
    FriendProfileLibraryCompactCard(
        videojuego = videojuego,
        modifier = modifier.fillMaxWidth()
    )
}

/** Formato auxiliar usado en algunos mensajes ligados al perfil social. */
private fun Long.aTextoFechaPerfil(): String {
    return SimpleDateFormat("dd/MM · HH:mm", Locale.forLanguageTag("es-ES")).format(Date(this))
}
