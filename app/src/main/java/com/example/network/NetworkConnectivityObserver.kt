package com.example.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * Observes real device internet connectivity via Android ConnectivityManager.
 * Uses INTERNET and ACCESS_NETWORK_STATE permissions.
 */
class NetworkConnectivityObserver(context: Context) {

    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val validNetworks = ConcurrentHashMap.newKeySet<Network>()
    private val _isOnline = MutableStateFlow(computeCurrentOnlineState())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val caps = connectivityManager.getNetworkCapabilities(network)
            if (caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                validNetworks.add(network)
                _isOnline.value = true
            }
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            if (hasInternet) {
                validNetworks.add(network)
            } else {
                validNetworks.remove(network)
            }
            _isOnline.value = validNetworks.isNotEmpty() || computeCurrentOnlineState()
        }

        override fun onLost(network: Network) {
            validNetworks.remove(network)
            _isOnline.value = validNetworks.isNotEmpty() || computeCurrentOnlineState()
        }

        override fun onUnavailable() {
            validNetworks.clear()
            _isOnline.value = computeCurrentOnlineState()
        }
    }

    init {
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching {
            connectivityManager.registerNetworkCallback(request, networkCallback)
        }
    }

    fun checkNow(): Boolean {
        val online = computeCurrentOnlineState()
        _isOnline.value = online
        return online
    }

    fun stop() {
        runCatching {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        }
    }

    private fun computeCurrentOnlineState(): Boolean {
        return runCatching {
            val active = connectivityManager.activeNetwork ?: return false
            val caps = connectivityManager.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }
}
