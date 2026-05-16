package com.example.proyectofinalgrado.ui.social

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyectofinalgrado.di.ContenedorApp
import com.example.proyectofinalgrado.data.local.room.entity.EntidadUsuario
import com.example.proyectofinalgrado.data.repository.social.SolicitudAmistadPendiente
import com.example.proyectofinalgrado.ui.components.EmptyStatePanel
import com.example.proyectofinalgrado.ui.components.GameTrackCard
import com.example.proyectofinalgrado.ui.components.ProfileHeader
import com.example.proyectofinalgrado.ui.components.StatusBadge
import com.example.proyectofinalgrado.ui.theme.NeonCyan
import com.example.proyectofinalgrado.ui.theme.NeonGreen
import com.example.proyectofinalgrado.ui.theme.NeonViolet

/** Pantalla resumen de la red social: solicitudes, amigos y acceso a perfiles. */
@Composable
fun SocialScreen(
    contenedorApp: ContenedorApp,
    onOpenAddFriend: () -> Unit,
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

    LaunchedEffect(Unit) {
        viewModel.cargarPerfil(contenedorApp.currentUserId)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ProfileHeader(
                title = "Social Hub",
                subtitle = "Gestiona tus amistades, responde solicitudes y entra al perfil de cada amigo para seguir la conversacion."
            )
        }

        item {
            SearchFriendsSection(onOpenAddFriend = onOpenAddFriend)
        }

        item {
            estado.mensaje?.let {
                StatusBadge(text = it, accent = NeonCyan)
            }
        }

        item {
            SolicitudesAmistadSection(
                solicitudes = estado.solicitudesPendientes,
                onAccept = viewModel::aceptarSolicitud,
                onReject = viewModel::rechazarSolicitud
            )
        }

        item {
            SocialSectionTitle(
                title = "Tu red de amigos",
                subtitle = "Desde aqui puedes abrir perfiles y seguir hablando con tu red."
            )
        }

        if (estado.amigos.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = "Todavia no tienes amigos",
                    body = "Busca a alguien por codigo y, cuando acepte tu solicitud, aparecera aqui como parte de tu red."
                )
            }
        } else {
            items(estado.amigos, key = { it.userId }) { amigo ->
                FriendCard(
                    amigo = amigo,
                    onOpenFriendProfile = onOpenFriendProfile
                )
            }
        }
    }
}

/** Bloque de entrada para iniciar la busqueda de amigos por codigo. */
@Composable
private fun SearchFriendsSection(onOpenAddFriend: () -> Unit) {
    GameTrackCard(accent = NeonViolet) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SocialSectionTitle(
                title = "Buscar amigo por codigo",
                subtitle = "Encuentra a otra persona con su codigo y enviale una solicitud de amistad."
            )
            Button(onClick = onOpenAddFriend, modifier = Modifier.fillMaxWidth()) {
                Text("Buscar amigo por codigo")
            }
        }
    }
}

/** Lista de solicitudes pendientes con acciones rapidas de aceptar o rechazar. */
@Composable
private fun SolicitudesAmistadSection(
    solicitudes: List<SolicitudAmistadPendiente>,
    onAccept: (String) -> Unit,
    onReject: (String) -> Unit
) {
    GameTrackCard(accent = NeonCyan) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SocialSectionTitle(
                title = "Solicitudes de amistad",
                subtitle = "Acepta o rechaza las invitaciones que te han llegado."
            )

            if (solicitudes.isEmpty()) {
                EmptyStatePanel(
                    title = "No tienes solicitudes pendientes",
                    body = "Cuando alguien te agregue por codigo, su solicitud aparecera aqui."
                )
            } else {
                solicitudes.forEach { solicitud ->
                    GameTrackCard(accent = NeonViolet) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                solicitud.usuario.displayName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text("@${solicitud.usuario.username}")
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onAccept(solicitud.usuario.userId) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Aceptar")
                                }
                                Button(
                                    onClick = { onReject(solicitud.usuario.userId) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Rechazar")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Tarjeta compacta de un amigo dentro de la red actual. */
@Composable
private fun FriendCard(
    amigo: EntidadUsuario,
    onOpenFriendProfile: (String) -> Unit
) {
    GameTrackCard(accent = NeonGreen) {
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
                Text("Abrir perfil del amigo")
            }
        }
    }
}

/** Titulo reutilizable para secciones de la zona social. */
@Composable
private fun SocialSectionTitle(
    title: String,
    subtitle: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
