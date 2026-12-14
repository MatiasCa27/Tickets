package com.example.tickets.offline

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

object Conectividad {
    fun hayInternet(contexto: Context): Boolean {
        val manager = contexto.getSystemService(ConnectivityManager::class.java) ?: return false
        val red = manager.activeNetwork ?: return false
        val capacidades = manager.getNetworkCapabilities(red) ?: return false
        return capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}
