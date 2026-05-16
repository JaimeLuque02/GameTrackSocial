package com.example.proyectofinalgrado.ui.messages

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyectofinalgrado.data.repository.chat.ResumenConversacionChat
import com.example.proyectofinalgrado.di.ContenedorApp
import com.example.proyectofinalgrado.ui.components.EmptyStatePanel
import com.example.proyectofinalgrado.ui.components.GameTrackCard
import com.example.proyectofinalgrado.ui.components.ProfileHeader
import com.example.proyectofinalgrado.ui.components.StatusBadge
import com.example.proyectofinalgrado.ui.theme.NeonAmber
import com.example.proyectofinalgrado.ui.theme.NeonCyan
import com.example.proyectofinalgrado.ui.theme.TextPrimary
import com.example.proyectofinalgrado.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Pantalla que resume las conversaciones activas del usuario. */
@Composable
fun MessagesScreen(
    contenedorApp: ContenedorApp,
    onOpenChat: (String) -> Unit
) {
    val viewModel: MessagesViewModel = viewModel(
        factory = MessagesViewModel.factory(
            repositorioChat = contenedorApp.repositorioChat,
            currentUserId = contenedorApp.currentUserId
        )
    )
    val estadoUi = viewModel.estadoUi.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.cargarConversaciones()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ProfileHeader(
            title = "Mensajes",
            subtitle = "Tus conversaciones directas con amigos viven aqui."
        )

        estadoUi.value.mensajeError?.let {
            StatusBadge(text = it, accent = NeonAmber)
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            when {
                estadoUi.value.isLoading -> {
                    CircularProgressIndicator(color = NeonCyan)
                }

                estadoUi.value.conversaciones.isEmpty() -> {
                    EmptyStatePanel(
                        title = "Todavia no tienes conversaciones",
                        body = "Cuando hables con un amigo, su chat aparecera aqui para retomarlo mas tarde."
                    )
                }

                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(
                            items = estadoUi.value.conversaciones,
                            key = { it.conversationId }
                        ) { conversacion ->
                            ConversationSummaryCard(
                                conversacion = conversacion,
                                onClick = { onOpenChat(conversacion.friendUserId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Tarjeta de una conversacion con acceso directo al chat privado. */
@Composable
private fun ConversationSummaryCard(
    conversacion: ResumenConversacionChat,
    onClick: () -> Unit
) {
    GameTrackCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        accent = NeonCyan
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(NeonCyan.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = conversacion.friendDisplayName.take(1).ifBlank { "?" },
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = conversacion.friendDisplayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = conversacion.updatedAt.aFechaMensajes(),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
                if (conversacion.friendUsername.isNotBlank()) {
                    Text(
                        text = "@${conversacion.friendUsername}",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCyan
                    )
                }
                Text(
                    text = conversacion.ultimoMensajePreview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (conversacion.ultimoMensajeSenderId == conversacion.friendUserId) {
                        "Ultimo mensaje recibido"
                    } else {
                        "Ultimo mensaje enviado por ti"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}

/** Formatea la fecha para una vista compacta de bandeja. */
private fun Long.aFechaMensajes(): String {
    if (this <= 0L) return ""
    return SimpleDateFormat("dd/MM  HH:mm", Locale.forLanguageTag("es-ES"))
        .format(Date(this))
}
