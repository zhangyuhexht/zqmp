package com.zqmp.player.core

import android.Manifest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalNetworkAccessTest {
  @Test
  fun android17RequiresLocalNetworkPermissionForPrivateHosts() {
    assertEquals(
      Manifest.permission.ACCESS_LOCAL_NETWORK,
      LocalNetworkAccess.permissionFor("https://192.168.1.95:3201", 37),
    )
  }

  @Test
  fun android16AndEarlierUseNearbyWifiPermissionForPrivateHosts() {
    assertEquals(
      Manifest.permission.NEARBY_WIFI_DEVICES,
      LocalNetworkAccess.permissionFor("https://10.0.0.8:3201", 36),
    )
    assertNull(LocalNetworkAccess.permissionFor("https://192.168.1.95:3201", 31))
  }

  @Test
  fun publicHostsDoNotRequireLocalNetworkPermission() {
    assertNull(LocalNetworkAccess.permissionFor("https://music.example.com:3201", 37))
    assertFalse(LocalNetworkAccess.isLocalHost("music.example.com"))
  }

  @Test
  fun detectsPrivateAndLocalHostBoundaries() {
    assertTrue(LocalNetworkAccess.isLocalHost("172.16.0.1"))
    assertTrue(LocalNetworkAccess.isLocalHost("172.31.255.254"))
    assertFalse(LocalNetworkAccess.isLocalHost("172.32.0.1"))
    assertTrue(LocalNetworkAccess.isLocalHost("169.254.1.2"))
    assertTrue(LocalNetworkAccess.isLocalHost("localhost"))
    assertTrue(LocalNetworkAccess.isLocalHost("nas.local"))
    assertTrue(LocalNetworkAccess.isLocalHost("::1"))
    assertTrue(LocalNetworkAccess.isLocalHost("fd00::1"))
    assertFalse(LocalNetworkAccess.isLocalHost("8.8.8.8"))
  }
}
