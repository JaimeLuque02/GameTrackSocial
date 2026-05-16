package com.example.proyectofinalgrado.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.proyectofinalgrado.ui.theme.BorderSubtle
import com.example.proyectofinalgrado.ui.theme.NeonAmber
import com.example.proyectofinalgrado.ui.theme.NeonCyan
import com.example.proyectofinalgrado.ui.theme.NeonGreen
import com.example.proyectofinalgrado.ui.theme.NeonRed
import com.example.proyectofinalgrado.ui.theme.NeonViolet
import com.example.proyectofinalgrado.ui.theme.Surface800
import com.example.proyectofinalgrado.ui.theme.Surface900
import com.example.proyectofinalgrado.ui.theme.TextMuted
import com.example.proyectofinalgrado.ui.theme.TextPrimary
import com.example.proyectofinalgrado.ui.theme.TextSecondary

/**
 * Card base reutilizable para mantener la identidad visual oscura de la app.
 */
@Composable
fun GameTrackCard(
    modifier: Modifier = Modifier,
    accent: Color = NeonCyan,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = Surface900.copy(alpha = 0.96f)
        ),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        shape = RoundedCornerShape(24.dp)
    ) {
        content()
    }
}

/**
 * Cabecera de seccion con estilo hero, usada en pantallas principales y
 * apartados destacados.
 */
@Composable
fun ProfileHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    GameTrackCard(modifier = modifier, accent = NeonViolet) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            NeonViolet.copy(alpha = 0.18f),
                            NeonCyan.copy(alpha = 0.1f),
                            Surface900
                        )
                    )
                )
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            trailing?.invoke()
        }
    }
}

/**
 * Chip numerico para mostrar estadisticas pequeñas como juegos, amigos o
 * conversaciones.
 */
@Composable
fun StatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Surface800.copy(alpha = 0.88f)),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextMuted)
        }
    }
}

/**
 * Distintivo visual breve para mensajes de estado, filtros o metadatos.
 */
@Composable
fun StatusBadge(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(accent)
                .size(8.dp)
        )
        Text(text, style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.Bold)
    }
}

/**
 * Panel reutilizable para estados vacios y mensajes informativos sencillos.
 */
@Composable
fun EmptyStatePanel(
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    GameTrackCard(modifier = modifier, accent = BorderSubtle) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

/**
 * Traduce un estado textual a un color de acento coherente con la UI.
 */
fun statusAccent(status: String): Color = when (status.lowercase()) {
    "pending", "pendiente" -> NeonAmber
    "accepted", "aceptado", "in_progress", "en_proceso" -> NeonGreen
    "rejected", "cancelled", "rechazado", "cancelado" -> NeonRed
    else -> NeonCyan
}
