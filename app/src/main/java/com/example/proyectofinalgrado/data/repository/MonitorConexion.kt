package com.example.proyectofinalgrado.data.repository

/**
 * Contrato minimo para comprobar si el dispositivo dispone de conectividad
 * valida antes de lanzar operaciones remotas.
 */
interface MonitorConexion {
    fun estaConectado(): Boolean
}
