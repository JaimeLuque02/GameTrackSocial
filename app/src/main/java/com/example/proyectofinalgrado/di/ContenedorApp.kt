package com.example.proyectofinalgrado.di

import android.content.Context
import androidx.room.Room
import com.example.proyectofinalgrado.BuildConfig
import com.example.proyectofinalgrado.data.local.room.BaseDatosGameTrack
import com.example.proyectofinalgrado.data.local.room.entity.EntidadUsuario
import com.example.proyectofinalgrado.data.remote.ClienteRetrofitVideojuegos
import com.example.proyectofinalgrado.data.repository.MonitorConexionAndroid
import com.example.proyectofinalgrado.data.repository.RepositorioVideojuegos
import com.example.proyectofinalgrado.data.repository.auth.RepositorioAuthFirebase
import com.example.proyectofinalgrado.data.repository.auth.RepositorioPerfilFirebase
import com.example.proyectofinalgrado.data.repository.chat.RepositorioChat
import com.example.proyectofinalgrado.data.repository.eventos.RepositorioEventos
import com.example.proyectofinalgrado.data.repository.social.RepositorioPerfiles
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Contenedor manual de dependencias de la app.
 *
 * Reune base de datos, Firebase y repositorios para que la UI no tenga que
 * conocer como se construye cada pieza.
 */
class ContenedorApp(
    context: Context
) {
    private val applicationContext = context.applicationContext
    val currentUserId: String
        get() = repositorioAuth.currentUserId.orEmpty()

    val baseDatos: BaseDatosGameTrack by lazy {
        Room.databaseBuilder(
            applicationContext,
            BaseDatosGameTrack::class.java,
            "gametrack-social.db"
        )
            // Aceptable en esta fase local/demo: si el schema cambia sin migracion,
            // se recrea la base. En una version estable deberiamos sustituirlo
            // por migraciones versionadas reales.
            .fallbackToDestructiveMigration(true)
            .build()
    }

    private val firebaseAuth: FirebaseAuth by lazy {
        FirebaseAuth.getInstance()
    }

    private val firebaseFirestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance()
    }

    val repositorioAuth: RepositorioAuthFirebase by lazy {
        RepositorioAuthFirebase(firebaseAuth)
    }

    val repositorioPerfilFirebase: RepositorioPerfilFirebase by lazy {
        RepositorioPerfilFirebase(
            firestore = firebaseFirestore,
            usuarioDao = baseDatos.usuarioDao()
        )
    }

    val repositorioPerfiles: RepositorioPerfiles by lazy {
        RepositorioPerfiles(
            usuarioDao = baseDatos.usuarioDao(),
            videojuegoDao = baseDatos.videojuegoDao(),
            amistadDao = baseDatos.amistadDao(),
            firestore = firebaseFirestore
        )
    }

    val repositorioChat: RepositorioChat by lazy {
        RepositorioChat(
            firestore = firebaseFirestore
        )
    }

    val repositorioEventos: RepositorioEventos by lazy {
        RepositorioEventos(
            firestore = firebaseFirestore,
            usuarioDao = baseDatos.usuarioDao(),
            firebaseAuth = firebaseAuth
        )
    }

    val repositorioVideojuegos: RepositorioVideojuegos by lazy {
        RepositorioVideojuegos(
            apiVideojuegosService = ClienteRetrofitVideojuegos.apiVideojuegos,
            apiTwitchAuthService = ClienteRetrofitVideojuegos.apiTwitchAuth,
            videojuegoDao = baseDatos.videojuegoDao(),
            monitorConexion = MonitorConexionAndroid(applicationContext),
            firestore = firebaseFirestore,
            clientId = BuildConfig.IGDB_CLIENT_ID,
            clientSecret = BuildConfig.IGDB_CLIENT_SECRET
        )
    }

    /**
     * Limpia restos de datos de demostracion antes de trabajar con biblioteca real.
     */
    suspend fun sembrarDatosDemoSiHaceFalta() = withContext(Dispatchers.IO) {
        baseDatos.videojuegoDao().eliminarVideojuegosDemo()
    }
}
