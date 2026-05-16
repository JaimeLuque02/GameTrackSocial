package com.example.proyectofinalgrado.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.proyectofinalgrado.data.repository.JuegoCatalogoUiModel
import com.example.proyectofinalgrado.di.ContenedorApp
import com.example.proyectofinalgrado.ui.components.EmptyStatePanel
import com.example.proyectofinalgrado.ui.components.GameTrackCard
import com.example.proyectofinalgrado.ui.components.ProfileHeader
import com.example.proyectofinalgrado.ui.components.StatusBadge
import com.example.proyectofinalgrado.ui.theme.NeonAmber
import com.example.proyectofinalgrado.ui.theme.NeonCyan
import com.example.proyectofinalgrado.ui.theme.NeonGreen
import com.example.proyectofinalgrado.ui.theme.NeonViolet
import com.example.proyectofinalgrado.ui.theme.Surface700
import com.example.proyectofinalgrado.ui.theme.Surface900
import com.example.proyectofinalgrado.ui.theme.TextPrimary
import com.example.proyectofinalgrado.ui.theme.TextSecondary

/**
 * Pantalla de inicio convertida en escaparate principal de descubrimiento.
 *
 * Combina una busqueda manual con secciones visuales del catalogo para que el
 * usuario pueda moverse entre descubrimiento guiado y consulta directa.
 */
@Composable
fun HomeScreen(
    contenedorApp: ContenedorApp,
    onOpenSearch: (String) -> Unit,
    onOpenSection: (String) -> Unit,
    onOpenGame: (String) -> Unit
) {
    val viewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.factory(contenedorApp.repositorioVideojuegos)
    )
    val estado by viewModel.estadoUi.collectAsStateWithLifecycle()
    var consultaBusqueda by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            ProfileHeader(
                title = "Descubre tu proximo juego",
                subtitle = "Explora catalogos vivos por secciones y anade tus favoritos directamente desde su ficha."
            )
        }

        item {
            GameTrackCard(accent = NeonCyan) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = consultaBusqueda,
                        onValueChange = { consultaBusqueda = it },
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null
                            )
                        },
                        label = { Text("Busca un juego por nombre") },
                        singleLine = true
                    )
                    Button(
                        onClick = { onOpenSearch(consultaBusqueda) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Buscar juego")
                    }
                }
            }
        }

        if (estado.isLoading) {
            item {
                LoadingPanel("Preparando el catalogo de GameTrack Social.")
            }
        }

        estado.mensajeError?.let { mensaje ->
            item {
                EmptyStatePanel(
                    title = "No hemos podido cargar el catalogo",
                    body = mensaje
                )
            }
        }

        items(estado.secciones, key = { it.sectionId }) { seccion ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = seccion.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Row(
                        modifier = Modifier.clickable { onOpenSection(seccion.sectionId) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ver todo", color = NeonCyan, style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = NeonCyan
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(seccion.juegos, key = { it.externalGameId }) { juego ->
                        GameCoverTile(
                            juego = juego,
                            modifier = Modifier.width(152.dp),
                            onClick = { onOpenGame(juego.externalGameId) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Pantalla de "ver todo" para una seccion concreta del catalogo.
 */
@Composable
fun HomeSectionScreen(
    contenedorApp: ContenedorApp,
    sectionId: String,
    onBack: () -> Unit,
    onOpenGame: (String) -> Unit
) {
    val viewModel: CatalogSectionViewModel = viewModel(
        factory = CatalogSectionViewModel.factory(contenedorApp.repositorioVideojuegos)
    )
    val estado by viewModel.estadoUi.collectAsStateWithLifecycle()

    LaunchedEffect(sectionId) {
        viewModel.cargarSeccion(sectionId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Volver"
                )
            }
            ProfileHeader(
                title = estado.title.ifBlank { "Catalogo" },
                subtitle = "Una seleccion amplia de juegos reales para descubrir y guardar."
            )
        }

        if (estado.isLoading) {
            LoadingPanel("Cargando juegos de la seccion.")
        } else if (estado.mensajeError != null) {
            EmptyStatePanel(
                title = "No hemos podido abrir la seccion",
                body = estado.mensajeError ?: ""
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 168.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(estado.juegos, key = { it.externalGameId }) { juego ->
                    GameCoverTile(
                        juego = juego,
                        onClick = { onOpenGame(juego.externalGameId) }
                    )
                }
            }
        }
    }
}

/**
 * Ficha detallada de un juego obtenida desde el catalogo remoto.
 *
 * Desde aqui el usuario puede revisar metadatos clave y anadir o quitar el
 * juego de su biblioteca personal.
 */
@Composable
fun GameDetailScreen(
    contenedorApp: ContenedorApp,
    gameId: String,
    onBack: () -> Unit
) {
    val viewModel: GameDetailViewModel = viewModel(
        factory = GameDetailViewModel.factory(
            repositorioVideojuegos = contenedorApp.repositorioVideojuegos,
            currentUserId = contenedorApp.currentUserId
        )
    )
    val estado by viewModel.estadoUi.collectAsStateWithLifecycle()

    LaunchedEffect(gameId) {
        viewModel.cargarJuego(gameId)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver"
                    )
                }
                Text(
                    text = "Detalle del juego",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }
        }

        if (estado.isLoading && estado.juego == null) {
            item { LoadingPanel("Cargando ficha completa del juego.") }
        }

        estado.mensajeError?.let { mensaje ->
            item {
                EmptyStatePanel(
                    title = "No hemos podido cargar el detalle",
                    body = mensaje
                )
            }
        }

        estado.juego?.let { juego ->
            item {
                GameTrackCard(accent = NeonViolet) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                        ) {
                            if (!juego.coverUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = juego.coverUrl,
                                    contentDescription = juego.title,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    NeonViolet.copy(alpha = 0.2f),
                                                    Surface700,
                                                    Surface900
                                                )
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Sin portada", color = TextPrimary)
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = juego.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                juego.genre?.let { StatusBadge(text = it, accent = NeonGreen) }
                                StatusBadge(text = juego.releaseDate.aTextoAnual(), accent = NeonAmber)
                            }
                            Text(
                                text = juego.platform ?: "Plataforma no definida",
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = juego.description ?: "Todavia no hay descripcion disponible para este juego.",
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (estado.yaEnBiblioteca) {
                                Button(
                                    onClick = {},
                                    enabled = false,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Ya añadido a la biblioteca")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.quitarDeBiblioteca() },
                                    enabled = !estado.procesandoBiblioteca,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        if (estado.procesandoBiblioteca) {
                                            "Quitando..."
                                        } else {
                                            "Quitar de la biblioteca"
                                        }
                                    )
                                }
                            } else {
                                Button(
                                    onClick = { viewModel.anadirABiblioteca() },
                                    enabled = !estado.procesandoBiblioteca,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(
                                        if (estado.procesandoBiblioteca) {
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
            }
        }

        estado.mensajeInfo?.let { mensaje ->
            item {
                StatusBadge(text = mensaje, accent = NeonCyan)
            }
        }
    }
}

/**
 * Tarjeta visual base para portadas dentro de carruseles y rejillas del
 * catalogo.
 */
@Composable
private fun GameCoverTile(
    juego: JuegoCatalogoUiModel,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GameTrackCard(
        modifier = modifier.clickable(onClick = onClick),
        accent = NeonCyan
    ) {
        Column {
            if (!juego.coverUrl.isNullOrBlank()) {
                AsyncImage(
                    model = juego.coverUrl,
                    contentDescription = juego.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .background(Surface700),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Sin portada", color = TextPrimary)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = juego.title,
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = juego.platform ?: "Multiplataforma",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = juego.releaseDate.aTextoAnual(),
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

/**
 * Panel de carga generico para operaciones del flujo de inicio.
 */
@Composable
private fun LoadingPanel(texto: String) {
    GameTrackCard(accent = NeonCyan) {
        Row(
            modifier = Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            Text(texto, color = TextPrimary)
        }
    }
}

/**
 * Convierte un timestamp de IGDB en un anio legible.
 */
fun Long?.aTextoAnual(): String {
    val timestamp = this ?: return "Sin fecha"
    return java.text.SimpleDateFormat("yyyy", java.util.Locale.getDefault())
        .format(java.util.Date(timestamp * 1000))
}
