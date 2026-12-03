package com.example.recordatorios.datos
import android.content.Context
import android.net.*
import kotlinx.coroutines.flow.*
class Conectividad(context: Context) {
    private val manager = context.getSystemService(ConnectivityManager::class.java)
    private fun disponible(): Boolean = manager.getNetworkCapabilities(manager.activeNetwork)
        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    private val _conectada = MutableStateFlow(disponible())
    val conectada = _conectada.asStateFlow()
    init {
        manager.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { _conectada.value = disponible() }
            override fun onLost(network: Network) { _conectada.value = disponible() }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                _conectada.value = disponible()
            }
        })
    }
}
