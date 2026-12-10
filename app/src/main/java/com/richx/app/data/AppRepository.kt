package com.richx.app.data

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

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

    suspend fun setArtworkBackground(enabled: Boolean) = update { it.copy(showArtworkBackground = enabled) }

    suspend fun setFreezeGifs(enabled: Boolean) = update { it.copy(freezeGifs = enabled) }

    suspend fun setFreezeGifsEverywhere(allScreens: Boolean) = update { it.copy(freezeGifsEverywhere = allScreens) }

    suspend fun setProfileBannerBackground(enabled: Boolean) = update { it.copy(profileBannerBackground = enabled) }

    suspend fun upsertAppIntegration(integration: AppIntegration) = update { data ->
        val list = data.appIntegrations.toMutableList()
        val index = list.indexOfFirst { it.packageName == integration.packageName }
        if (index >= 0) list[index] = integration else list += integration
        data.copy(appIntegrations = list)
    }

    suspend fun removeAppIntegration(packageName: String) = update { data ->
        data.copy(appIntegrations = data.appIntegrations.filterNot { it.packageName == packageName })
    }

    suspend fun updateYouTube(transform: (YouTubeIntegration) -> YouTubeIntegration) = update { data ->
        data.copy(youtube = transform(data.youtube))
    }

    suspend fun setLightTheme(light: Boolean) = update { it.copy(lightTheme = light) }

    suspend fun exportBackup(uri: Uri, data: AppData): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val mediaDir = File(context.filesDir, "media").canonicalFile
            val included = LinkedHashMap<String, File>()

            fun bundle(value: String): String {
                val path = when {
                    value.startsWith("file://") -> Uri.parse(value).path
                    value.startsWith("/") -> value
                    else -> null
                } ?: return value
                val file = File(path).canonicalFile
                if (file.parentFile != mediaDir || !file.isFile) return value
                included[file.name] = file
                return "richx-media:${file.name}"
            }

            val bundled = data.copy(
                presets = data.presets.map {
                    it.copy(
                        largeImage = bundle(it.largeImage),
                        smallImage = bundle(it.smallImage),
                        cardImageUrl = bundle(it.cardImageUrl)
                    )
                }
            )
            context.contentResolver.openOutputStream(uri)?.use { output: OutputStream ->
                ZipOutputStream(output).use { zip ->
                    zip.putNextEntry(ZipEntry("data.json"))
                    zip.write(json.encodeToString(bundled).toByteArray())
                    zip.closeEntry()
                    included.forEach { (name, file) ->
                        zip.putNextEntry(ZipEntry("media/$name"))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            } ?: error("Não foi possível abrir o arquivo")
        }
    }

    suspend fun importBackup(uri: Uri): AppData = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Não foi possível ler o arquivo")
        val decoded = if (bytes.size >= 2 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()) {
            readZipBackup(bytes)
        } else {
            json.decodeFromString<AppData>(bytes.toString(Charsets.UTF_8))
        }
        val normalized = normalize(decoded)
        context.richxStore.edit { prefs -> prefs[key] = json.encodeToString(normalized) }
        normalized
    }

    private fun readZipBackup(bytes: ByteArray): AppData {
        val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
        val media = mutableMapOf<String, File>()
        var dataJson: String? = null
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                when {
                    entry.name == "data.json" && !entry.isDirectory -> {
                        dataJson = zip.readBytes().toString(Charsets.UTF_8)
                    }
                    entry.name.startsWith("media/") && !entry.isDirectory -> {
                        val name = File(entry.name).name
                        if (name.isNotBlank()) {
                            val ext = name.substringAfterLast('.', "bin").take(8)
                            val target = File(mediaDir, "${UUID.randomUUID()}.$ext")
                            target.outputStream().use { zip.copyTo(it) }
                            media[name] = target
                        }
                    }
                }
                zip.closeEntry()
            }
        }
        val jsonText = dataJson ?: error("Backup sem data.json")
        val decoded = json.decodeFromString<AppData>(jsonText)

        fun restore(value: String): String {
            if (!value.startsWith("richx-media:")) return value
            val file = media[value.removePrefix("richx-media:")] ?: return ""
            return Uri.fromFile(file).toString()
        }

        return decoded.copy(
            presets = decoded.presets.map {
                it.copy(
                    largeImage = restore(it.largeImage),
                    smallImage = restore(it.smallImage),
                    cardImageUrl = restore(it.cardImageUrl)
                )
            }
        )
    }

    private fun normalize(decoded: AppData): AppData {
        val accounts = decoded.accounts.distinctBy { it.id }.filter { it.id.isNotBlank() }
        val presets = decoded.presets.distinctBy { it.id }.filter { it.id.isNotBlank() }
        val activeAccount = decoded.activeAccountId
            ?.takeIf { id -> accounts.any { it.id == id } }
            ?: accounts.firstOrNull()?.id
        val activePreset = decoded.activePresetId
            ?.takeIf { id -> presets.any { it.id == id } }
        return decoded.copy(
            accounts = accounts,
            presets = presets,
            activeAccountId = activeAccount,
            activePresetId = activePreset,
            enabled = decoded.enabled && activeAccount != null && activePreset != null,
            onboarded = true
        )
    }
}
