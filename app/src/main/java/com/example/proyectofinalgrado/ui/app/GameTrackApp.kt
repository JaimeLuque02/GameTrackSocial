package com.example.proyectofinalgrado.ui.app

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.proyectofinalgrado.di.ContenedorApp
import com.example.proyectofinalgrado.ui.auth.AuthRootScreen
import com.example.proyectofinalgrado.ui.biblioteca.BuscarJuegoScreen
import com.example.proyectofinalgrado.ui.biblioteca.BibliotecaScreen
import com.example.proyectofinalgrado.ui.eventos.EventosScreen
import com.example.proyectofinalgrado.ui.home.GameDetailScreen
import com.example.proyectofinalgrado.ui.home.HomeScreen
import com.example.proyectofinalgrado.ui.home.HomeSectionScreen
import com.example.proyectofinalgrado.ui.intercambio.ChatAmigoScreen
import com.example.proyectofinalgrado.ui.messages.MessagesScreen
import com.example.proyectofinalgrado.ui.social.AgregarAmigoScreen
import com.example.proyectofinalgrado.ui.social.MiPerfilScreen
import com.example.proyectofinalgrado.ui.social.PerfilUsuarioScreen
import com.example.proyectofinalgrado.ui.social.SocialScreen
import com.example.proyectofinalgrado.ui.theme.NeonCyan
import com.example.proyectofinalgrado.ui.theme.Surface800
import com.example.proyectofinalgrado.ui.theme.TextMuted

/**
 * Raiz visual de la aplicacion.
 *
 * Primero resuelve el estado de autenticacion y, cuando la sesion esta lista,
 * delega en la app principal con navegacion inferior.
 */
@Composable
fun GameTrackApp(
    contenedorApp: ContenedorApp
) {
    AuthRootScreen(contenedorApp = contenedorApp) { authViewModel, context ->
        MainAuthenticatedApp(
            contenedorApp = contenedorApp,
            onSignOut = { authViewModel.signOut(context) }
        )
    }
}

@Composable
private fun MainAuthenticatedApp(
    contenedorApp: ContenedorApp,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = Surface800.copy(alpha = 0.96f),
                tonalElevation = 0.dp
            ) {
                AppDestination.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = currentDestination?.hierarchy?.any {
                            it.route in destination.relatedRoutes
                        } == true,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        label = { Text(destination.label) },
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.label
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                            selectedTextColor = NeonCyan,
                            indicatorColor = NeonCyan.copy(alpha = 0.18f),
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppDestination.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            // Este grafo concentra la navegacion "ya autenticada": cada seccion
            // reutiliza el mismo contenedor y comparte la barra inferior.
            composable(AppDestination.Home.route) {
                HomeScreen(
                    contenedorApp = contenedorApp,
                    onOpenSearch = { query ->
                        navController.navigate(HomeDestination.searchRoute(query))
                    },
                    onOpenSection = { sectionId ->
                        navController.navigate(HomeDestination.sectionRoute(sectionId))
                    },
                    onOpenGame = { gameId ->
                        navController.navigate(HomeDestination.gameRoute(gameId))
                    }
                )
            }
            composable(
                route = HomeDestination.Search.route,
                arguments = listOf(navArgument("query") { defaultValue = "" })
            ) { backStackEntry ->
                BuscarJuegoScreen(
                    contenedorApp = contenedorApp,
                    initialQuery = backStackEntry.arguments?.getString("query").orEmpty(),
                    onBackToLibrary = { navController.popBackStack() }
                )
            }
            composable(
                route = HomeDestination.Section.route,
                arguments = listOf(navArgument("sectionId") { defaultValue = "" })
            ) { backStackEntry ->
                HomeSectionScreen(
                    contenedorApp = contenedorApp,
                    sectionId = backStackEntry.arguments?.getString("sectionId").orEmpty(),
                    onBack = { navController.popBackStack() },
                    onOpenGame = { gameId ->
                        navController.navigate(HomeDestination.gameRoute(gameId))
                    }
                )
            }
            composable(
                route = HomeDestination.Game.route,
                arguments = listOf(navArgument("gameId") { defaultValue = "" })
            ) { backStackEntry ->
                GameDetailScreen(
                    contenedorApp = contenedorApp,
                    gameId = backStackEntry.arguments?.getString("gameId").orEmpty(),
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AppDestination.Biblioteca.route) {
                BibliotecaScreen(
                    contenedorApp = contenedorApp,
                    onOpenSearch = { navController.navigate(BibliotecaDestination.BuscarJuego.route) }
                )
            }
            composable(BibliotecaDestination.BuscarJuego.route) {
                BuscarJuegoScreen(
                    contenedorApp = contenedorApp,
                    onBackToLibrary = { navController.popBackStack() }
                )
            }
            composable(AppDestination.Social.route) {
                SocialScreen(
                    contenedorApp = contenedorApp,
                    onOpenAddFriend = { navController.navigate(SocialDestination.AgregarAmigo.route) },
                    onOpenFriendProfile = { userId ->
                        navController.navigate(SocialDestination.perfilUsuarioRoute(userId))
                    }
                )
            }
            composable(AppDestination.Eventos.route) {
                EventosScreen(contenedorApp = contenedorApp)
            }
            composable(AppDestination.Mensajes.route) {
                MessagesScreen(
                    contenedorApp = contenedorApp,
                    onOpenChat = { friendUserId ->
                        navController.navigate(MessagesDestination.chatRoute(friendUserId))
                    }
                )
            }
            composable(AppDestination.MiPerfil.route) {
                MiPerfilScreen(
                    contenedorApp = contenedorApp,
                    onSignOut = onSignOut,
                    onOpenFriendProfile = { userId ->
                        navController.navigate(SocialDestination.perfilUsuarioRoute(userId))
                    }
                )
            }
            composable(SocialDestination.AgregarAmigo.route) {
                AgregarAmigoScreen(
                    contenedorApp = contenedorApp,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = SocialDestination.PerfilUsuario.route,
                arguments = listOf(navArgument("userId") { defaultValue = "" })
            ) { backStackEntry ->
                PerfilUsuarioScreen(
                    contenedorApp = contenedorApp,
                    userId = backStackEntry.arguments?.getString("userId").orEmpty(),
                    onBack = { navController.popBackStack() },
                    onOpenChat = { friendUserId ->
                        navController.navigate(MessagesDestination.chatRoute(friendUserId))
                    }
                )
            }
            composable(
                route = MessagesDestination.Chat.route,
                arguments = listOf(navArgument("userId") { defaultValue = "" })
            ) { backStackEntry ->
                ChatAmigoScreen(
                    contenedorApp = contenedorApp,
                    friendUserId = backStackEntry.arguments?.getString("userId").orEmpty(),
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

/** Destinos principales visibles en la barra inferior. */
enum class AppDestination(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val relatedRoutes: Set<String> = setOf(route)
) {
    Home(
        "home",
        "Inicio",
        Icons.Rounded.Home,
        relatedRoutes = setOf(
            "home",
            HomeDestination.Search.route,
            HomeDestination.Section.route,
            HomeDestination.Game.route
        )
    ),
    Biblioteca(
        "biblioteca",
        "Biblioteca",
        Icons.Rounded.SportsEsports,
        relatedRoutes = setOf("biblioteca", BibliotecaDestination.BuscarJuego.route)
    ),
    Social(
        "social",
        "Social",
        Icons.Rounded.Groups,
        relatedRoutes = setOf(
            "social",
            SocialDestination.AgregarAmigo.route,
            SocialDestination.PerfilUsuario.route
        )
    ),
    Mensajes(
        "messages",
        "Mensajes",
        Icons.AutoMirrored.Rounded.Chat,
        relatedRoutes = setOf("messages", MessagesDestination.Chat.route)
    ),
    Eventos("eventos", "Eventos", Icons.Rounded.CalendarMonth),
    MiPerfil("my-profile", "Mi perfil", Icons.Rounded.Person)
}

/** Rutas internas del catalogo de inicio. */
enum class HomeDestination(val route: String) {
    Search("home/search?query={query}"),
    Section("home/section/{sectionId}"),
    Game("home/game/{gameId}");

    companion object {
        fun searchRoute(query: String): String = "home/search?query=${Uri.encode(query.trim())}"
        fun sectionRoute(sectionId: String): String = "home/section/$sectionId"
        fun gameRoute(gameId: String): String = "home/game/$gameId"
    }
}

/** Rutas secundarias de la biblioteca. */
enum class BibliotecaDestination(val route: String) {
    BuscarJuego("biblioteca/search")
}

/** Rutas secundarias de la zona social. */
enum class SocialDestination(val route: String) {
    AgregarAmigo("social/add-friend"),
    PerfilUsuario("social/profile/{userId}");

    companion object {
        fun perfilUsuarioRoute(userId: String): String = "social/profile/$userId"
    }
}

/** Rutas internas de mensajeria privada. */
enum class MessagesDestination(val route: String) {
    Chat("messages/chat/{userId}");

    companion object {
        fun chatRoute(userId: String): String = "messages/chat/$userId"
    }
}
