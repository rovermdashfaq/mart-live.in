package com.mart.live.util

import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Locale

object NetworkUtils {
    fun getLocalWifiIp(): String {
        return try {
            NetworkInterface.getNetworkInterfaces()
                ?.toList()
                .orEmpty()
                .filter {
                    val name = it.name.lowercase(Locale.ROOT)
                    name.startsWith("wlan") || name.startsWith("ap") || name.startsWith("swlan")
                }
                .flatMap { it.inetAddresses?.toList().orEmpty() }
                .firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
                ?.hostAddress
                ?: "No Wi-Fi"
        } catch (_: Throwable) {
            "No Wi-Fi"
        }
    }

    fun formatDuration(totalSeconds: Long): String {
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    fun isValidIpOrHost(input: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return false
        return trimmed.matches(Regex("^[a-zA-Z0-9._-]+$"))
    }
}
