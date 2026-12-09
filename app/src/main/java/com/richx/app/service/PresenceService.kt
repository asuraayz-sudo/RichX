package com.richx.app.service

import android.app.Notification
import android.app.NotificationChannel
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
import com.richx.app.data.AppData
import com.richx.app.data.AutomationNode
import com.richx.app.data.Preset
import com.richx.app.media.MediaWatcher
import com.richx.app.media.NowPlaying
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
    private var lastSignature: String? = null
    private var lastAutomationKey: String? = null
    private var snapshot: AppData = AppData()
    private var foregroundStarted = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        app = application as RichXApp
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
            }
        }
        automationJob = scope.launch {
            MediaWatcher.now.collect { now -> evaluateAutomation(now) }
        }
    }

    private fun evaluateAutomation(now: NowPlaying?) {
        val graph = snapshot.automation
        if (now == null) {
            lastAutomationKey = null
            return
        }
        if (!graph.enabled || graph.links.isEmpty() || !snapshot.enabled) return
        val mediaKey = listOf(now.packageName, now.title, now.artist, now.album).joinToString("|")
        for (event in graph.nodes.filter { it.isEvent }) {
            if (!eventMatches(event, now)) continue
            val target = graph.links
                .filter { it.from == event.id }
                .mapNotNull { link -> graph.nodes.firstOrNull { it.id == link.to && !it.isEvent }?.presetId }
                .firstOrNull { id -> snapshot.presets.any { it.id == id } }
            if (target == null) continue
            val key = "$mediaKey|${event.id}|$target"
            if (key == lastAutomationKey) return
            lastAutomationKey = key
            AppLog.d("AUTO", "evento casou · ${now.title} — ${now.artist} → ${target}")
            scope.launch { app.repository.setActivePreset(target) }
            return
        }
    }

    private fun eventMatches(event: AutomationNode, now: NowPlaying): Boolean {
        if (event.source.isNotBlank()) {
            val source = event.source.trim()
            val appMatches = now.appLabel.contains(source, ignoreCase = true) ||
                now.packageName.contains(source, ignoreCase = true)
            if (!appMatches) return false
        }
        val conditions = event.conditions.filter { it.text.isNotBlank() }
        if (conditions.isEmpty()) return true
        val results = conditions.map { condition ->
            val value = when (condition.field) {
                "artist" -> now.artist
                "album" -> now.album
                else -> now.title
            }
            if (condition.exact) value.equals(condition.text.trim(), ignoreCase = true)
            else value.contains(condition.text.trim(), ignoreCase = true)
        }
        return if (event.matchAll) results.all { it } else results.any { it }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            scope.launch { app.repository.setEnabled(false) }
            app.discord.stop()
            stopSelf()
            return START_NOT_STICKY
        }
        if (!foregroundStarted) goForeground(buildNotification("Conectando…", "Preparando sua presença"))
        return START_STICKY
    }

    private fun sync(data: AppData) {
        val account = data.activeAccount
        val preset = data.activePreset
        if (!data.enabled) {
            mediaJob?.cancel()
            mediaJob = null
            app.discord.stop()
            lastSignature = null
            stopSelf()
            return
        }
        if (account == null || preset == null) {
            mediaJob?.cancel()
            mediaJob = null
            app.discord.stop()
            lastSignature = null
            stopSelf()
            return
        }
        val signature = "${account.id}:${account.token.hashCode()}:${preset.id}:${preset.hashCode()}:${data.presenceStartedAt}"
        if (signature == lastSignature) return
        lastSignature = signature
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
            if (!snapshot.enabled) return@launch
            val mediaMode = effective.activityType in 2..3 && effective.mediaDurationSeconds > 0
            val startedAt = if (mediaMode) System.currentTimeMillis()
                else data.presenceStartedAt ?: System.currentTimeMillis()
            app.discord.apply(account, resolved, startedAt)
            AppLog.d("RPC", "presença enviada")
            warnIfImagesFailed(effective, resolved)

            if (mediaMode) {
                mediaJob = scope.launch {
                    val durationMs = effective.mediaDurationSeconds * 1000L
                    while (isActive) {
                        kotlinx.coroutines.delay(durationMs)
                        if (!snapshot.enabled) break
                        app.discord.apply(account, resolved, System.currentTimeMillis())
                    }
                }
            }
        }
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
        dataJob?.cancel()
        stateJob?.cancel()
        mediaJob?.cancel()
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
