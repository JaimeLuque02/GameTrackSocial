package com.example.proyectofinalgrado.data.local.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.proyectofinalgrado.data.local.room.entity.EntidadAmistad

/** Operaciones Room para relaciones de amistad persistidas en local. */
@Dao
interface AmistadDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarTodas(amistades: List<EntidadAmistad>)

    @Query(
        """
        SELECT * FROM friendships
        WHERE (userId = :userId AND friendUserId = :friendUserId)
           OR (userId = :friendUserId AND friendUserId = :userId)
        """
    )
    suspend fun obtenerRelacionEntreUsuarios(
        userId: String,
        friendUserId: String
    ): List<EntidadAmistad>

    @Query("SELECT * FROM friendships WHERE userId = :userId ORDER BY updatedAt DESC")
    suspend fun obtenerAmistadesDeUsuario(userId: String): List<EntidadAmistad>

    @Query(
        """
        UPDATE friendships
        SET status = :status,
            updatedAt = :updatedAt
        WHERE (userId = :userId AND friendUserId = :friendUserId)
           OR (userId = :friendUserId AND friendUserId = :userId)
        """
    )
    suspend fun actualizarEstadoRelacion(
        userId: String,
        friendUserId: String,
        status: String,
        updatedAt: Long
    )

    @Query(
        """
        DELETE FROM friendships
        WHERE (userId = :userId AND friendUserId = :friendUserId)
           OR (userId = :friendUserId AND friendUserId = :userId)
        """
    )
    suspend fun eliminarRelacionEntreUsuarios(
        userId: String,
        friendUserId: String
    )
}
