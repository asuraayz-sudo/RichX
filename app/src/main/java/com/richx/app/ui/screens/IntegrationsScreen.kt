package com.richx.app.ui.screens

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.richx.app.data.AppData
import com.richx.app.data.AppIntegration
import com.richx.app.data.Preset
import com.richx.app.service.RichXNotificationListener
import com.richx.app.ui.components.GlassCard
import com.richx.app.ui.components.PrimaryButton
import com.richx.app.ui.components.RichSearchField
import com.richx.app.ui.components.RichSwitch
import com.richx.app.ui.components.ScreenHeader
import com.richx.app.ui.theme.RichXColors

private data class InstalledApp(val packageName: String, val label: String)

@Composable
fun IntegrationsScreen(onBack: () -> Unit, onOpenApps: () -> Unit, onOpenYouTube: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader(
            title = "Integrações",
            subtitle = "Conecte aplicativos e serviços ao seu Rich Presence",
            onBack = onBack
        )
        IntegrationEntry(
            glyph = { GamepadGlyph(Modifier.size(30.dp), RichXColors.TextPrimary) },
            title = "Aplicativos",
            subtitle = "Mostre o que você está jogando ou usando",
            onClick = onOpenApps
        )
        IntegrationEntry(
            glyph = { YouTubeGlyph(Modifier.size(34.dp)) },
            title = "YouTube",
            subtitle = "Mostre o vídeo que você está assistindo",
            onClick = onOpenYouTube
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "As integrações usam o acesso de uso do Android e o acesso a notificações para detectar o app ou vídeo em primeiro plano.",
            color = RichXColors.TextTertiary,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun IntegrationEntry(
    glyph: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(RichXColors.Surface)
            .border(1.dp, RichXColors.Stroke, RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(RichXColors.SurfaceSoft),
            contentAlignment = Alignment.Center
        ) { glyph() }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(title, color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(subtitle, color = RichXColors.TextSecondary, fontSize = 13.sp)
        }
        Icon(Icons.Filled.KeyboardArrowRight, null, tint = RichXColors.TextTertiary)
    }
}

@Composable
fun AppsIntegrationScreen(
    data: AppData,
    onBack: () -> Unit,
    onOpenApp: (String, String) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var permissionTick by remember { mutableStateOf(0) }
    val granted = remember(permissionTick) { hasUsageAccess(context) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) permissionTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val apps = remember(query, data.appIntegrations) {
        installedApps(context).filter {
            query.isBlank() || it.label.contains(query, ignoreCase = true)
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        ScreenHeader(
            title = "Aplicativos",
            subtitle = "Escolha um aplicativo para configurar",
            onBack = onBack
        )
        if (!granted) {
            GlassCard(Modifier.fillMaxWidth(), color = RichXColors.SurfaceSoft) {
                Text("Acesso de uso necessário", color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                Text(
                    "O Android precisa liberar o acesso de uso para o RichX saber qual app está aberto.",
                    color = RichXColors.TextSecondary,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(10.dp))
                TextButton(onClick = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                    permissionTick++
                }) { Text("Permitir acesso de uso", color = RichXColors.TextPrimary) }
            }
            Spacer(Modifier.height(12.dp))
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(RichXColors.SurfaceSoft)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Search, null, tint = RichXColors.TextTertiary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            RichSearchField(query, { query = it }, "Buscar aplicativo")
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(apps) { entry ->
                val saved = data.appIntegrations.firstOrNull { it.packageName == entry.packageName }
                val configured = saved != null && saved.enabled &&
                    ((saved.useCustomRpc && saved.customPresetId.isNotBlank()) || saved.useNativeRpc)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenApp(entry.packageName, entry.label) }
                        .padding(vertical = 9.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIcon(context, entry.packageName, 42.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(entry.label, color = RichXColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(
                            when {
                                configured -> "Integração configurada"
                                saved != null -> "Integração desativada"
                                else -> entry.packageName
                            },
                            color = when {
                                configured -> RichXColors.Green
                                saved != null -> RichXColors.Orange
                                else -> RichXColors.TextTertiary
                            },
                            fontSize = 12.sp
                        )
                    }
                    Icon(Icons.Filled.KeyboardArrowRight, null, tint = RichXColors.TextTertiary)
                }
            }
        }
    }
}

@Composable
fun AppIntegrationScreen(
    data: AppData,
    packageName: String,
    label: String,
    onBack: () -> Unit,
    onSave: (AppIntegration) -> Unit,
    onRemove: (String) -> Unit
) {
    val context = LocalContext.current
    val existing = remember(packageName) { data.appIntegrations.firstOrNull { it.packageName == packageName } }
    var integration by remember(packageName) {
        mutableStateOf(existing ?: AppIntegration(packageName = packageName, label = label))
    }
    var pickingPreset by remember { mutableStateOf(false) }
    val preset = data.presets.firstOrNull { it.id == integration.customPresetId }

    fun commit() {
        val normalized = integration.copy(label = integration.label.ifBlank { label })
        val hasRpc = (normalized.useCustomRpc && normalized.customPresetId.isNotBlank()) ||
            normalized.useNativeRpc
        if (!hasRpc) {
            if (existing != null) onRemove(packageName)
            return
        }
        if (normalized != existing) onSave(normalized)
    }
    BackHandler {
        commit()
        onBack()
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {
        ScreenHeader(
            title = label,
            subtitle = "Quando “Jogando” este aplicativo",
            onBack = {
                commit()
                onBack()
            },
            trailing = {
                TextButton(onClick = {
                    commit()
                    onBack()
                }) { Text("Salvar", color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold) }
            }
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            BlueprintCanvas {
                EventNode(context, packageName, label)
                Connector()
                if (integration.useCustomRpc) {
                    RpcNode(
                        title = "RPC CUSTOM",
                        subtitle = preset?.name ?: "Nenhum preset selecionado",
                        detail = preset?.let { listOf(it.details, it.state).filter(String::isNotBlank).joinToString(" · ") }
                            ?: "Toque para escolher um preset do RichX",
                        onClick = { pickingPreset = true },
                        onRemove = { integration = integration.copy(useCustomRpc = false, customPresetId = "") }
                    )
                    Connector()
                }
                if (integration.useNativeRpc) {
                    RpcNode(
                        title = "RPC NATIVO",
                        subtitle = "Jogando ${label}",
                        detail = "Rich Presence gerada automaticamente pelo RichX",
                        onClick = null,
                        onRemove = { integration = integration.copy(useNativeRpc = false) }
                    )
                    Connector()
                }
                if (!integration.useCustomRpc && !integration.useNativeRpc) {
                    Text(
                        "Adicione uma ou duas RPCs para esta integração.",
                        color = RichXColors.TextTertiary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f)) {
                    PrimaryButton("RPC CUSTOM", onClick = { pickingPreset = true })
                }
                Box(Modifier.weight(1f)) {
                    PrimaryButton(
                        "RPC NATIVO",
                        onClick = { integration = integration.copy(useNativeRpc = true) },
                        enabled = !integration.useNativeRpc
                    )
                }
            }
            Text(
                "Se as duas RPCs estiverem ativas, a RPC CUSTOM tem prioridade.",
                color = RichXColors.TextTertiary,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp)
            )
            Spacer(Modifier.height(12.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Integração ativa", color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                        Text("Remove a RPC quando o aplicativo fecha", color = RichXColors.TextSecondary, fontSize = 13.sp)
                    }
                    RichSwitch(integration.enabled, onCheckedChange = { integration = integration.copy(enabled = it) })
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }

    if (pickingPreset) {
        PresetPickerDialog(
            presets = data.presets,
            selectedId = integration.customPresetId,
            onSelect = {
                integration = integration.copy(useCustomRpc = true, customPresetId = it.id)
                pickingPreset = false
            },
            onDismiss = { pickingPreset = false }
        )
    }
}

@Composable
private fun PresetPickerDialog(
    presets: List<Preset>,
    selectedId: String,
    onSelect: (Preset) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RichXColors.Surface,
        title = { Text("Escolher RPC", color = RichXColors.TextPrimary) },
        text = {
            if (presets.isEmpty()) {
                Text("Crie um preset primeiro na aba Presets.", color = RichXColors.TextSecondary)
            } else {
                LazyColumn(Modifier.height(340.dp)) {
                    items(presets) { item ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelect(item) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(item.name.ifBlank { "Sem nome" }, color = RichXColors.TextPrimary, fontWeight = FontWeight.Medium)
                                Text(
                                    listOf(item.details, item.state).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Preset do RichX" },
                                    color = RichXColors.TextTertiary,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            }
                            if (item.id == selectedId) {
                                Text("Selecionado", color = RichXColors.Green, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar", color = RichXColors.TextSecondary) } }
    )
}

@Composable
private fun BlueprintCanvas(content: @Composable ColumnScope.() -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(RichXColors.Surface)
            .border(1.dp, RichXColors.Stroke, RoundedCornerShape(26.dp))
    ) {
        Canvas(Modifier.matchParentSize()) {
            val step = 22.dp.toPx()
            var y = step
            while (y < size.height) {
                var x = step
                while (x < size.width) {
                    drawCircle(RichXColors.TextTertiary.copy(alpha = 0.16f), radius = 1.1f, center = Offset(x, y))
                    x += step
                }
                y += step
            }
        }
        Column(Modifier.padding(14.dp), content = content)
    }
}

@Composable
private fun EventNode(context: Context, packageName: String, label: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(RichXColors.SurfaceElevated)
            .border(1.dp, RichXColors.TextPrimary.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(context, packageName, 44.dp)
        Column(Modifier.padding(start = 12.dp)) {
            Text("QUANDO “JOGANDO”", color = RichXColors.TextTertiary, fontSize = 10.sp, letterSpacing = 1.sp)
            Text(label, color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text("Este aplicativo estiver em primeiro plano", color = RichXColors.TextSecondary, fontSize = 12.sp)
        }
    }
}

@Composable
private fun RpcNode(
    title: String,
    subtitle: String,
    detail: String,
    onClick: (() -> Unit)?,
    onRemove: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(RichXColors.SurfaceElevated)
            .border(1.dp, RichXColors.TextPrimary.copy(alpha = 0.10f), RoundedCornerShape(20.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(RichXColors.SurfaceSoft),
            contentAlignment = Alignment.Center
        ) { GamepadGlyph(Modifier.size(20.dp), RichXColors.TextPrimary) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title, color = RichXColors.TextTertiary, fontSize = 10.sp, letterSpacing = 1.sp)
            Text(subtitle, color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(detail, color = RichXColors.TextSecondary, fontSize = 12.sp, maxLines = 1)
        }
        Icon(
            Icons.Filled.Close,
            contentDescription = "Remover",
            tint = RichXColors.TextTertiary,
            modifier = Modifier.size(20.dp).clickable(onClick = onRemove)
        )
    }
}

@Composable
private fun Connector() {
    Box(Modifier.fillMaxWidth().height(34.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(width = 2.dp, height = 34.dp)) {
            drawLine(
                RichXColors.TextTertiary.copy(alpha = 0.4f),
                Offset(size.width / 2, 0f),
                Offset(size.width / 2, size.height),
                strokeWidth = 2f
            )
            drawCircle(RichXColors.TextTertiary.copy(alpha = 0.5f), 2.5f, Offset(size.width / 2, size.height / 2))
        }
    }
}

@Composable
fun YouTubeIntegrationScreen(
    data: AppData,
    onBack: () -> Unit,
    onUpdate: (com.richx.app.data.YouTubeIntegration) -> Unit
) {
    val context = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    val usage = remember(tick) { hasUsageAccess(context) }
    val notifications = remember(tick) { hasNotificationAccess(context) }
    val yt = data.youtube
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) tick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        ScreenHeader(
            title = "YouTube",
            subtitle = "Rich Presence do vídeo em reprodução",
            onBack = onBack
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(RichXColors.SurfaceSoft),
                        contentAlignment = Alignment.Center
                    ) { YouTubeGlyph(Modifier.size(32.dp)) }
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text(if (yt.connected) "YouTube conectado" else "Conectar YouTube", color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (yt.connected) "A detecção está pronta para uso" else "Usa o acesso a notificações para ler o vídeo atual",
                            color = RichXColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    if (yt.connected) {
                        TextButton(onClick = { onUpdate(yt.copy(connected = false, enabled = false)) }) {
                            Text("Desconectar", color = RichXColors.TextTertiary, fontSize = 12.sp)
                        }
                    }
                }
                if (!yt.connected) {
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton("Conectar conta do YouTube", onClick = {
                        onUpdate(yt.copy(connected = true, enabled = true))
                    })
                }
            }
            Spacer(Modifier.height(14.dp))
            PermissionCard(
                title = "Acesso de uso",
                subtitle = "Detecta quando o YouTube está em primeiro plano",
                granted = usage,
                onClick = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                    tick++
                }
            )
            Spacer(Modifier.height(10.dp))
            PermissionCard(
                title = "Acesso a notificações",
                subtitle = "Lê título, canal e progresso do vídeo",
                granted = notifications,
                onClick = {
                    runCatching { context.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")) }
                    tick++
                }
            )
            Spacer(Modifier.height(14.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Ativar Rich Presence", color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                        Text("Mostra “Assistindo YouTube” enquanto o vídeo reproduz", color = RichXColors.TextSecondary, fontSize = 13.sp)
                    }
                    RichSwitch(yt.enabled, onCheckedChange = { onUpdate(yt.copy(enabled = it)) })
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Imagem da sessão", color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                        Text("Usa a arte disponibilizada pelo YouTube, quando houver", color = RichXColors.TextSecondary, fontSize = 13.sp)
                    }
                    RichSwitch(yt.useChannelIcon, onCheckedChange = { onUpdate(yt.copy(useChannelIcon = it)) })
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "O RichX mostra o título do vídeo, o canal e uma barra de progresso sincronizada com a posição real. Ao pausar ou fechar o vídeo, a RPC é removida.",
                color = RichXColors.TextTertiary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun PermissionCard(title: String, subtitle: String, granted: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(RichXColors.Surface)
            .border(1.dp, RichXColors.Stroke, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = RichXColors.TextPrimary, fontWeight = FontWeight.Medium)
            Text(subtitle, color = RichXColors.TextSecondary, fontSize = 12.sp)
        }
        Text(
            if (granted) "Concedido" else "Permitir",
            color = if (granted) RichXColors.Green else RichXColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Icon(Icons.Filled.KeyboardArrowRight, null, tint = RichXColors.TextTertiary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun AppIcon(context: Context, packageName: String, size: androidx.compose.ui.unit.Dp) {
    val bitmap = remember(packageName, size) {
        runCatching {
            context.packageManager.getApplicationIcon(packageName)
                .toBitmap(size.value.toInt().coerceAtLeast(64), size.value.toInt().coerceAtLeast(64))
                .asImageBitmap()
        }.getOrNull()
    }
    if (bitmap != null) {
        androidx.compose.foundation.Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = Modifier.size(size).clip(RoundedCornerShape(12.dp))
        )
    } else {
        Box(Modifier.size(size).clip(RoundedCornerShape(12.dp)).background(RichXColors.SurfaceSoft))
    }
}

@Composable
private fun GamepadGlyph(modifier: Modifier, tint: Color) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val body = Path().apply {
            moveTo(w * 0.12f, h * 0.36f)
            cubicTo(w * 0.2f, h * 0.12f, w * 0.8f, h * 0.12f, w * 0.88f, h * 0.36f)
            cubicTo(w * 0.96f, h * 0.62f, w * 0.9f, h * 0.88f, w * 0.76f, h * 0.88f)
            cubicTo(w * 0.66f, h * 0.88f, w * 0.62f, h * 0.72f, w * 0.5f, h * 0.72f)
            cubicTo(w * 0.38f, h * 0.72f, w * 0.34f, h * 0.88f, w * 0.24f, h * 0.88f)
            cubicTo(w * 0.1f, h * 0.88f, w * 0.04f, h * 0.62f, w * 0.12f, h * 0.36f)
            close()
        }
        drawPath(body, tint, style = Stroke(width = w * 0.075f))
        drawLine(tint, Offset(w * 0.3f, h * 0.44f), Offset(w * 0.3f, h * 0.62f), strokeWidth = w * 0.07f)
        drawLine(tint, Offset(w * 0.21f, h * 0.53f), Offset(w * 0.39f, h * 0.53f), strokeWidth = w * 0.07f)
        drawCircle(tint, w * 0.038f, Offset(w * 0.68f, h * 0.45f))
        drawCircle(tint, w * 0.038f, Offset(w * 0.78f, h * 0.55f))
    }
}

@Composable
private fun YouTubeGlyph(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            Color(0xFFFF0033),
            topLeft = Offset(w * 0.02f, h * 0.18f),
            size = androidx.compose.ui.geometry.Size(w * 0.96f, h * 0.64f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.22f)
        )
        val play = Path().apply {
            moveTo(w * 0.42f, h * 0.35f)
            lineTo(w * 0.42f, h * 0.65f)
            lineTo(w * 0.66f, h * 0.5f)
            close()
        }
        drawPath(play, Color.White)
    }
}

private fun hasUsageAccess(context: Context): Boolean {
    val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
    val mode = if (Build.VERSION.SDK_INT >= 29) {
        ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
    } else {
        @Suppress("DEPRECATION")
        ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
    }
    return mode == AppOpsManager.MODE_ALLOWED
}

private fun hasNotificationAccess(context: Context): Boolean {
    val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
    val component = ComponentName(context, RichXNotificationListener::class.java)
    return enabled.split(':').any { it.equals(component.flattenToString(), ignoreCase = true) }
}

private fun installedApps(context: Context): List<InstalledApp> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .mapNotNull { it.activityInfo?.applicationInfo }
        .distinctBy { it.packageName }
        .filter { pm.getLaunchIntentForPackage(it.packageName) != null }
        .map { InstalledApp(it.packageName, pm.getApplicationLabel(it).toString()) }
        .sortedBy { it.label.lowercase() }
}
