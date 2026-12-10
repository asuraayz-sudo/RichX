package com.richx.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.richx.app.data.AppData
import com.richx.app.ui.components.ArtIllustration
import com.richx.app.ui.components.GlassCard
import com.richx.app.ui.components.InfoRow
import com.richx.app.ui.components.MonoLabel
import com.richx.app.ui.components.RichSearchField
import com.richx.app.ui.components.RichXLogo
import com.richx.app.ui.components.ScreenHeader
import com.richx.app.ui.motion.frostSource
import com.richx.app.ui.motion.FrostedHeader
import com.richx.app.ui.motion.rememberFrostedState
import com.richx.app.ui.motion.statusBarInset
import com.richx.app.ui.motion.rememberHeaderCollapse
import com.richx.app.ui.languageLabel
import com.richx.app.ui.theme.RichXColors
import com.richx.app.ui.tr
import java.util.Calendar

@Composable
fun SettingsScreen(
    data: AppData,
    onOpenAppearance: () -> Unit,
    onOpenDiscord: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenPresets: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenAutomation: () -> Unit,
    onOpenIntegrations: () -> Unit,
    onOpenLanguage: () -> Unit,
    onExportBackup: (android.net.Uri, (Result<Unit>) -> Unit) -> Unit,
    onImportBackup: (android.net.Uri, (Result<AppData>) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var showAbout by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            containerColor = RichXColors.SurfaceElevated,
            title = { Text(tr("Sobre o RichX", "About RichX"), color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    "RichX 1.0.0\n\n" +
                        "Custom Rich Presence para Discord no Android, com presets, múltiplas contas e status personalizado.\n\n" +
                        "O app conversa direto com o gateway do Discord usando o token da sua conta. Nada passa por servidores próprios.\n\n" +
                        "Aviso: automação de conta de usuário pode contrariar os Termos de Serviço do Discord. Use com consciência.",
                    color = RichXColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) {
                    Text(tr("Fechar", "Close"), color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            onExportBackup(uri) { result ->
                result.onSuccess {
                    Toast.makeText(context, "Backup exportado", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, it.message ?: "Falha ao exportar", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportBackup(uri) { result ->
                result.onSuccess { imported ->
                    Toast.makeText(context, "Backup importado", Toast.LENGTH_SHORT).show()
                    if (imported.lightTheme != data.lightTheme) {
                        (context as? Activity)?.recreate()
                    }
                }.onFailure {
                    Toast.makeText(context, it.message ?: "Backup inválido", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val listState = rememberLazyListState()
    val headerCollapse = rememberHeaderCollapse(listState)
    val hazeState = rememberFrostedState()
    val topInset = statusBarInset()

    Box(Modifier.fillMaxSize()) {
        FrostedHeader(hazeState, Modifier.fillMaxWidth()) {
        ScreenHeader(
            title = tr("Configurações", "Settings"),
            subtitle = null,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp),
            collapse = headerCollapse,
            trailing = {
                val account = data.activeAccount
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(RichXColors.SurfaceSoft),
                    contentAlignment = Alignment.Center
                ) {
                    if (account != null) {
                        AsyncImage(
                            model = account.avatarUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                    } else {
                        RichXLogo(size = 22.dp, color = RichXColors.TextSecondary)
                    }
                }
            }
        )

        AnimatedVisibility(
            visible = headerCollapse < 0.05f,
            enter = fadeIn(tween(180)) + expandVertically(tween(220)),
            exit = fadeOut(tween(120)) + shrinkVertically(tween(200))
        ) {
        Row(
            Modifier
                .padding(start = 20.dp, end = 20.dp, top = 12.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(RichXColors.Card)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Search,
                contentDescription = null,
                tint = RichXColors.TextTertiary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            RichSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = tr("Pesquisar configurações", "Search settings"),
                modifier = Modifier.weight(1f)
            )
        }
        }

        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().frostSource(hazeState),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 206.dp + topInset, bottom = 210.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        item {
            Spacer(Modifier.height(2.dp))
            GlassCard(
                Modifier.fillMaxWidth().clickable(onClick = onOpenAppearance),
                color = RichXColors.Surface,
                shape = RoundedCornerShape(28.dp),
                padding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Text(
                    tr("Recomendado para você", "Recommended for you"),
                    color = RichXColors.TextSecondary,
                    fontSize = 15.sp
                )
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(RichXColors.SurfaceSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, tint = RichXColors.TextPrimary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            tr("Aparência", "Appearance"),
                            color = RichXColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            tr("Tema, inclinação 3D e efeitos", "Theme, 3D tilt and effects"),
                            color = RichXColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                    Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = RichXColors.TextTertiary)
                }
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().padding(start = 62.dp).height(1.dp).background(RichXColors.Stroke))
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(RichXColors.SurfaceSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = RichXColors.TextPrimary, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Presença em segundo plano",
                            color = RichXColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "Configurações › Conexão",
                            color = RichXColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                    MonoLabel(
                        if (data.enabled) "ATIVO" else "PARADO",
                        color = if (data.enabled) RichXColors.TextPrimary else RichXColors.TextTertiary,
                        fontSize = 10
                    )
                }
            }
        }

        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(RichXColors.Surface)
                    .border(1.dp, RichXColors.Stroke, RoundedCornerShape(28.dp))
                    .clickable(onClick = onOpenPresets)
            ) {
                Row(
                    Modifier.fillMaxSize().padding(start = 12.dp, end = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.width(132.dp).fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        ArtIllustration(size = 152.dp)
                    }
                    Spacer(Modifier.width(6.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Preset Studio",
                            color = RichXColors.TextPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.6).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${data.presets.size} cartões criados",
                            color = RichXColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        item {
            Box(Modifier.fillMaxWidth().height(1.dp).background(RichXColors.Stroke))
        }

        val rowFilter: (String) -> Boolean = { title -> query.isBlank() || title.contains(query, ignoreCase = true) }

        if (rowFilter("Backup") || rowFilter("Exportar") || rowFilter("Importar") || rowFilter("Sessão") ||
            rowFilter("Export") || rowFilter("Import") || rowFilter("Session")) {
            item {
                GlassCard(
                    Modifier.fillMaxWidth(),
                    color = RichXColors.Surface,
                    shape = RoundedCornerShape(24.dp),
                    padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    InfoRow(
                        icon = Icons.Filled.Share,
                        title = tr("Backup da sessão", "Session backup"),
                        subtitle = tr("Exportar presets, contas e ajustes", "Export presets, accounts and settings"),
                        trailing = {
                            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = RichXColors.TextTertiary)
                        },
                        onClick = {
                            backupLauncher.launch("RichX-data-${Calendar.getInstance().get(Calendar.YEAR)}.backup")
                        }
                    )
                    InfoRow(
                        icon = Icons.Filled.Edit,
                        title = tr("Importar backup", "Import backup"),
                        subtitle = tr("Restaurar presets, contas e ajustes", "Restore presets, accounts and settings"),
                        trailing = {
                            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = RichXColors.TextTertiary)
                        },
                        onClick = {
                            importLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
                        }
                    )
                }
            }
        }

        if (rowFilter("Automatizar") || rowFilter("Automação") || rowFilter("Eventos") ||
            rowFilter("Automation") || rowFilter("Event")) {
            item {
                GlassCard(
                    Modifier.fillMaxWidth(),
                    color = RichXColors.Surface,
                    shape = RoundedCornerShape(24.dp),
                    padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    InfoRow(
                        icon = Icons.Filled.Refresh,
                        title = tr("Automatizar", "Automations"),
                        subtitle = tr("Troque o RPC quando um evento acontecer", "Switch the RPC when an event happens"),
                        trailing = {
                            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = RichXColors.TextTertiary)
                        },
                        onClick = onOpenAutomation
                    )
                }
            }
        }

        if (rowFilter("Integrações") || rowFilter("Aplicativos") || rowFilter("Integrations") || rowFilter("Apps")) {
            item {
                GlassCard(
                    Modifier.fillMaxWidth(),
                    color = RichXColors.Surface,
                    shape = RoundedCornerShape(24.dp),
                    padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    InfoRow(
                        icon = Icons.Filled.PlayArrow,
                        title = tr("Integrações", "Integrations"),
                        subtitle = tr("Aplicativos no seu Rich Presence", "Apps in your Rich Presence"),
                        trailing = {
                            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = RichXColors.TextTertiary)
                        },
                        onClick = onOpenIntegrations
                    )
                }
            }
        }

        if (rowFilter("Idioma") || rowFilter("Language")) {
            item {
                GlassCard(
                    Modifier.fillMaxWidth().clickable(onClick = onOpenLanguage),
                    color = RichXColors.Surface,
                    shape = RoundedCornerShape(24.dp),
                    padding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FlagIcon(data.language, Modifier.size(width = 36.dp, height = 25.dp))
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text(
                                tr("Idioma", "Language"),
                                color = RichXColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                languageLabel(data.language),
                                color = RichXColors.TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                        Icon(Icons.Filled.KeyboardArrowRight, null, tint = RichXColors.TextTertiary)
                    }
                }
            }
        }

        if (rowFilter("Aparência") || rowFilter("Appearance")) {
            item {
                GlassCard(
                    Modifier.fillMaxWidth(),
                    color = RichXColors.Surface,
                    shape = RoundedCornerShape(24.dp),
                    padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    InfoRow(
                        icon = Icons.Filled.Settings,
                        title = "Aparência",
                        subtitle = "Tema, inclinação 3D e cartões",
                        trailing = {
                            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = RichXColors.TextTertiary)
                        },
                        onClick = onOpenAppearance
                    )
                }
            }
        }

        if (rowFilter("Discord")) {
            item {
                GlassCard(
                    Modifier.fillMaxWidth(),
                    color = RichXColors.Surface,
                    shape = RoundedCornerShape(24.dp),
                    padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    InfoRow(
                        icon = Icons.Filled.PlayArrow,
                        title = tr("Discord", "Discord"),
                        subtitle = tr("Presença, conexão e conta ativa", "Presence, connection and active account"),
                        trailing = {
                            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = RichXColors.TextTertiary)
                        },
                        onClick = onOpenDiscord
                    )
                }
            }
        }

        if (rowFilter("Contas") || rowFilter("Accounts")) {
            item {
                GlassCard(
                    Modifier.fillMaxWidth(),
                    color = RichXColors.Surface,
                    shape = RoundedCornerShape(24.dp),
                    padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    InfoRow(
                        icon = Icons.Filled.Person,
                        title = tr("Contas", "Accounts"),
                        subtitle = tr("${data.accounts.size} conta(s) conectada(s)", "${data.accounts.size} connected account(s)"),
                        trailing = {
                            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = RichXColors.TextTertiary)
                        },
                        onClick = onOpenAccounts
                    )
                }
            }
        }

        if (rowFilter("Sobre") || rowFilter("RichX") || rowFilter("About")) {
            item {
                GlassCard(
                    Modifier.fillMaxWidth(),
                    color = RichXColors.Surface,
                    shape = RoundedCornerShape(24.dp),
                    padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    InfoRow(
                        icon = Icons.Filled.Info,
                        title = tr("Sobre o RichX", "About RichX"),
                        subtitle = tr("Versão 1.0.0", "Version 1.0.0"),
                        trailing = {
                            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = RichXColors.TextTertiary)
                        },
                        onClick = { showAbout = true }
                    )
                }
            }
        }

        if (rowFilter("GitHub") || rowFilter("Repositório") || rowFilter("Repository")) {
            item {
                GlassCard(
                    Modifier.fillMaxWidth(),
                    color = RichXColors.Surface,
                    shape = RoundedCornerShape(24.dp),
                    padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    InfoRow(
                        icon = Icons.Filled.Share,
                        title = tr("Repositório no GitHub", "GitHub repository"),
                        subtitle = tr("asuraayz-sudo/RichX", "asuraayz-sudo/RichX"),
                        trailing = {
                            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = RichXColors.TextTertiary)
                        },
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/asuraayz-sudo/RichX"))
                                )
                            }
                        },
                        onLongClick = onOpenLogs
                    )
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                MonoLabel("RICHX • ANDROID • 2026", color = RichXColors.TextTertiary, fontSize = 9)
            }
        }
    }
    }
}
