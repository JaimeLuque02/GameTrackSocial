package com.example.proyectofinalgrado.ui.biblioteca

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.proyectofinalgrado.data.repository.ResultadoBusquedaVideojuego
import com.example.proyectofinalgrado.di.ContenedorApp
import com.example.proyectofinalgrado.ui.components.EmptyStatePanel
import com.example.proyectofinalgrado.ui.components.GameTrackCard
import com.example.proyectofinalgrado.ui.components.ProfileHeader
import com.example.proyectofinalgrado.ui.components.StatusBadge
import com.example.proyectofinalgrado.ui.theme.NeonAmber
import com.example.proyectofinalgrado.ui.theme.NeonCyan
import com.example.proyectofinalgrado.ui.theme.NeonGreen
import com.example.proyectofinalgrado.ui.home.aTextoAnual
import com.example.proyectofinalgrado.ui.theme.Surface700
import com.example.proyectofinalgrado.ui.theme.TextPrimary
import com.example.proyectofinalgrado.ui.theme.TextSecondary

/**
 * Pantalla de busqueda manual en IGDB.
 *
 * Permite lanzar consultas por texto, revisar resultados reales y anadir o
 * quitar juegos de la biblioteca sin salir del flujo de descubrimiento.
 */
@Composable
fun BuscarJuegoScreen(
    contenedorApp: ContenedorApp,
    initialQuery: String = "",
    onBackToLibrary: () -> Unit
) {
    val viewModel: BuscarJuegoViewModel = viewModel(
        factory = BuscarJuegoViewModel.factory(
            repositorioVideojuegos = contenedorApp.repositorioVideojuegos,
            currentUserId = contenedorApp.currentUserId,
            initialQuery = initialQuery
        )
    )
    val estado by viewModel.estadoUi.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(onClick = onBackToLibrary) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver a biblioteca"
                        )
                    }
                    ProfileHeader(
                        title = "Buscar juegos reales",
                        subtitle = "Conecta con IGDB, encuentra cualquier juego y anadelo a tu biblioteca.",
                        modifier = Modifier.weight(1f)
                    )
                }

                GameTrackCard(accent = NeonCyan) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = estado.consulta,
                            onValueChange = viewModel::actualizarConsulta,
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null
                                )
                            },
                            label = { Text("Busca por titulo") },
                            singleLine = true
                        )
                        Button(
                            onClick = viewModel::buscar,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Buscar en IGDB")
                        }
                    }
                }

                estado.mensajeError?.let {
                    StatusBadge(text = it, accent = NeonAmber)
                }
                estado.mensajeInfo?.let {
                    StatusBadge(text = it, accent = NeonGreen)
                }

                if (estado.ultimoJuegoAnadido != null) {
                    Button(
                        onClick = onBackToLibrary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Ver mi biblioteca")
                    }
                }

                if (estado.isLoading) {
                    GameTrackCard(accent = NeonCyan) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("Consultando IGDB y preparando resultados reales.")
                        }
                    }
                } else if (estado.resultados.isEmpty() && estado.mensajeError == null && estado.mensajeInfo == null) {
                    EmptyStatePanel(
                        title = "Tu catalogo real empieza aqui",
                        body = "Busca un juego en IGDB y podras anadirlo a tu biblioteca local para usarlo despues en social, perfiles y eventos."
                    )
                }
            }
        }

        items(estado.resultados, key = { it.externalGameId }) { juego ->
            ResultadoBusquedaCard(
                juego = juego,
                yaEnBiblioteca = juego.externalGameId in estado.juegosEnBiblioteca,
                isLoading = estado.isLoading,
                onAdd = { viewModel.anadirJuego(juego) },
                onRemove = { viewModel.quitarJuego(juego) }
            )
        }
    }
}

/**
 * Tarjeta de resultado que adapta sus acciones segun si el juego ya forma
 * parte de la biblioteca del usuario.
 */
@Composable
private fun ResultadoBusquedaCard(
    juego: ResultadoBusquedaVideojuego,
    yaEnBiblioteca: Boolean,
    isLoading: Boolean,
    onAdd: () -> Unit,
    onRemove: () -> Unit
) {
    GameTrackCard(accent = NeonGreen) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (!juego.coverUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = juego.coverUrl,
                        contentDescription = juego.title,
                        modifier = Modifier
                            .size(width = 96.dp, height = 136.dp)
                            .clip(RoundedCornerShape(18.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(width = 96.dp, height = 136.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Surface700),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Sin portada", color = TextSecondary)
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = juego.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    juego.platform?.let {
                        Text("Plataformas: $it", color = TextSecondary)
                    }
                    juego.genre?.let {
                        Text("Genero: $it", color = TextSecondary)
                    }
                    Text(
                        text = "Lanzamiento: ${juego.releaseDate.aTextoAnual()}",
                        color = TextSecondary
                    )
                }
            }

            if (!juego.description.isNullOrBlank()) {
                Text(
                    text = juego.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 4
                )
            }

            if (yaEnBiblioteca) {
                Button(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Ya añadido a la biblioteca")
                }
                OutlinedButton(
                    onClick = onRemove,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (isLoading) {
                            "Quitando..."
                        } else {
                            "Quitar de la biblioteca"
                        }
                    )
                }
            } else {
                Button(
                    onClick = onAdd,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        if (isLoading) {
                            "Añadiendo..."
                        } else {
                            "Añadir a mi biblioteca"
                        }
                    )
                }
            }
        }
    }
}
