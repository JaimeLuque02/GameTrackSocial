package com.example.proyectofinalgrado.ui.social.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.proyectofinalgrado.data.local.room.entity.EntidadVideojuego
import com.example.proyectofinalgrado.ui.components.GameTrackCard
import com.example.proyectofinalgrado.ui.theme.NeonCyan
import com.example.proyectofinalgrado.ui.theme.Surface700
import com.example.proyectofinalgrado.ui.theme.Surface900
import com.example.proyectofinalgrado.ui.theme.TextMuted
import com.example.proyectofinalgrado.ui.theme.TextPrimary

/**
 * Tarjeta reducida para mostrar juegos dentro de bibliotecas publicas de
 * amigos sin saturar el perfil.
 */
@Composable
fun FriendProfileLibraryCompactCard(
    videojuego: EntidadVideojuego,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val clickableModifier = if (onClick != null) {
        modifier.clickable(onClick = onClick)
    } else {
        modifier
    }

    GameTrackCard(
        modifier = clickableModifier,
        accent = NeonCyan.copy(alpha = 0.7f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            if (videojuego.coverUrl.isNullOrBlank()) {
                EmptyCover(
                    title = videojuego.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp)
                )
            } else {
                AsyncImage(
                    model = videojuego.coverUrl,
                    contentDescription = "Portada de ${videojuego.title}",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp)
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            Text(
                text = videojuego.title,
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 14.dp),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Sustituto visual para juegos que no disponen de portada remota.
 */
@Composable
private fun EmptyCover(
    title: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        NeonCyan.copy(alpha = 0.2f),
                        Surface700,
                        Surface900
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.SportsEsports,
                contentDescription = null,
                tint = TextPrimary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = TextMuted,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
