package com.example.proyectofinalgrado.ui.eventos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyectofinalgrado.data.repository.eventos.EventoUiModel
import com.example.proyectofinalgrado.di.ContenedorApp
import com.example.proyectofinalgrado.ui.components.EmptyStatePanel
import com.example.proyectofinalgrado.ui.components.GameTrackCard
import com.example.proyectofinalgrado.ui.components.ProfileHeader
import com.example.proyectofinalgrado.ui.components.StatusBadge
import com.example.proyectofinalgrado.ui.theme.NeonAmber
import com.example.proyectofinalgrado.ui.theme.NeonCyan
import com.example.proyectofinalgrado.ui.theme.NeonGreen
import com.example.proyectofinalgrado.ui.theme.NeonViolet
import com.example.proyectofinalgrado.ui.theme.TextPrimary
import com.example.proyectofinalgrado.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pantalla del modulo de eventos comunitarios.
 *
 * Reune en un mismo flujo el formulario de creacion y la agenda compartida de
 * quedadas para que la experiencia sea sencilla y lineal.
 */
@Composable
fun EventosScreen(
    contenedorApp: ContenedorApp
) {
    val viewModel: EventosViewModel = viewModel(
        factory = EventosViewModel.factory(
            repositorioEventos = contenedorApp.repositorioEventos,
            currentUserId = contenedorApp.currentUserId
        )
    )
    val estado by viewModel.estadoUi.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ProfileHeader(
                title = "Eventos y quedadas",
                subtitle = "Organiza encuentros para sesiones de juego, quedadas o planes de comunidad con un formato sencillo y compartido."
            )
        }

        item {
            EventCreationSection(
                estado = estado,
                onTitleChange = viewModel::onTitleChange,
                onDateChange = viewModel::onDateChange,
                onLocationChange = viewModel::onLocationChange,
                onDescriptionChange = viewModel::onDescriptionChange,
                onCreate = viewModel::crearEvento
            )
        }

        estado.mensajeInfo?.let { mensaje ->
            item { StatusBadge(text = mensaje, accent = NeonGreen) }
        }

        estado.mensajeError?.let { mensaje ->
            item {
                EmptyStatePanel(
                    title = "No hemos podido completar la accion",
                    body = mensaje
                )
            }
        }

        item {
            SectionTitle(
                title = "Agenda compartida",
                subtitle = "Explora los eventos abiertos de la comunidad y detecta rapidamente quien los organiza."
            )
        }

        if (estado.isLoading) {
            item { LoadingPanel("Cargando los eventos de la comunidad.") }
        } else if (estado.eventos.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = "Todavia no hay eventos creados",
                    body = "Crea la primera quedada para proponer una sesion, una entrega en persona o un plan con otros jugadores."
                )
            }
        } else {
            items(estado.eventos, key = { it.eventId }) { evento ->
                EventCard(evento = evento)
            }
        }
    }
}

/**
 * Formulario compacto de creacion de eventos con los campos minimos que la
 * app necesita para publicar una quedada.
 */
@Composable
private fun EventCreationSection(
    estado: EventosUiState,
    onTitleChange: (String) -> Unit,
    onDateChange: (String) -> Unit,
    onLocationChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onCreate: () -> Unit
) {
    GameTrackCard(accent = NeonViolet) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionTitle(
                title = "Crear evento",
                subtitle = "Usa fecha en formato dd/MM/yyyy o dd/MM/yyyy HH:mm para publicar una quedada clara y rapida."
            )
            OutlinedTextField(
                value = estado.titleInput,
                onValueChange = onTitleChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Titulo") },
                singleLine = true
            )
            OutlinedTextField(
                value = estado.dateInput,
                onValueChange = onDateChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Fecha") },
                placeholder = { Text("16/05/2026 18:30") },
                singleLine = true
            )
            OutlinedTextField(
                value = estado.locationInput,
                onValueChange = onLocationChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Lugar") },
                placeholder = { Text("Madrid, online o punto de encuentro") },
                singleLine = true
            )
            OutlinedTextField(
                value = estado.descriptionInput,
                onValueChange = onDescriptionChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Descripcion") },
                minLines = 3
            )
            Button(
                onClick = onCreate,
                modifier = Modifier.fillMaxWidth(),
                enabled = !estado.isSubmitting
            ) {
                if (estado.isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.padding(end = 10.dp), strokeWidth = 2.dp)
                }
                Text(if (estado.isSubmitting) "Publicando evento..." else "Crear evento")
            }
        }
    }
}

/**
 * Tarjeta resumen para cada evento cargado desde la agenda comunitaria.
 */
@Composable
private fun EventCard(evento: EventoUiModel) {
    GameTrackCard(accent = NeonCyan) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = evento.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Organiza ${evento.hostDisplayName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                StatusBadge(text = "Programado", accent = NeonAmber)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatusBadge(text = evento.scheduledAt.aTextoEvento(), accent = NeonGreen)
                evento.locationName?.takeIf { it.isNotBlank() }?.let {
                    StatusBadge(text = it, accent = NeonCyan)
                }
            }

            Text(
                text = evento.description ?: "Sin descripcion adicional. El organizador afinara los detalles desde el chat o el perfil social.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

/**
 * Encabezado tipografico ligero para separar bloques dentro de la pantalla.
 */
@Composable
private fun SectionTitle(
    title: String,
    subtitle: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    }
}

/**
 * Panel de carga consistente con el estilo visual del modulo de eventos.
 */
@Composable
private fun LoadingPanel(texto: String) {
    GameTrackCard(accent = NeonCyan) {
        Row(
            modifier = Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(strokeWidth = 2.dp)
            Text(texto, color = TextPrimary)
        }
    }
}

/**
 * Convierte el timestamp del evento a un texto legible para el usuario final.
 */
private fun Long.aTextoEvento(): String {
    return SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()).format(Date(this))
}
