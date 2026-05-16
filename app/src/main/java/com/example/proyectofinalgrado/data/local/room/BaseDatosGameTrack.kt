package com.example.proyectofinalgrado.data.local.room

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.proyectofinalgrado.data.local.room.dao.AmistadDao
import com.example.proyectofinalgrado.data.local.room.dao.UsuarioDao
import com.example.proyectofinalgrado.data.local.room.dao.VideojuegoDao
import com.example.proyectofinalgrado.data.local.room.entity.EntidadAmistad
import com.example.proyectofinalgrado.data.local.room.entity.EntidadEvento
import com.example.proyectofinalgrado.data.local.room.entity.EntidadUsuario
import com.example.proyectofinalgrado.data.local.room.entity.EntidadVideojuego
import com.example.proyectofinalgrado.data.local.room.entity.ParticipanteEvento

/**
 * Base de datos Room local.
 *
 * Guarda la copia rapida que usa la interfaz para perfiles, biblioteca y
 * relaciones basicas sin depender siempre de Firebase.
 */
@Database(
    entities = [
        EntidadUsuario::class,
        EntidadVideojuego::class,
        EntidadEvento::class,
        EntidadAmistad::class,
        ParticipanteEvento::class
    ],
    version = 4,
    exportSchema = true
)
abstract class BaseDatosGameTrack : RoomDatabase() {
    /** Gestiona amistades y solicitudes persistidas en local. */
    abstract fun amistadDao(): AmistadDao

    /** Gestiona perfiles de usuario sincronizados desde Firebase. */
    abstract fun usuarioDao(): UsuarioDao

    /** Gestiona la biblioteca local de videojuegos. */
    abstract fun videojuegoDao(): VideojuegoDao
}
