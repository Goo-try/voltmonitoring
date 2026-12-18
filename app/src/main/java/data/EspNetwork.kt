package com.example.voltmonitoring.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities

object EspNetwork {

    private const val ESP_IP_PREFIX = "192.168.4."

    //    Поиск адреса есп32
    fun findEspNetwork(context: Context): Network? {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return null
        for (network in cm.allNetworks) {
            val caps = cm.getNetworkCapabilities(network) ?: continue
            if (!caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) continue

            val linkProps = cm.getLinkProperties(network) ?: continue
            val inEspSubnet = linkProps.linkAddresses.any { linkAddress ->
                linkAddress.address.hostAddress?.startsWith(ESP_IP_PREFIX) == true
            }
            if (inEspSubnet) return network
        }
        return null
    }

    fun bind(context: Context, network: Network): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        return cm.bindProcessToNetwork(network)
    }

    fun unbind(context: Context) {
        context.getSystemService(ConnectivityManager::class.java)?.bindProcessToNetwork(null)
    }
}