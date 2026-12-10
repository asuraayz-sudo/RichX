package com.richx.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.widget.Toast
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.richx.app.MainActivity
import com.richx.app.R
import com.richx.app.RichXApp
import com.richx.app.data.Account
import com.richx.app.data.AppData
import com.richx.app.data.AutomationNode
import com.richx.app.data.Preset
import com.richx.app.lyrics.LyricsRepository
import com.richx.app.discord.PresenceActivity
import com.richx.app.util.AppLog
import com.richx.app.discord.DEFAULT_RICHX_APP_ID
import com.richx.app.discord.DiscordManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PresenceService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var app: RichXApp
    private var dataJob: Job? = null
    private var stateJob: Job? = null
    private var mediaJob: Job? = null
    private var automationJob: Job? = null
    private var lyricsJob: Job? = null
    private var appliedAccount: Account? = null
    private var appliedPreset: Preset? = null
    private var appliedStartedAt = 0L
    private var lyricsOverrideActive = false
    private var lyricsLastLine: String? = null
    private var lyricsTrackKey: String? = null
    private var lyricsMissingKey: String? = null
    private var lastSignature: String? = null
    private var lastAutomationKey: String? = null
    private var lastAutomationAt = 0L
    private var automationRetryJob: Job? = null
    private var automationClearJob: Job? = null
    private var presenceStopping = false
    private var integrationJob: Job? = null
    private var integrationKey: String? = null
    private var automationTarget: String? = null
    private var automationTargetActivityKey: String? = null
    private var snapshot: AppData = AppData()
    private var foregroundStarted = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        app = application as RichXApp
        AppLog.d("SVC", "PresenceService iniciado")
        createChannel()
        goForeground(buildNotification("Iniciando…", "Conectando ao Discord"))
        stateJob = scope.launch {
            app.discord.state.collectLatest { state ->
                updateNotification(state)
            }
        }
        dataJob = scope.launch {
            app.repository.data.collectLatest { data ->
                snapshot = data
                sync(data)
                evaluateAutomation(app.discord.accountActivities.value)
            }
        }
        automationJob = scope.launch {
            app.discord.accountActivities.collect { activities -> evaluateAutomation(activities) }
        }
        lyricsJob = scope.launch {
            while (isActive) {
                runCatching { syncLyrics() }
                kotlinx.coroutines.delay(4_100L)
            }
        }
        integrationJob = scope.launch {
            while (isActive) {
                runCatching { tickIntegrations() }
                kotlinx.coroutines.delay(2_000L)
            }
        }
    }

    private data class AutoMatch(
        val event: AutomationNode,
        val activity: PresenceActivity,
        val priority: Int,
        val label: String
    )

    private fun evaluateAutomation(source: List<PresenceActivity>) {
        val activities = source.filterNot { it.own }
        val graph = snapshot.automation
        if (activities.isEmpty()) {
            lastAutomationKey = null
            scheduleAutomationClear()
            return
        }
        cancelAutomationClear()
        if (!graph.enabled) {
            scheduleAutomationClear()
            return
        }
        if (graph.links.isEmpty()) {
            AppLog.d("AUTO", "fluxo tem eventos mas nenhuma conexão")
            scheduleAutomationClear()
            return
        }
        val events = graph.nodes.filter { it.isEvent }
        if (events.isEmpty()) return
        val activityKey = activities.joinToString(";") {
            "${it.type}|${it.name}|${it.details}|${it.state}|${it.cardName}"
        }
        if (snapshot.enabled && snapshot.activePresetId != null &&
            snapshot.activePresetId == automationTarget && activityKey == automationTargetActivityKey
        ) return
        AppLog.d(
            "AUTO",
            "avaliando · " + activities.joinToString(" / ") {
                "tipo=${it.type} nome='${it.name}' card='${it.cardName}' detalhes='${it.details}' estado='${it.state}'"
            }
        )
        val matches = mutableListOf<AutoMatch>()
        for (event in events) {
            val conditionsLog = event.conditions.joinToString(", ") {
                "${it.field}='${it.text}'${if (it.exact) " (=)" else ""}"
            }.ifBlank { "sem condições" }
            val typed = activities.filter { it.type == event.activityType }
            val activity = typed.firstOrNull { eventMatches(event, it) }
                ?: activities.firstOrNull { eventMatches(event, it) }
            if (activity == null) {
                AppLog.d("AUTO", "evento ${event.id.take(6)} tipo=${event.activityType} sem match · $conditionsLog")
                continue
            }
            val (priority, label) = eventPriority(event)
            AppLog.d("AUTO", "evento ${event.id.take(6)} casou · prioridade=$label · $conditionsLog")
            matches += AutoMatch(event, activity, priority, label)
        }
        matches.sortWith(
            compareByDescending<AutoMatch> { it.priority }
                .thenBy { it.event.y }
                .thenBy { it.event.x }
        )
        for (match in matches) {
            val event = match.event
            val activity = match.activity
            val target = graph.links
                .filter { it.from == event.id }
                .mapNotNull { link ->
                    graph.nodes.firstOrNull { it.id == link.to && !it.isEvent && !it.isLyrics }?.presetId
                }
                .firstOrNull { id -> snapshot.presets.any { it.id == id } }
            if (target == null) {
                AppLog.d("AUTO", "evento ${event.id.take(6)} casou mas sem RPC de destino")
                continue
            }
            val key = "$activityKey|${event.id}|$target"
            if (key == lastAutomationKey) {
                cancelAutomationClear()
                return
            }
            if (snapshot.enabled && target == snapshot.activePresetId) {
                lastAutomationKey = key
                cancelAutomationClear()
                return
            }
            val now = System.currentTimeMillis()
            if (now - lastAutomationAt < 1_000L) {
                if (automationRetryJob?.isActive != true) {
                    automationRetryJob = scope.launch {
                        kotlinx.coroutines.delay(1_000L)
                        evaluateAutomation(app.discord.accountActivities.value)
                    }
                }
                return
            }
            lastAutomationAt = now
            lastAutomationKey = key
            cancelAutomationClear()
            automationTarget = target
            automationTargetActivityKey = activityKey
            AppLog.d("AUTO", "RPC casou · ${match.label} · ${activity.name} (${activity.cardName}) → $target")
            scope.launch { app.repository.setActivePreset(target) }
            return
        }
        scheduleAutomationClear()
    }

    private fun scheduleAutomationClear() {
        if (automationTarget == null) return
        if (automationClearJob?.isActive == true) return
        automationClearJob = scope.launch {
            kotlinx.coroutines.delay(2_000L)
            clearAutomationPresence()
        }
    }

    private fun cancelAutomationClear() {
        automationClearJob?.cancel()
        automationClearJob = null
    }

    private fun clearAutomationPresence() {
        val target = automationTarget ?: return
        if (!snapshot.enabled || snapshot.activePresetId != target) {
            automationTarget = null
            automationTargetActivityKey = null
            lastAutomationKey = null
            return
        }
        AppLog.d("AUTO", "evento encerrado · removendo RPC automático")
        automationTarget = null
        automationTargetActivityKey = null
        lastAutomationKey = null
        presenceStopping = true
        scope.launch { app.repository.setEnabled(false) }
    }

    private fun eventPriority(event: AutomationNode): Pair<Int, String> {
        val conditions = event.conditions.filter { it.text.isNotBlank() }
        if (conditions.isEmpty()) return 0 to "sem condições"
        var priority = 0
        var label = "sem condições"
        for (condition in conditions) {
            val weight = when (condition.field) {
                "name" -> 3
                "details" -> 2
                "state" -> 1
                else -> 2
            }
            if (weight > priority) {
                priority = weight
                label = when (condition.field) {
                    "name" -> "nome"
                    "details" -> "detalhes"
                    "state" -> "estado"
                    else -> "campo antigo"
                }
            }
        }
        return priority to label
    }

    private fun eventMatches(event: AutomationNode, activity: PresenceActivity): Boolean {
        val conditions = event.conditions.filter { it.text.isNotBlank() }
        if (conditions.isEmpty()) return true
        val results = conditions.map { condition ->
            val text = condition.text.trim()
            val candidates = when (condition.field) {
                "name" -> listOf(activity.name, activity.cardName)
                "details" -> listOf(activity.details)
                "state" -> listOf(activity.state)
                else -> listOf(activity.name, activity.cardName, activity.details, activity.state)
            }
            candidates.any { value ->
                if (condition.exact) value.equals(text, ignoreCase = true)
                else value.contains(text, ignoreCase = true)
            }
        }
        return if (event.matchAll) results.all { it } else results.any { it }
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            scope.launch {
                app.repository.setEnabled(false)
                app.discord.stopAndWait()
                stopSelf()
            }
            return START_NOT_STICKY
        }
        if (!foregroundStarted) goForeground(buildNotification("Conectando…", "Preparando sua presença"))
        return START_STICKY
    }

    private fun beginStop() {
        if (lastSignature == "stopping") return
        lastSignature = "stopping"
        mediaJob?.cancel()
        mediaJob = null
        automationClearJob?.cancel()
        automationClearJob = null
        scope.launch {
            app.discord.stopAndWait()
            stopSelf()
        }
    }

    private fun sync(data: AppData) {
        val account = data.activeAccount
        val preset = data.activePreset
        val monitorIntegrations = data.appIntegrations.any { it.enabled && (it.useCustomRpc || it.useNativeRpc) } ||
            (data.youtube.connected && data.youtube.enabled)
        val monitorAutomation = (data.automation.enabled && data.automation.autoStart &&
            data.automation.links.isNotEmpty() && account != null) || (monitorIntegrations && account != null)
        if (!data.enabled) {
            mediaJob?.cancel()
            mediaJob = null
            if (monitorAutomation && account != null) {
                val signature = "monitor:${account.id}:${account.token.hashCode()}"
                if (signature != lastSignature) {
                    lastSignature = signature
                    goForeground(buildNotification("Automação ativa", "Aguardando um evento para iniciar o RPC"))
                    scope.launch {
                        app.discord.stopAndWait()
                        app.discord.monitor(account)
                    }
                }
                return
            }
            beginStop()
            return
        }
        if (account == null || preset == null) {
            if (monitorIntegrations && account != null) {
                val signature = "monitor:${account.id}:${account.token.hashCode()}"
                if (signature != lastSignature) {
                    lastSignature = signature
                    goForeground(buildNotification("Integrações ativas", "Aguardando um app ou vídeo para iniciar o RPC"))
                    scope.launch {
                        app.discord.stopAndWait()
                        app.discord.monitor(account)
                    }
                }
                return
            }
            beginStop()
            return
        }
        val signature = "${account.id}:${account.token.hashCode()}:${preset.id}:${preset.hashCode()}:${data.presenceStartedAt}"
        if (signature == lastSignature) return
        lastSignature = signature
        presenceStopping = false
        mediaJob?.cancel()
        mediaJob = null
        scope.launch {
            AppLog.d("RPC", "preset='" + preset.name + "' large='" + preset.largeImage.take(160) + "' small='" + preset.smallImage.take(160) + "'")
            val appId = preset.appId.trim().takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
                ?: DEFAULT_RICHX_APP_ID
            val effective = preset.copy(appId = appId)
            val resolved = withContext(Dispatchers.IO) {
                app.discord.resolvePresetAssets(effective, account.token, appId)
            }
            AppLog.d("RPC", "resolvido large='" + resolved.largeImage.take(160) + "' small='" + resolved.smallImage.take(160) + "'")
            if (!snapshot.enabled || presenceStopping) return@launch
            val mediaMode = effective.activityType in 2..3 && effective.mediaDurationSeconds > 0
            val startedAt = if (mediaMode) System.currentTimeMillis()
                else data.presenceStartedAt ?: System.currentTimeMillis()
            appliedAccount = account
            appliedPreset = resolved
            appliedStartedAt = startedAt
            lyricsOverrideActive = false
            lyricsLastLine = null
            lyricsTrackKey = null
            lyricsMissingKey = null
            app.discord.apply(account, resolved, startedAt)
            AppLog.d("RPC", "presença enviada")
            warnIfImagesFailed(effective, resolved)

            if (mediaMode && !effective.holdMediaProgress) {
                mediaJob = scope.launch {
                    val durationMs = effective.mediaDurationSeconds * 1000L
                    while (isActive) {
                        kotlinx.coroutines.delay(durationMs)
                        if (!snapshot.enabled || presenceStopping) break
                        app.discord.apply(account, resolved, System.currentTimeMillis())
                    }
                }
            }
        }
    }

    private suspend fun tickIntegrations() {
        val data = snapshot
        val account = data.activeAccount ?: return
        val appActive = data.appIntegrations.any { it.enabled && (it.useCustomRpc || it.useNativeRpc) }
        val ytActive = data.youtube.connected && data.youtube.enabled
        if (!appActive && !ytActive) {
            if (integrationKey != null) clearIntegration(account, data)
            return
        }

        if (ytActive) {
            val yt = resolveYouTube()
            if (yt != null) {
                val key = "yt|${yt.title}|${yt.channel}|${yt.duration}"
                if (key != integrationKey) {
                    integrationKey = key
                    val now = System.currentTimeMillis()
                    val preset = Preset(
                        id = "__youtube__",
                        name = "YouTube",
                        activityName = "YouTube",
                        activityType = 3,
                        details = yt.title.take(128),
                        state = yt.channel.take(128),
                        largeImage = if (data.youtube.useChannelIcon) yt.art else "",
                        largeText = "YouTube",
                        showElapsed = false,
                        mediaDurationSeconds = (yt.duration / 1000L).toInt(),
                        holdMediaProgress = true
                    )
                    app.discord.apply(account, preset, now - yt.position)
                    AppLog.d("INTEG", "YouTube · ${yt.title.take(48)}")
                }
                return
            }
        }

        if (!appActive) {
            if (integrationKey != null) clearIntegration(account, data)
            return
        }
        val foreground = foregroundPackage()
        val integration = data.appIntegrations.firstOrNull {
            it.enabled && it.packageName == foreground && (it.useCustomRpc || it.useNativeRpc)
        }
        if (integration == null) {
            val key = integrationKey
            if (key != null && !key.startsWith("yt|")) clearIntegration(account, data)
            return
        }
        val custom = if (integration.useCustomRpc) data.presets.firstOrNull { it.id == integration.customPresetId } else null
        val mode = if (custom != null) "custom:${custom.id}" else if (integration.useNativeRpc) "native" else null
        if (mode == null) {
            if (integrationKey != null) clearIntegration(account, data)
            return
        }
        val key = "app|${integration.packageName}|$mode"
        if (key == integrationKey) return
        integrationKey = key
        val now = System.currentTimeMillis()
        if (custom != null) {
            val appId = custom.appId.trim().takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
                ?: DEFAULT_RICHX_APP_ID
            val resolved = withContext(Dispatchers.IO) {
                app.discord.resolvePresetAssets(custom.copy(appId = appId), account.token, appId)
            }
            app.discord.apply(account, resolved, now)
            AppLog.d("INTEG", "app ${integration.label} · preset ${custom.name}")
        } else {
            val native = Preset(
                id = "__native_${integration.packageName}",
                name = integration.label,
                activityName = integration.label.ifBlank { integration.packageName },
                activityType = 0,
                details = "",
                state = "",
                largeText = integration.label.take(128),
                showElapsed = true
            )
            app.discord.apply(account, native, now)
            AppLog.d("INTEG", "app ${integration.label} · RPC nativo")
        }
    }

    private suspend fun clearIntegration(account: Account, data: AppData) {
        integrationKey = null
        val base = data.activePreset
        if (data.enabled && base != null) {
            app.discord.apply(account, base, data.presenceStartedAt ?: System.currentTimeMillis())
        } else {
            app.discord.stopAndWait()
            app.discord.monitor(account)
        }
        AppLog.d("INTEG", "RPC da integração removido")
    }

    private fun foregroundPackage(): String? {
        val manager = getSystemService(UsageStatsManager::class.java) ?: return null
        val end = System.currentTimeMillis()
        val events = runCatching { manager.queryEvents(end - 10_000L, end) }.getOrNull() ?: return null
        val event = UsageEvents.Event()
        var latest: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            ) {
                latest = event.packageName
            }
        }
        return latest
    }

    @Suppress("DEPRECATION")
    private fun resolveYouTube(): YouTubeState? {
        val manager = getSystemService(MediaSessionManager::class.java) ?: return null
        val component = ComponentName(this, RichXNotificationListener::class.java)
        val sessions = runCatching { manager.getActiveSessions(component) }.getOrNull() ?: return null
        val controller = sessions.firstOrNull { it.packageName == "com.google.android.youtube" } ?: return null
        val playback = controller.playbackState ?: return null
        if (playback.state != PlaybackState.STATE_PLAYING) return null
        val metadata = controller.metadata ?: return null
        val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: return null
        val channel = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: "YouTube"
        var duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION)
        if (duration <= 0) duration = 0
        val elapsed = if (playback.lastPositionUpdateTime > 0) {
            System.currentTimeMillis() - playback.lastPositionUpdateTime
        } else 0L
        var position = playback.position + (elapsed * playback.playbackSpeed).toLong().coerceAtLeast(0)
        if (position < 0) position = 0
        if (duration > 0) position = position.coerceAtMost(duration)
        val art = metadata.getString(MediaMetadata.METADATA_KEY_ART_URI)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
            ?: ""
        return YouTubeState(title, channel, duration, position, art)
    }

    private data class YouTubeState(
        val title: String,
        val channel: String,
        val duration: Long,
        val position: Long,
        val art: String
    )

    private suspend fun syncLyrics() {
        val data = snapshot
        if (integrationKey != null || !data.enabled || !data.automation.enabled || presenceStopping) {
            lyricsOverrideActive = false
            lyricsLastLine = null
            lyricsTrackKey = null
            lyricsMissingKey = null
            return
        }
        val account = appliedAccount ?: return
        val base = appliedPreset ?: return
        val activeId = data.activePresetId ?: run { restoreLyrics(); return }
        if (base.id != activeId) {
            restoreLyrics()
            return
        }
        val graph = data.automation
        val activities = app.discord.accountActivities.value
            .filter { !it.own && it.type == 2 && it.details.isNotBlank() }
        var chosenLyrics: AutomationNode? = null
        var chosenActivity: PresenceActivity? = null
        var bestAt = Long.MIN_VALUE
        for (link in graph.links) {
            val rpc = graph.nodes.firstOrNull { it.id == link.from } ?: continue
            if (rpc.isEvent || rpc.isLyrics || rpc.presetId != activeId) continue
            val lyrics = graph.nodes.firstOrNull { it.id == link.to && it.isLyrics } ?: continue
            for (eventLink in graph.links) {
                if (eventLink.to != rpc.id) continue
                val event = graph.nodes.firstOrNull { it.id == eventLink.from } ?: continue
                if (!event.isEvent || !event.lyricsEnabled || event.activityType != 2) continue
                val candidate = activities
                    .filter { eventMatches(event, it) }
                    .maxByOrNull { maxOf(it.startedAt, it.endsAt) }
                    ?: continue
                val candidateAt = maxOf(candidate.startedAt, candidate.endsAt)
                if (candidateAt >= bestAt) {
                    bestAt = candidateAt
                    chosenActivity = candidate
                    chosenLyrics = lyrics
                }
            }
        }
        val lyricsNode = chosenLyrics ?: run { restoreLyrics(); return }
        val activity = chosenActivity ?: run { restoreLyrics(); return }
        val now = System.currentTimeMillis()
        if (activity.endsAt > 0 && now > activity.endsAt + 2_000L) {
            restoreLyrics()
            return
        }
        val title = activity.details.trim()
        val artist = activity.state.trim()
        val duration = (activity.endsAt - activity.startedAt).takeIf { it in 10_000..3_600_000 } ?: 0L
        val lead = lyricsNode.lyricLeadMs.coerceIn(0, 10_000).toLong()
        val progress = if (activity.startedAt > 0) {
            (now - activity.startedAt + lead).coerceIn(0L, if (duration > 0) duration else Long.MAX_VALUE)
        } else lead
        val trackKey = "$title|$artist"
        if (trackKey != lyricsTrackKey) {
            lyricsTrackKey = trackKey
            lyricsLastLine = null
            lyricsMissingKey = null
        }
        var lyrics = lyricsNode.lrcPath.takeIf { it.isNotBlank() }?.let { path ->
            withContext(Dispatchers.IO) { LyricsRepository.local(path) }
        }
        if (lyrics == null) {
            val artistOptions = listOf(
                artist,
                artist.substringBefore(" • ").trim(),
                artist.substringBefore(",").trim()
            ).filter { it.isNotBlank() }.distinct()
            for (candidate in artistOptions) {
                lyrics = LyricsRepository.fetch(title, candidate, duration)
                if (lyrics != null) break
            }
        }
        if (lyrics == null) {
            if (lyricsMissingKey != trackKey) {
                lyricsMissingKey = trackKey
                AppLog.d("AUTO", "letra não encontrada · '$title' / '$artist'")
            }
            restoreLyrics()
            return
        }
        val line = lyrics.lineAt(progress) ?: run { restoreLyrics(); return }
        val text = line.text.ifBlank { "♪" }.take(128)
        if (text == lyricsLastLine) return
        if (presenceStopping || !snapshot.enabled) return
        lyricsLastLine = text
        lyricsOverrideActive = true
        app.discord.apply(account, base.copy(state = text), appliedStartedAt)
        AppLog.d("AUTO", "letra ${lyrics.source} · " + text.take(48))
    }

    private fun restoreLyrics() {
        if (!lyricsOverrideActive) return
        lyricsOverrideActive = false
        lyricsLastLine = null
        if (presenceStopping || !snapshot.enabled) return
        val account = appliedAccount ?: return
        val base = appliedPreset ?: return
        app.discord.apply(account, base, appliedStartedAt)
    }

    private var lastImageWarning: String? = null

    private fun warnIfImagesFailed(original: Preset, resolved: Preset) {
        val pairs = listOf(
            original.largeImage to resolved.largeImage,
            original.smallImage to resolved.smallImage
        )
        for ((source, result) in pairs) {
            if (source.isBlank()) continue
            val local = source.startsWith("file:") || source.startsWith("/")
            val remote = source.startsWith("http")
            if (!local && !remote) continue
            if (result.startsWith("mp:")) continue
            val message = if (local) {
                "Não foi possível enviar a imagem/GIF ao Discord. Verifique a internet e reaplique o preset."
            } else {
                "O Discord não aceitou a imagem. Tente outro link ou outro arquivo."
            }
            if (message != lastImageWarning) {
                lastImageWarning = message
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            }
            return
        }
        lastImageWarning = null
    }

    private fun updateNotification(state: DiscordManager.State) {
        val preset = snapshot.activePreset
        val account = snapshot.activeAccount
        val integrationsOn = snapshot.appIntegrations.any { it.enabled && (it.useCustomRpc || it.useNativeRpc) } ||
            (snapshot.youtube.connected && snapshot.youtube.enabled)
        if (!snapshot.enabled && (integrationsOn ||
                (snapshot.automation.enabled && snapshot.automation.autoStart))) {
            val (title, text) = when (state) {
                is DiscordManager.State.Idle -> "RichX • automação" to "Automação ligada"
                is DiscordManager.State.Connecting -> "RichX • automação" to "Conectando ao Discord…"
                is DiscordManager.State.Reconnecting -> "RichX • automação" to "Reconectando ao Discord…"
                is DiscordManager.State.Connected -> "RichX • automação" to "Aguardando um evento para iniciar o RPC"
                is DiscordManager.State.Error -> "RichX • atenção" to state.message
            }
            goForeground(buildNotification(title, text))
            return
        }
        val (title, text) = when (state) {
            is DiscordManager.State.Idle -> "RichX" to "Presença parada"
            is DiscordManager.State.Connecting -> "RichX" to "Conectando ao Discord…"
            is DiscordManager.State.Reconnecting -> "RichX" to "Reconectando ao Discord…"
            is DiscordManager.State.Connected -> {
                val active = preset?.name?.takeIf { it.isNotBlank() } ?: "Presença ativa"
                "RichX • online" to "$active — ${account?.let { "@${it.username}" } ?: state.tag}"
            }
            is DiscordManager.State.Error -> "RichX • atenção" to state.message
        }
        goForeground(buildNotification(title, text))
    }

    private fun buildNotification(title: String, text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, PresenceService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_richx)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(openIntent)
            .addAction(0, "Parar", stopIntent)
            .build()
    }

    private fun goForeground(notification: Notification) {
        try {
            val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
            foregroundStarted = true
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun createChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Presença RichX", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Mantém sua Rich Presence ativa no Discord"
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        AppLog.d("SVC", "PresenceService destruído")
        dataJob?.cancel()
        stateJob?.cancel()
        mediaJob?.cancel()
        lyricsJob?.cancel()
        automationRetryJob?.cancel()
        automationClearJob?.cancel()
        integrationJob?.cancel()
        app.discord.stop()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.richx.app.STOP"
        private const val CHANNEL_ID = "richx_presence"
        private const val NOTIFICATION_ID = 7001

        fun start(context: Context) {
            val intent = Intent(context, PresenceService::class.java)
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent) else context.startService(intent)
            }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, PresenceService::class.java)) }
        }
    }
}
