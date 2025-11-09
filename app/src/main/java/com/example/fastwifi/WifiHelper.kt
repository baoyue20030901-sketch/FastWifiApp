package com.example.fastwifi

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkRequest
import android.net.wifi.ScanResult
import android.net.wifi.WifiConfiguration
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSpecifier
import android.os.Build
import android.util.Log

object WifiHelper {

    fun scanResultsToWifiItems(scanResults: List<ScanResult>): List<WifiItem> {
        return scanResults.map {
            val isOpen = !(it.capabilities.contains("WEP") || it.capabilities.contains("WPA"))
            WifiItem(it.SSID ?: "<hidden>", it.capabilities, it.level, isOpen)
        }.filter { it.ssid.isNotBlank() }
    }

    @SuppressLint("MissingPermission")
    fun connectLegacy(context: Context, ssid: String, password: String?) : Boolean {
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        if (!wifiManager.isWifiEnabled) wifiManager.isWifiEnabled = true

        val conf = WifiConfiguration()
        conf.SSID = "\"$ssid\""

        if (password.isNullOrEmpty()) {
            conf.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.NONE)
        } else {
            conf.preSharedKey = "\"$password\""
        }

        val netId = wifiManager.addNetwork(conf)
        if (netId == -1) return false
        wifiManager.disconnect()
        val enabled = wifiManager.enableNetwork(netId, true)
        val re = wifiManager.reconnect()
        Log.d("WifiHelper", "enabled=$enabled,reconnect=$re,netId=$netId")
        return enabled && re
    }

    @SuppressLint("MissingPermission")
    fun connectApi29Plus(context: Context, ssid: String, password: String?, onSuccess: ()->Unit, onFail: (String)->Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            onFail("API < 29 không dùng được phương pháp này")
            return
        }

        if (ssid.isEmpty()) {
            onFail("SSID trống")
            return
        }

        val specBuilder = WifiNetworkSpecifier.Builder().setSsid(ssid)
        if (!password.isNullOrEmpty()) {
            specBuilder.setWpa2Passphrase(password)
        }

        val spec = specBuilder.build()

        val request = NetworkRequest.Builder()
            .addTransportType(android.net.NetworkCapabilities.TRANSPORT_WIFI)
            .setNetworkSpecifier(spec)
            .build()

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                super.onAvailable(network)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    cm.bindProcessToNetwork(network)
                }
                onSuccess()
            }

            override fun onUnavailable() {
                super.onUnavailable()
                onFail("Không thể kết nối")
            }
        }

        cm.requestNetwork(request, callback)
    }
}
