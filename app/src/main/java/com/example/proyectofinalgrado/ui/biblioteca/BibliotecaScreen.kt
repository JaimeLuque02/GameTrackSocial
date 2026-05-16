package com.example.proyectofinalgrado.ui.biblioteca

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.proyectofinalgrado.data.local.room.entity.EntidadVideojuego
import com.example.proyectofinalgrado.di.ContenedorApp
import com.example.proyectofinalgrado.ui.components.EmptyStatePanel
import com.example.proyectofinalgrado.ui.components.ProfileHeader
import com.example.proyectofinalgrado.ui.theme.NeonGreen
import com.example.proyectofinalgrado.ui.theme.Surface700
import com.example.proyectofinalgrado.ui.theme.Surface800
import com.example.proyectofinalgrado.ui.theme.TextPrimary
import com.example.proyectofinalgrado.ui.theme.TextSecondary

/**
 * Pantalla principal de biblioteca personal.
 *
 * Muestra los juegos guardados por el usuario autenticado en una rejilla
 * visual y ofrece un estado vacio coherente cuando todavia no hay contenido.
 */
@Composable
fun BibliotecaScreen(
    contenedorApp: ContenedorApp,
    onOpenSearch: () -> Unit
) {
    val viewModel: BibliotecaViewModel = viewModel(
        factory = BibliotecaViewModel.factory(
            videojuegoDao = contenedorApp.baseDatos.videojuegoDao(),
            repositorioVideojuegos = contenedorApp.repositorioVideojuegos,
            ownerUserId = contenedorApp.currentUserId
        )
    )
    val estado by viewModel.estadoUi.collectAsStateWithLifecycle()

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 168.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            ProfileHeader(
                title = "Biblioteca",
                subtitle = "Tu coleccion personal vive aqui. Revisa tus juegos guardados y mantenlos siempre a mano."
            )
        }

        if (estado.videojuegos.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyStatePanel(
                    title = "Biblioteca vacia",
                    body = "Todavia no has anadido juegos a tu coleccion personal."
                )
            }
        } else {
            items(estado.videojuegos, key = { it.gameId }) { videojuego ->
                VideojuegoGridCard(videojuego = videojuego)
            }
        }
    }
}

/**
 * Tarjeta compacta reutilizada para representar cada juego dentro de la
 * biblioteca propia.
 */
@Composable
private fun VideojuegoGridCard(videojuego: EntidadVideojuego) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Surface800.copy(alpha = 0.95f))
    ) {
        androidx.compose.foundation.layout.Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                if (!videojuego.coverUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = videojuego.coverUrl,
                        contentDescription = videojuego.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        NeonGreen.copy(alpha = 0.18f),
                                        Surface700,
                                        Surface800
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Portada pendiente",
                            color = TextPrimary,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

            }

            androidx.compose.foundation.layout.Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = videojuego.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = videojuego.platform ?: "Plataforma no definida",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = videojuego.genre ?: "Genero pendiente",
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
