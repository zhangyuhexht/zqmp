package com.zqmp.player.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "zqmp_prefs")

object Prefs {
  private val SERVER_URL = stringPreferencesKey("server_url")
  private val TOKEN_SEALED = stringPreferencesKey("token_sealed")
  private val LOGGED_IN = booleanPreferencesKey("logged_in")
  private val THEME_MODE = stringPreferencesKey("theme_mode")
  private val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
  private val SNAPSHOT = stringPreferencesKey("playback_snapshot")
  private val NOTIFICATION_ASKED = booleanPreferencesKey("notification_asked")

  fun serverUrl(context: Context): Flow<String> =
    context.dataStore.data.map { it[SERVER_URL] ?: "" }

  suspend fun setServerUrl(context: Context, value: String) {
    context.dataStore.edit { it[SERVER_URL] = value.trim().trimEnd('/') }
  }

  suspend fun token(context: Context): String? {
    val sealed = context.dataStore.data.first()[TOKEN_SEALED] ?: return null
    if (sealed.isEmpty()) return null
    return KeystoreVault.open(android.util.Base64.decode(sealed, android.util.Base64.NO_WRAP))
  }

  suspend fun setToken(context: Context, value: String) {
    val sealed = if (value.isEmpty()) "" else
      android.util.Base64.encodeToString(KeystoreVault.seal(value), android.util.Base64.NO_WRAP)
    context.dataStore.edit { it[TOKEN_SEALED] = sealed }
  }

  suspend fun clearToken(context: Context) {
    context.dataStore.edit { it.remove(TOKEN_SEALED) }
  }

  suspend fun loggedIn(context: Context): Boolean = context.dataStore.data.first()[LOGGED_IN] ?: false

  suspend fun setLoggedIn(context: Context, value: Boolean) {
    context.dataStore.edit { it[LOGGED_IN] = value }
  }

  fun themeMode(context: Context): Flow<String> =
    context.dataStore.data.map { it[THEME_MODE] ?: "SYSTEM" }

  suspend fun setThemeMode(context: Context, value: String) {
    context.dataStore.edit { it[THEME_MODE] = value }
  }

  fun dynamicColor(context: Context): Flow<Boolean> =
    context.dataStore.data.map { it[DYNAMIC_COLOR] ?: true }

  suspend fun setDynamicColor(context: Context, value: Boolean) {
    context.dataStore.edit { it[DYNAMIC_COLOR] = value }
  }

  suspend fun snapshot(context: Context): String? =
    context.dataStore.data.first()[SNAPSHOT]

  suspend fun setSnapshot(context: Context, json: String) {
    context.dataStore.edit { it[SNAPSHOT] = json }
  }

  suspend fun notificationAsked(context: Context): Boolean =
    context.dataStore.data.first()[NOTIFICATION_ASKED] ?: false

  suspend fun setNotificationAsked(context: Context) {
    context.dataStore.edit { it[NOTIFICATION_ASKED] = true }
  }
}