package com.example.proyectofinalgrado

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.example.proyectofinalgrado.ui.app.GameTrackApp
import com.example.proyectofinalgrado.ui.theme.ProyectoFinalGradoTheme
import kotlinx.coroutines.launch

/**
 * Activity principal que monta la interfaz Compose y entrega el contenedor
 * compartido a la raiz de navegacion.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as GameTrackApplication

        enableEdgeToEdge()
        setContent {
            ProyectoFinalGradoTheme {
                GameTrackApp(contenedorApp = app.contenedorApp)
            }
        }
    }
}
