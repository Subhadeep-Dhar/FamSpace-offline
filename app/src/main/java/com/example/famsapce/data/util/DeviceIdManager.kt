package com.example.famsapce.data.util

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

object DeviceIdManager {

    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "device_settings")
    private val DEVICE_ID_KEY = stringPreferencesKey("device_id")

    suspend fun getOrCreateDeviceId(context: Context): String {
        val deviceIdFlow = context.dataStore.data.map {
            it[DEVICE_ID_KEY]
        }
        val existingId = deviceIdFlow.first()

        return if (existingId != null) {
            existingId
        } else {
            val newId = UUID.randomUUID().toString()
            context.dataStore.edit {
                it[DEVICE_ID_KEY] = newId
            }
            newId
        }
    }
}
