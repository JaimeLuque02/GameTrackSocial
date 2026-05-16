package com.example.proyectofinalgrado.data.local.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.proyectofinalgrado.data.local.room.entity.EntidadVideojuego
import kotlinx.coroutines.flow.Flow

/** Operaciones Room sobre la biblioteca de videojuegos del usuario. */
@Dao
interface VideojuegoDao {

    @Query("SELECT * FROM video_games WHERE gameId = :gameId LIMIT 1")
    suspend fun obtenerPorId(gameId: String): EntidadVideojuego?

    @Query(
        """
        SELECT * FROM video_games
        WHERE ownerUserId = :ownerUserId AND externalGameId = :externalGameId
        LIMIT 1
        """
    )
    suspend fun obtenerPorOwnerYExternalGameId(
        ownerUserId: String,
        externalGameId: String
    ): EntidadVideojuego?

    @Query("SELECT * FROM video_games WHERE gameId IN (:gameIds)")
    suspend fun obtenerPorIds(gameIds: List<String>): List<EntidadVideojuego>

    @Query("SELECT COUNT(*) FROM video_games")
    suspend fun contarVideojuegos(): Int

    @Query("DELETE FROM video_games WHERE LOWER(externalSource) = 'demo'")
    suspend fun eliminarVideojuegosDemo()

    @Query("DELETE FROM video_games WHERE ownerUserId = :ownerUserId")
    suspend fun eliminarBibliotecaDeUsuario(ownerUserId: String)

    @Query(
        """
        DELETE FROM video_games
        WHERE ownerUserId = :ownerUserId AND externalGameId = :externalGameId
        """
    )
    suspend fun eliminarPorOwnerYExternalGameId(
        ownerUserId: String,
        externalGameId: String
    )

    @Query("SELECT * FROM video_games ORDER BY title ASC")
    fun observarTodos(): Flow<List<EntidadVideojuego>>

    @Query(
        """
        SELECT * FROM video_games
        WHERE ownerUserId = :ownerUserId
        ORDER BY title ASC
        """
    )
    fun observarBibliotecaDeUsuario(ownerUserId: String): Flow<List<EntidadVideojuego>>

    @Query(
        """
        SELECT * FROM video_games
        WHERE ownerUserId = :ownerUserId
        ORDER BY title ASC
        """
    )
    suspend fun obtenerBibliotecaDeUsuario(ownerUserId: String): List<EntidadVideojuego>

    @Query(
        """
        SELECT * FROM video_games
        WHERE title LIKE '%' || :nombre || '%'
        ORDER BY updatedAt DESC
        """
    )
    suspend fun buscarPorNombre(nombre: String): List<EntidadVideojuego>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarTodos(videojuegos: List<EntidadVideojuego>)
}
