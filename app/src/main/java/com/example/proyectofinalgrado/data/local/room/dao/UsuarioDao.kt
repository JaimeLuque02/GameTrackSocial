package com.example.proyectofinalgrado.data.local.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.proyectofinalgrado.data.local.room.entity.EntidadUsuario
import kotlinx.coroutines.flow.Flow

/** Operaciones Room para perfiles de usuario cacheados en local. */
@Dao
interface UsuarioDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarTodos(usuarios: List<EntidadUsuario>)

    @Query("SELECT COUNT(*) FROM users")
    suspend fun contarUsuarios(): Int

    @Query("SELECT * FROM users ORDER BY displayName ASC")
    suspend fun obtenerTodos(): List<EntidadUsuario>

    @Query("SELECT * FROM users ORDER BY displayName ASC")
    fun observarTodos(): Flow<List<EntidadUsuario>>

    @Query("SELECT * FROM users WHERE userId = :userId LIMIT 1")
    suspend fun obtenerPorId(userId: String): EntidadUsuario?

    @Query("SELECT * FROM users WHERE userId = :userId LIMIT 1")
    fun observarPorId(userId: String): Flow<EntidadUsuario?>

    @Query("SELECT * FROM users WHERE friendCode = :friendCode LIMIT 1")
    suspend fun obtenerPorCodigoAmigo(friendCode: String): EntidadUsuario?

    @Query(
        """
        UPDATE users
        SET displayName = :displayName,
            bio = :bio,
            city = :city,
            country = :country,
            updatedAt = :updatedAt
        WHERE userId = :userId
        """
    )
    suspend fun actualizarPerfil(
        userId: String,
        displayName: String,
        bio: String?,
        city: String?,
        country: String?,
        updatedAt: Long
    )

    @Query(
        """
        UPDATE users
        SET friendCode = :friendCode,
            friendCodeUpdatedAt = :updatedAt,
            updatedAt = :updatedAt
        WHERE userId = :userId
        """
    )
    suspend fun actualizarCodigoAmigo(
        userId: String,
        friendCode: String,
        updatedAt: Long
    )
}
