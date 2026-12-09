package com.richx.app.discord

import com.richx.app.data.Account
import com.richx.app.data.Preset
import com.richx.app.util.AppLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.File
import java.io.IOException
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

const val DEFAULT_RICHX_APP_ID = "962990036020756480"
const val IMGUR_CLIENT_ID = "d70305e7c3ac5c6"

data class PresenceActivity(
    val type: Int,
    val name: String,
    val details: String,
    val state: String,
    val startedAt: Long = 0L,
    val endsAt: Long = 0L,
    val cardName: String = "",
    val own: Boolean = false
)

data class DiscordSelf(
    val id: String,
    val username: String,
    val globalName: String?,
    val discriminator: String?,
    val avatarHash: String?,
    val bannerHash: String?
) {
    val tag: String
        get() = globalName?.takeIf { it.isNotBlank() } ?: username
}

class DiscordMfaRequired(val ticket: String, val sms: Boolean) :
    IOException("O Discord pediu um código de verificação")

class DiscordCaptchaRequired :
    IOException("O Discord exigiu captcha. Entre pelo navegador e use a opção de token")

class DiscordManager {

    sealed interface State {
        data object Idle : State
        data object Connecting : State
        data object Reconnecting : State
        data class Connected(val tag: String) : State
        data class Error(val message: String) : State
    }

    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state.asStateFlow()

    private val _self = MutableStateFlow<DiscordSelf?>(null)
    val self: StateFlow<DiscordSelf?> = _self.asStateFlow()

    private val _accountActivities = MutableStateFlow<List<PresenceActivity>>(emptyList())
    val accountActivities: StateFlow<List<PresenceActivity>> = _accountActivities.asStateFlow()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(25, TimeUnit.SECONDS)
        .build()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val presenceMutex = Mutex()
    private val stopMutex = Mutex()

    private var webSocket: WebSocket? = null
    private var heartbeatJob: Job? = null
    private var reconnectJob: Job? = null
    private var generation = 0

    private var token: String? = null
    private var activities: List<JsonObject> = emptyList()
    private var running = false
    private var sequence: Int? = null
    private var acked = true
    private var lastPresenceSent = 0L
    private var lastPresencePayload: String? = null
    private var reconnectAttempts = 0
    private var ownPresetName = ""
    private var ownActivityName = ""
    private var sessions: List<JsonObject> = emptyList()

    fun apply(account: Account, preset: Preset, startedAt: Long) {
        val newToken = normalizeToken(account.token)
        if (newToken.isBlank()) return
        val tokenChanged = token != newToken
        token = newToken
        activities = buildActivities(preset, startedAt)
        ownPresetName = preset.name
        ownActivityName = activities.firstOrNull { it["type"]?.jsonPrimitive?.intOrNull != 4 }
            ?.get("name")?.jsonPrimitive?.contentOrNull.orEmpty()
        publishCurrent()
        running = true
        if (tokenChanged || webSocket == null) {
            reconnectAttempts = 0
            connect()
        } else {
            sendPresence()
        }
    }

    fun monitor(account: Account) {
        val newToken = normalizeToken(account.token)
        if (newToken.isBlank()) return
        val tokenChanged = token != newToken
        val mustReconnect = tokenChanged || webSocket == null || activities.isNotEmpty()
        token = newToken
        activities = emptyList()
        ownPresetName = ""
        ownActivityName = ""
        publishCurrent()
        running = true
        if (mustReconnect) {
            reconnectAttempts = 0
            connect()
        }
    }

    fun stop() {
        scope.launch { stopAndWait() }
    }

    suspend fun stopAndWait() {
        stopMutex.withLock {
            val socket = webSocket
            running = false
            generation++
            reconnectJob?.cancel()
            reconnectJob = null
            heartbeatJob?.cancel()
            heartbeatJob = null
            webSocket = null
            token = null
            activities = emptyList()
            sequence = null
            lastPresencePayload = null
            _self.value = null
            sessions = emptyList()
            _accountActivities.value = emptyList()
            _state.value = State.Idle
            if (socket == null) return@withLock
            AppLog.d("RPC", "limpando RPC da conta")
            val clear = buildJsonObject {
                put("op", OP_PRESENCE_UPDATE)
                putJsonObject("d") {
                    put("status", "online")
                    put("since", 0)
                    put("afk", false)
                    putJsonArray("activities") { }
                }
            }.toString()
            val wait = PRESENCE_COOLDOWN_MS - (System.currentTimeMillis() - lastPresenceSent)
            if (wait > 0) delay(wait)
            val queued = runCatching { socket.send(clear) }.getOrDefault(false)
            AppLog.d("RPC", "clear enviado=$queued")
            delay(if (queued) 3_000L else 500L)
            runCatching { socket.close(1000, "RichX disconnected") }
        }
    }

    private fun parseActivities(source: List<JsonObject>, cardName: String = ""): List<PresenceActivity> = source.map { activity ->
        PresenceActivity(
            type = activity["type"]?.jsonPrimitive?.intOrNull ?: 0,
            name = activity["name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            details = activity["details"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            state = activity["state"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            startedAt = activity["timestamps"]?.jsonObject?.get("start")?.jsonPrimitive?.longOrNull ?: 0L,
            endsAt = activity["timestamps"]?.jsonObject?.get("end")?.jsonPrimitive?.longOrNull ?: 0L,
            cardName = cardName
        )
    }

    private fun publishSessions() {
        publishCurrent()
    }

    private fun publishPresenceFallback(source: List<JsonObject>) {
        publishActivities(source)
    }

    private fun publishCurrent() {
        val merged = LinkedHashMap<String, JsonObject>()
        fun add(source: List<JsonObject>) {
            for (activity in source) {
                val type = activity["type"]?.jsonPrimitive?.intOrNull ?: 0
                if (type == 4) continue
                val name = activity["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val appId = activity["application_id"]?.jsonPrimitive?.contentOrNull.orEmpty()
                merged.putIfAbsent("$type|$name|$appId", activity)
            }
        }
        add(activities)
        for (session in sessions) {
            add(session["activities"]?.jsonArray?.map { it.jsonObject }.orEmpty())
        }
        publishActivities(merged.values.toList())
    }

    private fun publishActivities(source: List<JsonObject>) {
        val parsed = parseActivities(source).map { activity ->
            if (activity.name == ownActivityName && ownPresetName.isNotBlank()) {
                activity.copy(cardName = ownPresetName, own = true)
            } else activity
        }
        _accountActivities.value = parsed
        AppLog.d(
            "AUTO",
            "presença Discord · " + (parsed.joinToString(" / ") {
                "tipo=${it.type} nome='${it.name}' detalhes='${it.details}' estado='${it.state}'"
            }.ifBlank { "nenhuma atividade" })
        )
    }

    fun clearAccountActivities() {
        _accountActivities.value = emptyList()
    }

    fun clearError() {
        if (_state.value is State.Error) _state.value = State.Idle
    }

    private fun connect() {
        val currentToken = token ?: return
        if (!running) return
        heartbeatJob?.cancel()
        heartbeatJob = null
        webSocket?.cancel()
        webSocket = null
        lastPresencePayload = null
        sequence = null
        val gen = ++generation
        _state.value = if (reconnectAttempts == 0) State.Connecting else State.Reconnecting
        val request = Request.Builder().url(GATEWAY_URL).build()
        webSocket = client.newWebSocket(request, socketListener(gen, currentToken))
    }

    private fun socketListener(gen: Int, currentToken: String) = object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            if (gen != generation) return
            _state.value = State.Connecting
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            if (gen != generation) return
            handlePayload(text)
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            webSocket.close(1000, null)
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            if (gen != generation) return
            this@DiscordManager.webSocket = null
            if (code == 4004 || code == 4013 || code == 4014) {
                running = false
                _state.value = State.Error("Token inválido ou não autorizado pelo Discord")
                return
            }
            if (running) reconnect()
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            if (gen != generation) return
            this@DiscordManager.webSocket = null
            if (running) {
                _state.value = State.Error(t.message?.takeIf { it.isNotBlank() } ?: "Conexão com o Discord perdida")
                reconnect()
            }
        }
    }

    private fun handlePayload(text: String) {
        val payload = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return
        val op = payload["op"]?.jsonPrimitive?.intOrNull ?: return
        when (op) {
            OP_HELLO -> {
                val interval = payload["d"]?.jsonObject?.get("heartbeat_interval")?.jsonPrimitive?.longOrNull ?: 41250L
                acked = true
                startHeartbeat(interval)
                webSocket?.send(identifyPayload(token ?: return))
            }

            OP_HEARTBEAT_ACK -> acked = true
            OP_HEARTBEAT_REQUEST -> sendHeartbeat()
            OP_RECONNECT -> reconnectNow()
            OP_INVALID_SESSION -> {
                _state.value = State.Error("Sessão inválida, reconectando…")
                reconnectNow()
            }

            OP_DISPATCH -> {
                payload["s"]?.jsonPrimitive?.longOrNull?.let { sequence = it.toInt() }
                when (payload["t"]?.jsonPrimitive?.contentOrNull) {
                    "READY" -> {
                        reconnectAttempts = 0
                        lastPresencePayload = null
                        val user = payload["d"]?.jsonObject?.get("user")?.jsonObject
                        val self = user?.let { u ->
                            DiscordSelf(
                                id = u["id"]?.jsonPrimitive?.contentOrNull ?: "",
                                username = u["username"]?.jsonPrimitive?.contentOrNull ?: "",
                                globalName = u["global_name"]?.jsonPrimitive?.contentOrNull,
                                discriminator = u["discriminator"]?.jsonPrimitive?.contentOrNull,
                                avatarHash = u["avatar"]?.jsonPrimitive?.contentOrNull,
                                bannerHash = u["banner"]?.jsonPrimitive?.contentOrNull
                            )
                        }
                        _self.value = self
                        _state.value = State.Connected(self?.tag ?: "Discord")
                        val readySessions = payload["d"]?.jsonObject?.get("sessions")
                            ?.jsonArray?.map { it.jsonObject }.orEmpty()
                        if (readySessions.isNotEmpty()) {
                            sessions = readySessions.filterNot {
                                it["session_id"]?.jsonPrimitive?.contentOrNull == "all"
                            }
                            publishSessions()
                        }
                        sendPresence()
                    }

                    "SESSIONS_REPLACE" -> {
                        val replaced = payload["d"]?.jsonArray?.map { it.jsonObject }.orEmpty()
                        sessions = replaced.filterNot {
                            it["session_id"]?.jsonPrimitive?.contentOrNull == "all"
                        }
                        if (sessions.isNotEmpty()) publishSessions() else publishPresenceFallback(emptyList())
                    }

                    "PRESENCE_UPDATE" -> {
                        val d = payload["d"]?.jsonObject ?: return
                        val userId = d["user"]?.jsonObject?.get("id")?.jsonPrimitive?.contentOrNull
                        val selfId = _self.value?.id
                        if (selfId != null && userId == selfId && sessions.isEmpty()) {
                            val list = d["activities"]?.jsonArray?.map { it.jsonObject }.orEmpty()
                            publishPresenceFallback(list)
                        }
                    }

                    "GUILD_CREATE" -> {
                        val d = payload["d"]?.jsonObject ?: return
                        val selfId = _self.value?.id ?: return
                        val presence = d["presences"]?.jsonArray
                            ?.map { it.jsonObject }
                            ?.firstOrNull {
                                it["user"]?.jsonObject?.get("id")?.jsonPrimitive?.contentOrNull == selfId
                            }
                        if (presence != null && sessions.isEmpty()) {
                            val list = presence["activities"]?.jsonArray?.map { it.jsonObject }.orEmpty()
                            publishPresenceFallback(list)
                        }
                    }
                }
            }
        }
    }

    private fun identifyPayload(currentToken: String): String {
        val presence = buildJsonObject {
            put("status", "online")
            put("since", 0)
            put("afk", false)
            putJsonArray("activities") { activities.forEach { add(it) } }
        }
        val body = buildJsonObject {
            put("token", currentToken)
            put("capabilities", 125)
            put("intents", 0)
            putJsonObject("properties") {
                put("os", "Android")
                put("browser", "RichX")
                put("device", "RichX")
            }
            put("presence", presence)
            put("compress", false)
        }
        return buildJsonObject {
            put("op", OP_IDENTIFY)
            put("d", body)
        }.toString()
    }

    private fun startHeartbeat(interval: Long) {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (isActive && running) {
                delay(interval)
                if (!acked) {
                    _state.value = State.Error("Sem resposta do Discord")
                    reconnectNow()
                    return@launch
                }
                acked = false
                sendHeartbeat()
            }
        }
    }

    private fun sendHeartbeat() {
        val payload = buildJsonObject {
            put("op", OP_HEARTBEAT)
            put("d", sequence?.let { JsonPrimitive(it) } ?: JsonNull)
        }
        webSocket?.send(payload.toString())
    }

    private fun sendPresence() {
        val socket = webSocket ?: return
        val payload = buildJsonObject {
            put("op", OP_PRESENCE_UPDATE)
            putJsonObject("d") {
                put("status", "online")
                put("since", 0)
                put("afk", false)
                putJsonArray("activities") { activities.forEach { add(it) } }
            }
        }.toString()
        if (payload == lastPresencePayload) return
        scope.launch {
            presenceMutex.withLock {
                if (!running) return@withLock
                val wait = PRESENCE_COOLDOWN_MS - (System.currentTimeMillis() - lastPresenceSent)
                if (wait > 0) delay(wait)
                if (!running) return@withLock
                socket.send(payload)
                lastPresenceSent = System.currentTimeMillis()
                lastPresencePayload = payload
            }
        }
    }

    private fun reconnectNow() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        sequence = null
        webSocket?.close(1001, "reconnecting")
        webSocket = null
        reconnect()
    }

    private fun reconnect() {
        if (!running) return
        reconnectJob?.cancel()
        val wait = minOf(30_000L, 2_000L shl minOf(reconnectAttempts, 4))
        reconnectAttempts++
        _state.value = State.Reconnecting
        reconnectJob = scope.launch {
            delay(wait)
            if (running && webSocket == null) connect()
        }
    }

    private fun buildActivities(preset: Preset, startedAt: Long): List<JsonObject> {
        val list = mutableListOf<JsonObject>()

        if (preset.hasCustomStatus) {
            list += buildJsonObject {
                put("type", 4)
                put("name", "Custom Status")
                put("state", preset.customStatusText.trim().take(128))
                val emoji = preset.customStatusEmoji.trim()
                if (emoji.isNotEmpty()) {
                    putJsonObject("emoji") { put("name", emoji.take(32)) }
                }
            }
        }

        val details = preset.details.trim()
        val state = preset.state.trim()
        val outsideTitle = if (preset.titleOutsideCard) details.ifBlank { state } else ""
        val rich = buildJsonObject {
            put(
                "name",
                outsideTitle.ifBlank {
                    preset.activityName.ifBlank { preset.name.ifBlank { "RichX" } }
                }.take(128)
            )
            put("type", preset.activityType)
            if (outsideTitle.isBlank()) {
                details.takeIf { it.isNotEmpty() }?.let { put("details", it.take(128)) }
            }
            state.takeIf { it.isNotEmpty() }?.let { put("state", it.take(128)) }

            val mediaDuration = preset.mediaDurationSeconds.coerceAtLeast(0) * 1000L
            if (preset.activityType in 2..3 && mediaDuration > 0 && startedAt > 0) {
                val offset = preset.mediaStartSeconds
                    .coerceIn(0, (preset.mediaDurationSeconds - 1).coerceAtLeast(0)) * 1000L
                val mediaStart = startedAt - offset
                putJsonObject("timestamps") {
                    put("start", mediaStart)
                    put("end", mediaStart + mediaDuration)
                }
            } else if (preset.showElapsed && startedAt > 0) {
                putJsonObject("timestamps") { put("start", startedAt) }
            }

            val hasLarge = preset.largeImage.isNotBlank()
            val hasSmall = preset.smallImage.isNotBlank()
            if (hasLarge || hasSmall) {
                putJsonObject("assets") {
                    if (hasLarge) put("large_image", preset.largeImage.trim())
                    preset.largeText.trim().takeIf { it.isNotEmpty() }?.let { put("large_text", it.take(128)) }
                    if (hasSmall) put("small_image", preset.smallImage.trim())
                    preset.smallText.trim().takeIf { it.isNotEmpty() }?.let { put("small_text", it.take(128)) }
                }
            }

            val buttons = buildJsonArray {
                fun addButton(label: String, url: String) {
                    if (label.isNotBlank() && url.startsWith("http")) {
                        add(buildJsonObject {
                            put("label", label.trim().take(32))
                            put("url", url.trim())
                        })
                    }
                }
                addButton(preset.button1Label, preset.button1Url)
                addButton(preset.button2Label, preset.button2Url)
            }
            if (buttons.isNotEmpty()) put("buttons", buttons)

            val appId = preset.appId.trim().takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
                ?: DEFAULT_RICHX_APP_ID
            put("application_id", appId)
            AppLog.d(
                "RPC",
                "activity appId=$appId large='${preset.largeImage.take(120)}' small='${preset.smallImage.take(120)}'"
            )
        }
        list += rich
        return list
    }

    suspend fun fetchSelf(rawToken: String): DiscordSelf = withContext(Dispatchers.IO) {
        val tokenValue = normalizeToken(rawToken)
        if (tokenValue.isBlank()) throw IOException("Cole um token válido")
        val request = Request.Builder()
            .url("https://discord.com/api/v10/users/@me")
            .header("Authorization", tokenValue)
            .header("User-Agent", "RichX/1.0 (Android)")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val message = when (response.code) {
                    401, 403 -> "Token inválido ou expirado"
                    429 -> "Muitas tentativas. Aguarde um pouco"
                    else -> "Discord respondeu ${response.code}"
                }
                throw IOException(message)
            }
            val body = response.body?.string().orEmpty()
            val obj = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
                ?: throw IOException("Resposta inválida do Discord")
            DiscordSelf(
                id = obj["id"]?.jsonPrimitive?.contentOrNull ?: "",
                username = obj["username"]?.jsonPrimitive?.contentOrNull ?: "",
                globalName = obj["global_name"]?.jsonPrimitive?.contentOrNull,
                discriminator = obj["discriminator"]?.jsonPrimitive?.contentOrNull,
                avatarHash = obj["avatar"]?.jsonPrimitive?.contentOrNull,
                bannerHash = obj["banner"]?.jsonPrimitive?.contentOrNull
            )
        }
    }

    private fun normalizeToken(raw: String): String = raw.trim()
        .removePrefix("Bot ")
        .removePrefix("bot ")
        .removePrefix("Bearer ")
        .trim()

    suspend fun loginWithPassword(email: String, password: String): String = withContext(Dispatchers.IO) {
        if (email.isBlank() || password.isBlank()) throw IOException("Informe e-mail e senha")
        val obj = authPost(
            "https://discord.com/api/v9/auth/login",
            buildJsonObject {
                put("login", email.trim())
                put("password", password)
                put("undelete", false)
                put("captcha_key", JsonNull)
                put("login_source", JsonNull)
                put("gift_code_sku_id", JsonNull)
            }
        )
        val token = obj["token"]?.jsonPrimitive?.contentOrNull
        if (!token.isNullOrBlank()) return@withContext token
        val ticket = obj["ticket"]?.jsonPrimitive?.contentOrNull
        if (!ticket.isNullOrBlank()) {
            val sms = obj["sms"]?.toString()?.contains("true") == true
            throw DiscordMfaRequired(ticket, sms)
        }
        throw IOException("Não foi possível entrar. Confira e-mail e senha")
    }

    suspend fun loginWithTotp(ticket: String, code: String): String = withContext(Dispatchers.IO) {
        if (code.isBlank()) throw IOException("Digite o código de verificação")
        val obj = authPost(
            "https://discord.com/api/v9/auth/mfa/totp",
            buildJsonObject {
                put("code", code.trim())
                put("ticket", ticket)
                put("login_source", JsonNull)
                put("gift_code_sku_id", JsonNull)
            }
        )
        obj["token"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: throw IOException("Código inválido ou expirado")
    }

    suspend fun requestSmsCode(ticket: String): Unit = withContext(Dispatchers.IO) {
        authPost(
            "https://discord.com/api/v9/auth/mfa/sms",
            buildJsonObject { put("ticket", ticket) }
        )
        Unit
    }

    suspend fun loginWithSmsCode(ticket: String, code: String): String = withContext(Dispatchers.IO) {
        if (code.isBlank()) throw IOException("Digite o código recebido por SMS")
        val obj = authPost(
            "https://discord.com/api/v9/auth/mfa/sms/verify",
            buildJsonObject {
                put("code", code.trim())
                put("ticket", ticket)
                put("login_source", JsonNull)
                put("gift_code_sku_id", JsonNull)
            }
        )
        obj["token"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: throw IOException("Código inválido ou expirado")
    }

    private val externalAssetCache = ConcurrentHashMap<String, String>()
    private val uploadCache = ConcurrentHashMap<String, String>()

    suspend fun resolvePresetAssets(
        preset: Preset,
        rawToken: String,
        fallbackAppId: String = DEFAULT_RICHX_APP_ID
    ): Preset = withContext(Dispatchers.IO) {
        val appId = preset.appId.trim().takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
            ?: fallbackAppId.trim().ifBlank { DEFAULT_RICHX_APP_ID }
        if (appId.isEmpty() || appId.any { !it.isDigit() }) return@withContext preset
        if (preset.largeImage.isBlank() && preset.smallImage.isBlank()) return@withContext preset
        val token = normalizeToken(rawToken)
        val large = resolveAsset(preset.largeImage.trim(), appId, token)
        val small = resolveAsset(preset.smallImage.trim(), appId, token)
        if (large == preset.largeImage && small == preset.smallImage) preset
        else preset.copy(largeImage = large, smallImage = small)
    }

    private fun resolveAsset(value: String, appId: String, token: String): String {
        if (value.isBlank() || value.startsWith("mp:")) return value
        if (value.startsWith("http://") || value.startsWith("https://")) {
            AppLog.d("ASSET", "URL externa: " + value.take(200))
            return resolveExternal(value, appId, token) ?: value
        }
        val path = runCatching { java.net.URI(value).path }.getOrNull()
            ?: value.removePrefix("file://")
        val file = File(path)
        AppLog.d("ASSET", "arquivo local: " + path + " existe=" + file.exists() + " tamanho=" + file.length())
        if (file.exists() && file.length() > 0) {
            val publicUrl = uploadCache[path]
                ?: uploadToHost(file)?.also { uploadCache[path] = it }
            AppLog.d("ASSET", "upload resultado: " + (publicUrl ?: "falhou"))
            if (publicUrl != null) {
                return resolveExternal(publicUrl, appId, token) ?: publicUrl
            }
        }
        return value
    }

    private fun resolveExternal(url: String, appId: String, token: String): String? {
        externalAssetCache[url]?.let { return it }
        if (token.isBlank()) return null
        val body = buildJsonObject {
            putJsonArray("urls") { add(url) }
        }
        AppLog.d("ASSET", "external-assets appId=" + appId + " url=" + url.take(200))
        val request = Request.Builder()
            .url("https://discord.com/api/v10/applications/$appId/external-assets")
            .header("Authorization", token)
            .header("Content-Type", "application/json")
            .header("User-Agent", USER_AGENT)
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        return runCatching {
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                AppLog.d("ASSET", "v10 -> HTTP " + response.code + ": " + raw.take(300))
                if (!response.isSuccessful) return@use resolveExternalV9(url, appId, token)
                parseExternalPath(raw, url)
            }
        }.getOrNull()
    }

    private fun resolveExternalV9(url: String, appId: String, token: String): String? {
        val body = buildJsonObject {
            putJsonArray("urls") { add(url) }
        }
        val request = Request.Builder()
            .url("https://discord.com/api/v9/applications/$appId/external-assets")
            .header("Authorization", token)
            .header("Content-Type", "application/json")
            .header("User-Agent", USER_AGENT)
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        return runCatching {
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                AppLog.d("ASSET", "v9 -> HTTP " + response.code + ": " + raw.take(300))
                if (!response.isSuccessful) return@use null
                parseExternalPath(raw, url)
            }
        }.getOrNull()
    }

    private fun parseExternalPath(raw: String, url: String): String? {
        val array = json.parseToJsonElement(raw).jsonArray
        val path = array.firstOrNull()?.jsonObject
            ?.get("external_asset_path")?.jsonPrimitive?.contentOrNull
        if (path.isNullOrBlank()) {
            AppLog.d("ASSET", "sem external_asset_path na resposta")
            return null
        }
        val mp = if (path.startsWith("mp:")) path else "mp:$path"
        AppLog.d("ASSET", "path=" + mp)
        externalAssetCache[url] = mp
        return mp
    }

    private fun uploadToHost(file: File): String? {
        return uploadToImgur(file)
            ?: uploadTo0x0(file)
            ?: uploadMultipart(file, "https://catbox.moe/user/api.php", mapOf("reqtype" to "fileupload"))
            ?: uploadMultipart(
                file,
                "https://litterbox.catbox.moe/resources/internals/api.php",
                mapOf("reqtype" to "fileupload", "time" to "72h")
            )
    }

    private fun mimeOf(file: File): String = when (file.extension.lowercase()) {
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "jpg", "jpeg" -> "image/jpeg"
        else -> "image/png"
    }

    private fun uploadToImgur(file: File): String? {
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("image", file.name, file.asRequestBody(mimeOf(file).toMediaType()))
            .addFormDataPart("type", "file")
            .build()
        val request = Request.Builder()
            .url("https://api.imgur.com/3/image")
            .header("Authorization", "Client-ID $IMGUR_CLIENT_ID")
            .header("User-Agent", USER_AGENT)
            .post(body)
            .build()
        AppLog.d("UPLOAD", "imgur: enviando " + file.name + " (" + file.length() + " bytes)")
        return runCatching {
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                AppLog.d("UPLOAD", "imgur -> HTTP " + response.code + ": " + text.take(250))
                if (!response.isSuccessful) return@use null
                val data = runCatching {
                    json.parseToJsonElement(text).jsonObject["data"]?.jsonObject
                }.getOrNull() ?: return@use null
                data["link"]?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }
            }
        }.getOrNull()
    }

    private fun uploadTo0x0(file: File): String? {
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", file.name, file.asRequestBody(mimeOf(file).toMediaType()))
            .build()
        val request = Request.Builder()
            .url("https://0x0.st")
            .header("User-Agent", "RichX/1.0 (Android)")
            .post(body)
            .build()
        AppLog.d("UPLOAD", "0x0.st: enviando " + file.name)
        return runCatching {
            client.newCall(request).execute().use { response ->
                val text = response.body?.string()?.trim().orEmpty()
                AppLog.d("UPLOAD", "0x0.st -> HTTP " + response.code + ": " + text.take(200))
                if (response.isSuccessful && text.startsWith("http")) text else null
            }
        }.getOrNull()
    }

    private fun uploadMultipart(file: File, endpoint: String, fields: Map<String, String>): String? {
        val mime = mimeOf(file)
        val builder = MultipartBody.Builder().setType(MultipartBody.FORM)
        fields.forEach { (key, value) -> builder.addFormDataPart(key, value) }
        builder.addFormDataPart("fileToUpload", file.name, file.asRequestBody(mime.toMediaType()))
        AppLog.d("UPLOAD", "enviando " + file.name + " (" + file.length() + " bytes) para " + endpoint)
        val request = Request.Builder()
            .url(endpoint)
            .header("User-Agent", USER_AGENT)
            .post(builder.build())
            .build()
        return runCatching {
            client.newCall(request).execute().use { response ->
                val text = response.body?.string()?.trim().orEmpty()
                AppLog.d("UPLOAD", endpoint + " -> HTTP " + response.code + ": " + text.take(200))
                if (response.isSuccessful && text.startsWith("http")) text else null
            }
        }.getOrNull()
    }

    private fun authPost(url: String, body: JsonObject): JsonObject {
        val request = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .header("User-Agent", USER_AGENT)
            .header("X-Super-Properties", superProperties)
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
                ?: JsonObject(emptyMap())
            if (response.isSuccessful) return obj
            val captcha = obj["captcha_key"]
            if (captcha != null && captcha !is JsonNull) throw DiscordCaptchaRequired()
            if (response.code == 429) throw IOException("Muitas tentativas. Aguarde um pouco")
            val message = obj["message"]?.jsonPrimitive?.contentOrNull
            throw IOException(
                when {
                    response.code == 401 -> "E-mail ou senha incorretos"
                    message != null -> message
                    else -> "Discord respondeu ${response.code}"
                }
            )
        }
    }

    private val superProperties: String by lazy {
        val props = buildJsonObject {
            put("os", "Android")
            put("browser", "Discord Android")
            put("device", "")
            put("system_locale", "pt-BR")
            put("client_version", "1.0.0")
            put("release_channel", "stable")
            put("client_build_number", 0)
            put("browser_user_agent", USER_AGENT)
            put("browser_version", "")
            put("os_version", "")
            put("referrer", "")
            put("referring_domain", "")
        }
        Base64.getEncoder().encodeToString(props.toString().toByteArray(Charsets.UTF_8))
    }

    companion object {
        private const val GATEWAY_URL = "wss://gateway.discord.gg/?v=10&encoding=json"
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
        private const val PRESENCE_COOLDOWN_MS = 4_100L
        private const val OP_DISPATCH = 0
        private const val OP_HEARTBEAT = 1
        private const val OP_IDENTIFY = 2
        private const val OP_PRESENCE_UPDATE = 3
        private const val OP_RECONNECT = 7
        private const val OP_INVALID_SESSION = 9
        private const val OP_HELLO = 10
        private const val OP_HEARTBEAT_ACK = 11
        private const val OP_HEARTBEAT_REQUEST = 1
    }
}
