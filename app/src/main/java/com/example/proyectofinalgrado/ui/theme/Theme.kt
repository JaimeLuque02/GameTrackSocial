package com.example.proyectofinalgrado.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush

/**
 * Esquema de color oscuro principal de la aplicacion.
 */
private val GameTrackDarkScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = Night900,
    secondary = NeonGreen,
    onSecondary = Night900,
    tertiary = NeonViolet,
    background = Night900,
    onBackground = TextPrimary,
    surface = Surface900,
    onSurface = TextPrimary,
    surfaceVariant = Surface800,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    error = NeonRed,
    onError = Night900
)

/**
 * Tema Compose global del proyecto.
 *
 * Aplica el esquema oscuro personalizado y una capa de fondo degradado comun
 * a todas las pantallas.
 */
@Composable
fun ProyectoFinalGradoTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GameTrackDarkScheme,
        typography = Typography
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Night800,
                            Night900,
                            ColorStops.deepBackground()
                        )
                    )
                )
        ) {
            content()
        }
    }
}

/**
 * Punto auxiliar para ajustar el ultimo tono del degradado base.
 */
private object ColorStops {
    fun deepBackground() = Night700.copy(alpha = 0.85f)
}
