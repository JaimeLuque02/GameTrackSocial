package com.example.proyectofinalgrado

import android.app.Application
import com.example.proyectofinalgrado.di.ContenedorApp

/**
 * Punto de entrada global de la app.
 *
 * Aqui se crea una unica instancia del contenedor con repositorios y servicios
 * compartidos para que el resto de pantallas pueda reutilizarlos.
 */
class GameTrackApplication : Application() {
    lateinit var contenedorApp: ContenedorApp
        private set

    override fun onCreate() {
        super.onCreate()
        contenedorApp = ContenedorApp(this)
    }
}
