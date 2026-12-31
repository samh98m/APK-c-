package com.saleserp.android.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.masterPrefsDataStore by preferencesDataStore(name = "master_sync_settings")

data class MasterSyncSettings(
    val masterIp: String = "192.168.1.100",
    val masterPort: String = "5050",
    val protocol: String = "http",
    val databaseName: String = "cheese_db",
    val deviceName: String = "هاتف المندوب (أندرويد)",
    val autoSyncOnLan: Boolean = true
) {
    fun baseUrl(): String = "$protocol://${masterIp.trim()}:${masterPort.trim()}"
}

class MasterIpSettingsStore(private val context: Context) {
    private object Keys {
        val MASTER_IP = stringPreferencesKey("master_ip")
        val MASTER_PORT = stringPreferencesKey("master_port")
        val PROTOCOL = stringPreferencesKey("protocol")
        val DATABASE_NAME = stringPreferencesKey("database_name")
        val DEVICE_NAME = stringPreferencesKey("device_name")
        val AUTO_SYNC_LAN = booleanPreferencesKey("auto_sync_lan")
    }

    val settingsFlow: Flow<MasterSyncSettings> = context.masterPrefsDataStore.data.map { prefs ->
        MasterSyncSettings(
            masterIp = prefs[Keys.MASTER_IP] ?: "192.168.1.100",
            masterPort = prefs[Keys.MASTER_PORT] ?: "5050",
            protocol = prefs[Keys.PROTOCOL] ?: "http",
            databaseName = prefs[Keys.DATABASE_NAME] ?: "cheese_db",
            deviceName = prefs[Keys.DEVICE_NAME] ?: "هاتف المندوب (أندرويد)",
            autoSyncOnLan = prefs[Keys.AUTO_SYNC_LAN] ?: true
        )
    }

    suspend fun current(): MasterSyncSettings = settingsFlow.first()

    suspend fun save(next: MasterSyncSettings) {
        context.masterPrefsDataStore.edit { prefs ->
            prefs[Keys.MASTER_IP] = next.masterIp.trim()
            prefs[Keys.MASTER_PORT] = next.masterPort.trim()
            prefs[Keys.PROTOCOL] = next.protocol.trim()
            prefs[Keys.DATABASE_NAME] = next.databaseName.trim()
            prefs[Keys.DEVICE_NAME] = next.deviceName.trim()
            prefs[Keys.AUTO_SYNC_LAN] = next.autoSyncOnLan
        }
    }
}