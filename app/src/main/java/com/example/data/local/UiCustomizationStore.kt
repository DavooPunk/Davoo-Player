package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.UiCustomizationConfig
import com.example.model.UiCustomizationJson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.uiCustomizationDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "davoo_ui_customization"
)

class UiCustomizationStore(private val context: Context) {

    val configFlow: Flow<UiCustomizationConfig> = context.uiCustomizationDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                emit(emptyPreferences())
            }
        }
        .map { prefs ->
            val rawJson = prefs[KEY_UI_CUSTOMIZATION_JSON]
            if (rawJson.isNullOrBlank()) {
                null
            } else {
                UiCustomizationJson.decodeOrDefault(rawJson)
            }
        }
        .let { mapped ->
            mapped.map { decoded ->
                decoded ?: UiCustomizationConfig()
            }
        }

    suspend fun hasStoredConfig(): Boolean {
        return runCatching {
            val prefs = context.uiCustomizationDataStore.data
                .catch { emit(emptyPreferences()) }
                .first()
            !prefs[KEY_UI_CUSTOMIZATION_JSON].isNullOrBlank()
        }.getOrDefault(false)
    }

    suspend fun readOnce(): UiCustomizationConfig {
        return configFlow.first()
    }

    suspend fun save(config: UiCustomizationConfig) {
        val clean = config.sanitized()
        val serialized = UiCustomizationJson.exportJson(clean)
        runCatching {
            context.uiCustomizationDataStore.edit { prefs ->
                prefs[KEY_UI_CUSTOMIZATION_JSON] = serialized
            }
        }
    }

    suspend fun resetToDefaults() {
        save(UiCustomizationConfig())
    }

    companion object {
        private val KEY_UI_CUSTOMIZATION_JSON = stringPreferencesKey("ui_customization_json")
    }
}
