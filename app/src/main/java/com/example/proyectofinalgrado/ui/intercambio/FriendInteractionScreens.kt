package com.example.proyectofinalgrado.ui.intercambio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyectofinalgrado.data.repository.chat.MensajeChat
import com.example.proyectofinalgrado.di.ContenedorApp
import com.example.proyectofinalgrado.ui.components.EmptyStatePanel
import com.example.proyectofinalgrado.ui.components.GameTrackCard
import com.example.proyectofinalgrado.ui.components.ProfileHeader
import com.example.proyectofinalgrado.ui.components.StatusBadge
import com.example.proyectofinalgrado.ui.components.statusAccent
import com.example.proyectofinalgrado.ui.theme.NeonCyan
import com.example.proyectofinalgrado.ui.theme.NeonGreen
import com.example.proyectofinalgrado.ui.theme.NeonViolet
import com.example.proyectofinalgrado.ui.theme.Surface800
import com.example.proyectofinalgrado.ui.theme.Surface900
import com.example.proyectofinalgrado.ui.theme.TextPrimary
import com.example.proyectofinalgrado.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Pantalla de conversacion privada con un amigo. */
@Composable
fun ChatAmigoScreen(
    contenedorApp: ContenedorApp,
    friendUserId: String,
    onBack: () -> Unit
) {
    val viewModel: ChatViewModel = viewModel(
        factory = ChatViewModel.factory(
            repositorioChat = contenedorApp.repositorioChat,
            currentUserId = contenedorApp.currentUserId
        )
    )
    val estadoUi by viewModel.estadoUi.collectAsStateWithLifecycle()
    var mensaje by remember(friendUserId) { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(friendUserId) {
        viewModel.iniciarChat(friendUserId)
    }

    LaunchedEffect(estadoUi.mensajes.size) {
        if (estadoUi.mensajes.isNotEmpty()) {
            listState.animateScrollToItem(estadoUi.mensajes.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FriendScreenHeader(
            title = estadoUi.participante?.displayName ?: "Chat privado",
            subtitle = estadoUi.participante?.let { "@${it.username.ifBlank { friendUserId }}" }
                ?: "Conversacion directa entre jugadores de tu red.",
            onBack = onBack
        )

        estadoUi.mensajeError?.let {
            StatusBadge(text = it, accent = statusAccent("pending"))
        }

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            when {
                estadoUi.isLoading -> {
                    CircularProgressIndicator(color = NeonCyan)
                }

                estadoUi.mensajes.isEmpty() -> {
                    EmptyStatePanel(
                        title = "Todavia no hay mensajes",
                        body = "Rompe el hielo y abre la primera conversacion con este jugador."
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(estadoUi.mensajes, key = { it.id }) { chatMessage ->
                            ChatMessageBubble(
                                mensaje = chatMessage,
                                isMine = chatMessage.senderUserId == contenedorApp.currentUserId
                            )
                        }
                    }
                }
            }
        }

        GameTrackCard(accent = NeonCyan) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                OutlinedTextField(
                    value = mensaje,
                    onValueChange = { mensaje = it },
                    modifier = Modifier.weight(1f),
                    label = { Text("Escribe un mensaje") },
                    minLines = 1,
                    maxLines = 4
                )
                IconButton(
                    onClick = {
                        viewModel.enviarMensaje(friendUserId, mensaje) {
                            mensaje = ""
                        }
                    },
                    enabled = !estadoUi.isSending && mensaje.isNotBlank(),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(NeonCyan.copy(alpha = 0.18f))
                ) {
                    if (estadoUi.isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = NeonCyan
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Enviar mensaje",
                            tint = NeonCyan
                        )
                    }
                }
            }
        }
    }
}

/** Burbuja de chat alineada segun quien envio el mensaje. */
@Composable
private fun ChatMessageBubble(
    mensaje: MensajeChat,
    isMine: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        GameTrackCard(
            modifier = Modifier.fillMaxWidth(0.82f),
            accent = if (isMine) NeonGreen else NeonViolet
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            if (isMine) {
                                listOf(NeonGreen.copy(alpha = 0.18f), Surface900)
                            } else {
                                listOf(NeonViolet.copy(alpha = 0.18f), Surface800)
                            }
                        )
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isMine) "Tu" else "Amigo",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isMine) NeonGreen else NeonViolet,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = mensaje.cuerpo,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary
                )
                Text(
                    text = mensaje.createdAt.aHoraChat(),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

/** Cabecera comun para pantallas que parten desde la zona de un amigo. */
@Composable
private fun FriendScreenHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .clip(CircleShape)
                .background(NeonCyan.copy(alpha = 0.14f))
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Volver",
                tint = TextPrimary
            )
        }
        ProfileHeader(
            title = title,
            subtitle = subtitle,
            modifier = Modifier.weight(1f)
        )
    }
}

/** Hora compacta usada en las burbujas de chat. */
private fun Long.aHoraChat(): String {
    return SimpleDateFormat("HH:mm", Locale.forLanguageTag("es-ES")).format(Date(this))
}
