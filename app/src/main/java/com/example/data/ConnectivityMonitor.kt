package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

class ConnectivityMonitor(context: Context) {

    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val validatedNetworks = ConcurrentHashMap.newKeySet<Network>()

    private val _isOnline = MutableStateFlow(checkCurrentConnectivity())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            updateNetworkState(network, connectivityManager.getNetworkCapabilities(network))
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
            updateNetworkState(network, networkCapabilities)
        }

        override fun onLost(network: Network) {
            validatedNetworks.remove(network)
            recomputeOnlineState()
        }

        override fun onUnavailable() {
            validatedNetworks.clear()
            _isOnline.value = checkCurrentConnectivity()
        }
    }

    init {
        val active = connectivityManager.activeNetwork
        if (active != null && isValidated(connectivityManager.getNetworkCapabilities(active))) {
            validatedNetworks.add(active)
        }
        _isOnline.value = validatedNetworks.isNotEmpty() || checkCurrentConnectivity()

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        try {
            connectivityManager.registerNetworkCallback(request, networkCallback)
        } catch (_: SecurityException) {
            _isOnline.value = checkCurrentConnectivity()
        }
    }

    private fun updateNetworkState(network: Network, capabilities: NetworkCapabilities?) {
        if (isValidated(capabilities)) {
            validatedNetworks.add(network)
        } else {
            validatedNetworks.remove(network)
        }
        recomputeOnlineState()
    }

    private fun recomputeOnlineState() {
        // Re-verify active network as well so Airplane Mode drops register immediately
        val active = connectivityManager.activeNetwork
        if (active == null) {
            validatedNetworks.clear()
            _isOnline.value = false
            return
        }
        val activeValidated = isValidated(connectivityManager.getNetworkCapabilities(active))
        if (activeValidated) {
            validatedNetworks.add(active)
        } else {
            validatedNetworks.remove(active)
        }
        _isOnline.value = validatedNetworks.isNotEmpty()
    }

    private fun checkCurrentConnectivity(): Boolean {
        val active = connectivityManager.activeNetwork ?: return false
        return isValidated(connectivityManager.getNetworkCapabilities(active))
    }

    private fun isValidated(capabilities: NetworkCapabilities?): Boolean {
        if (capabilities == null) return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}
