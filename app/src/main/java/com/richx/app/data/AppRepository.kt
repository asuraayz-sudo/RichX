package com.richx.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.richxStore by preferencesDataStore(name = "richx_store")

class AppRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    private val key = stringPreferencesKey("app_data")

    val data: Flow<AppData> = context.richxStore.data.map { prefs ->
        prefs[key]?.let { raw ->
            runCatching { json.decodeFromString<AppData>(raw) }.getOrNull()
        } ?: AppData()
    }

    suspend fun update(transform: (AppData) -> AppData) {
        context.richxStore.edit { prefs ->
            val current = prefs[key]?.let { raw ->
                runCatching { json.decodeFromString<AppData>(raw) }.getOrNull()
            } ?: AppData()
            prefs[key] = json.encodeToString(transform(current))
        }
    }

    suspend fun setEnabled(enabled: Boolean, startedAt: Long? = null) = update {
        it.copy(
            enabled = enabled,
            presenceStartedAt = if (enabled) (startedAt ?: it.presenceStartedAt ?: System.currentTimeMillis()) else null
        )
    }

    suspend fun setActivePreset(id: String) = update {
        it.copy(activePresetId = id, enabled = true, presenceStartedAt = System.currentTimeMillis())
    }

    suspend fun setActiveAccount(id: String) = update {
        it.copy(activeAccountId = id)
    }

    suspend fun upsertPreset(preset: Preset) = update { data ->
        val existing = data.presets.indexOfFirst { it.id == preset.id }
        val list = if (existing >= 0) data.presets.toMutableList().also { it[existing] = preset } else data.presets + preset
        data.copy(presets = list, activePresetId = if (data.activePresetId == preset.id) preset.id else data.activePresetId)
    }

    suspend fun deletePreset(id: String) = update { data ->
        data.copy(
            presets = data.presets.filterNot { it.id == id },
            activePresetId = if (data.activePresetId == id) null else data.activePresetId,
            enabled = if (data.activePresetId == id) false else data.enabled
        )
    }

    suspend fun addAccount(account: Account): Boolean {
        var added = false
        update { data ->
            if (data.accounts.any { it.id == account.id }) return@update data
            added = true
            data.copy(
                accounts = data.accounts + account,
                activeAccountId = data.activeAccountId ?: account.id
            )
        }
        return added
    }

    suspend fun updateAccount(account: Account) = update { data ->
        data.copy(accounts = data.accounts.map { if (it.id == account.id) account.copy(token = it.token) else it })
    }

    suspend fun removeAccount(id: String) = update { data ->
        val remaining = data.accounts.filterNot { it.id == id }
        val activeRemoved = data.activeAccountId == id || data.activeAccount == null
        data.copy(
            accounts = remaining,
            activeAccountId = if (activeRemoved) remaining.firstOrNull()?.id else data.activeAccountId,
            enabled = if (remaining.isEmpty()) false else data.enabled
        )
    }

    suspend fun setTilt(enabled: Boolean) = update { it.copy(tilt3d = enabled) }

    suspend fun setLightTheme(light: Boolean) = update { it.copy(lightTheme = light) }

    suspend fun setOnboarded(onboarded: Boolean) = update { it.copy(onboarded = onboarded) }

    suspend fun importData(raw: String): AppData {
        val decoded = json.decodeFromString<AppData>(raw)
        val accounts = decoded.accounts.distinctBy { it.id }.filter { it.id.isNotBlank() }
        val presets = decoded.presets.distinctBy { it.id }.filter { it.id.isNotBlank() }
        val activeAccount = decoded.activeAccountId
            ?.takeIf { id -> accounts.any { it.id == id } }
            ?: accounts.firstOrNull()?.id
        val activePreset = decoded.activePresetId
            ?.takeIf { id -> presets.any { it.id == id } }
        val imported = decoded.copy(
            accounts = accounts,
            presets = presets,
            activeAccountId = activeAccount,
            activePresetId = activePreset,
            enabled = decoded.enabled && activeAccount != null && activePreset != null,
            onboarded = true
        )
        context.richxStore.edit { prefs -> prefs[key] = json.encodeToString(imported) }
        return imported
    }
}
