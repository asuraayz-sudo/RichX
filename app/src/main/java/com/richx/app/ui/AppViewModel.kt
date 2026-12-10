package com.richx.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.richx.app.RichXApp
import com.richx.app.data.Account
import com.richx.app.data.AppData
import com.richx.app.data.AppIntegration
import com.richx.app.data.AutomationGraph
import com.richx.app.data.Preset
import com.richx.app.data.YouTubeIntegration
import com.richx.app.service.PresenceService
import com.richx.app.util.Appearance
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val richX = application as RichXApp
    private val repository = richX.repository
    private val discord = richX.discord

    val data: StateFlow<AppData> =
        repository.data.stateIn(viewModelScope, SharingStarted.Eagerly, AppData())

    val connection = discord.state
    val self = discord.self

    init {
        viewModelScope.launch {
            data.map { d ->
                (d.enabled && d.activeAccount != null && d.activePreset != null) ||
                    automationWanted(d) || integrationWanted(d)
            }
                .distinctUntilChanged()
                .collect { wanted ->
                    if (wanted) PresenceService.start(getApplication())
                }
        }
    }

    private fun integrationWanted(d: AppData): Boolean =
        d.activeAccount != null && (
            d.appIntegrations.any { it.enabled && (it.useCustomRpc || it.useNativeRpc) } ||
                (d.youtube.connected && d.youtube.enabled)
            )

    private fun startService() = PresenceService.start(getApplication())

    private suspend fun persistAccount(token: String): Account {
        val self = discord.fetchSelf(token)
        if (data.value.accounts.any { it.id == self.id }) {
            error("Essa conta já está conectada")
        }
        val account = Account(
            id = self.id,
            username = self.username,
            globalName = self.globalName,
            discriminator = self.discriminator,
            avatarHash = self.avatarHash,
            bannerHash = self.bannerHash,
            token = token
        )
        repository.addAccount(account)
        return account
    }

    fun addAccount(rawToken: String, onDone: (Result<Account>) -> Unit) {
        val token = rawToken.trim()
        if (token.isBlank()) {
            onDone(Result.failure(IllegalArgumentException("Cole o token da conta")))
            return
        }
        viewModelScope.launch {
            runCatching { persistAccount(token) }
                .onSuccess { onDone(Result.success(it)) }
                .onFailure { onDone(Result.failure(it)) }
        }
    }

    fun addAccountWithPassword(email: String, password: String, onDone: (Result<Account>) -> Unit) {
        viewModelScope.launch {
            runCatching { persistAccount(discord.loginWithPassword(email, password)) }
                .onSuccess { onDone(Result.success(it)) }
                .onFailure { onDone(Result.failure(it)) }
        }
    }

    fun verifyMfa(ticket: String, code: String, sms: Boolean, onDone: (Result<Account>) -> Unit) {
        viewModelScope.launch {
            runCatching {
                val token = if (sms) discord.loginWithSmsCode(ticket, code) else discord.loginWithTotp(ticket, code)
                persistAccount(token)
            }.onSuccess { onDone(Result.success(it)) }
                .onFailure { onDone(Result.failure(it)) }
        }
    }

    fun requestSmsCode(ticket: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            runCatching { discord.requestSmsCode(ticket) }
                .onSuccess { onDone(Result.success(Unit)) }
                .onFailure { onDone(Result.failure(it)) }
        }
    }

    fun removeAccount(id: String) {
        viewModelScope.launch {
            repository.removeAccount(id)
        }
    }

    private fun automationWanted(data: AppData): Boolean =
        data.automation.enabled && data.automation.autoStart &&
            data.automation.links.isNotEmpty() && data.activeAccount != null

    fun switchAccount(id: String) {
        viewModelScope.launch {
            repository.setActiveAccount(id)
            if (data.value.enabled || automationWanted(data.value)) startService()
        }
    }

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setEnabled(enabled)
            if (enabled || automationWanted(data.value)) startService()
        }
    }

    fun stopPresence() {
        viewModelScope.launch {
            repository.setEnabled(false)
            if (automationWanted(data.value)) startService()
        }
    }

    fun applyPreset(id: String) {
        viewModelScope.launch {
            repository.setActivePreset(id)
            startService()
        }
    }

    fun savePreset(preset: Preset, activate: Boolean = false) {
        viewModelScope.launch {
            repository.upsertPreset(preset)
            if (activate) {
                repository.setActivePreset(preset.id)
                startService()
            }
        }
    }

    fun saveAutomation(graph: AutomationGraph) {
        viewModelScope.launch {
            repository.update { it.copy(automation = graph) }
            if (graph.enabled && graph.autoStart && graph.links.isNotEmpty() && data.value.activeAccount != null) {
                startService()
            }
        }
    }

    fun deletePreset(id: String) {
        viewModelScope.launch {
            repository.deletePreset(id)
        }
    }

    fun setTilt(enabled: Boolean) {
        viewModelScope.launch { repository.setTilt(enabled) }
    }

    fun setArtworkBackground(enabled: Boolean) {
        viewModelScope.launch { repository.setArtworkBackground(enabled) }
    }

    fun setFreezeGifs(enabled: Boolean) {
        viewModelScope.launch { repository.setFreezeGifs(enabled) }
    }

    fun setFreezeGifsEverywhere(allScreens: Boolean) {
        viewModelScope.launch { repository.setFreezeGifsEverywhere(allScreens) }
    }

    fun setProfileBannerBackground(enabled: Boolean) {
        viewModelScope.launch { repository.setProfileBannerBackground(enabled) }
    }

    fun saveAppIntegration(integration: AppIntegration) {
        viewModelScope.launch {
            repository.upsertAppIntegration(integration)
            PresenceService.start(getApplication())
        }
    }

    fun removeAppIntegration(packageName: String) {
        viewModelScope.launch { repository.removeAppIntegration(packageName) }
    }

    fun updateYouTube(transform: (YouTubeIntegration) -> YouTubeIntegration) {
        viewModelScope.launch {
            repository.updateYouTube(transform)
            PresenceService.start(getApplication())
        }
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun setLightTheme(light: Boolean) {
        Appearance.setLight(getApplication(), light)
        appScope.launch { repository.setLightTheme(light) }
    }

    fun exportBackup(uri: Uri, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.exportBackup(uri, data.value))
        }
    }

    fun importBackup(uri: Uri, onResult: (Result<AppData>) -> Unit) {
        viewModelScope.launch {
            val result = runCatching { repository.importBackup(uri) }
            result.onSuccess { imported ->
                Appearance.setLight(getApplication(), imported.lightTheme)
                if (imported.enabled) PresenceService.start(getApplication())
            }
            onResult(result)
        }
    }
}
