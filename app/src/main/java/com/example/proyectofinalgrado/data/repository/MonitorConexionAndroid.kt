package com.example.proyectofinalgrado.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/**
 * Implementacion Android del monitor de conectividad basada en
 * [ConnectivityManager].
 */
class MonitorConexionAndroid(
    private val context: Context
) : MonitorConexion {

    override fun estaConectado(): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val redActiva = connectivityManager.activeNetwork ?: return false
        val capacidades = connectivityManager.getNetworkCapabilities(redActiva) ?: return false

        return capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}
