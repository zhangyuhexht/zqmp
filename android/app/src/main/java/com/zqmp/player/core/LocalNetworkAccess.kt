package com.zqmp.player.core

import android.Manifest
import android.annotation.SuppressLint
import java.net.InetAddress
import java.net.URI

object LocalNetworkAccess {
  @SuppressLint("InlinedApi")
  fun permissionFor(serverUrl: String, sdkInt: Int): String? {
    if (sdkInt < 33) return null
    val host = runCatching { URI(serverUrl).host }.getOrNull() ?: return null
    if (!isLocalHost(host)) return null
    return if (sdkInt >= 37) Manifest.permission.ACCESS_LOCAL_NETWORK else Manifest.permission.NEARBY_WIFI_DEVICES
  }

  fun isLocalHost(host: String): Boolean {
    val value = host.trim().removePrefix("[").removeSuffix("]").lowercase()
    if (value == "localhost" || value.endsWith(".local") || value.endsWith(".lan")) return true

    val ipv4 = value.split(".")
    if (ipv4.size == 4 && ipv4.all { it.toIntOrNull()?.let { value -> value in 0..255 } == true }) {
      val a = ipv4[0].toInt()
      val b = ipv4[1].toInt()
      return a == 127 || a == 10 || a == 0 ||
        (a == 169 && b == 254) ||
        (a == 172 && b in 16..31) ||
        (a == 192 && b == 168)
    }

    if (!value.contains(':')) return false
    val address = runCatching { InetAddress.getByName(value) }.getOrNull() ?: return false
    val bytes = address.address
    return address.isLoopbackAddress || address.isLinkLocalAddress || address.isSiteLocalAddress ||
      (bytes.size == 16 && (bytes[0].toInt() and 0xfe) == 0xfc)
  }
}
