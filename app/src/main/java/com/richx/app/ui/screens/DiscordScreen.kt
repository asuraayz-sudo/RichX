package com.richx.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.richx.app.data.AppData
import com.richx.app.discord.DiscordManager
import com.richx.app.ui.components.ArtTile
import com.richx.app.ui.components.GlassCard
import com.richx.app.ui.components.MonoLabel
import com.richx.app.ui.components.RichSwitch
import com.richx.app.ui.components.ScreenHeader
import com.richx.app.ui.components.StatusPill
import com.richx.app.ui.theme.RichXColors

@Composable
fun DiscordScreen(
    data: AppData,
    connection: DiscordManager.State,
    onBack: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenPresets: () -> Unit,
    onEditPreset: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val account = data.activeAccount
    val preset = data.activePreset
    var confirmSignOut by remember { mutableStateOf(false) }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            containerColor = RichXColors.SurfaceElevated,
            title = { Text("Sair do Discord?", color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    "A conta ${account?.displayName ?: ""} será removida do RichX e a presença será interrompida. Você pode adicioná-la novamente depois.",
                    color = RichXColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmSignOut = false
                    onSignOut()
                }) { Text("Sair", color = RichXColors.Red, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) {
                    Text("Cancelar", color = RichXColors.TextSecondary)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ScreenHeader(
                title = "Discord",
                subtitle = "Presença avançada no seu perfil",
                onBack = onBack
            )
        }

        item {
            GlassCard(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DiscordGlyph(size = 46.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Ativar Presença Avançada",
                            color = RichXColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = when {
                                data.enabled && connection is DiscordManager.State.Connected -> "Ativo no seu perfil agora"
                                connection is DiscordManager.State.Connecting -> "Conectando ao Discord…"
                                connection is DiscordManager.State.Reconnecting -> "Reconectando…"
                                connection is DiscordManager.State.Error -> connection.message
                                else -> "Desativado no momento"
                            },
                            color = if (connection is DiscordManager.State.Error) RichXColors.Orange else RichXColors.TextSecondary,
                            fontSize = 13.sp,
                            maxLines = 2
                        )
                    }
                    RichSwitch(checked = data.enabled, onCheckedChange = onToggleEnabled)
                }
            }
        }

        item {
            GlassCard(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp), shape = RoundedCornerShape(30.dp)) {
                Box(Modifier.fillMaxWidth().height(132.dp)) {
                    val banner = account?.bannerUrl
                    if (banner != null) {
                        AsyncImage(
                            model = banner,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize().alpha(0.85f)
                        )
                    } else {
                        Box(
                            Modifier.matchParentSize().background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFFF5C178),
                                        Color(0xFFE8A45E),
                                        Color(0xFF8E5B3C),
                                        Color(0xFF181310)
                                    )
                                )
                            )
                        )
                        Box(
                            Modifier
                                .padding(start = 46.dp, top = 26.dp)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFF0C0).copy(alpha = 0.9f))
                        )
                    }
                    Box(
                        Modifier.matchParentSize().background(
                            Brush.verticalGradient(listOf(Color(0x11000000), Color(0xCC101012)))
                        )
                    )
                    Box(
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 22.dp)
                            .offset(y = 44.dp)
                            .size(94.dp)
                            .clip(CircleShape)
                            .background(RichXColors.SurfaceElevated)
                            .border(3.dp, Color(0xFF1B1B1E), CircleShape)
                    ) {
                        if (account != null) {
                            AsyncImage(
                                model = account.avatarUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                        } else {
                            Icon(
                                Icons.Filled.Person,
                                contentDescription = null,
                                tint = RichXColors.TextSecondary,
                                modifier = Modifier.align(Alignment.Center).size(40.dp)
                            )
                        }
                    }
                }
                Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 52.dp, bottom = 22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                account?.displayName ?: "Nenhuma conta",
                                color = RichXColors.TextPrimary,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                account?.handle ?: "conecte uma conta do Discord",
                                color = RichXColors.TextSecondary,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (connection is DiscordManager.State.Connected) {
                            StatusPill("online", RichXColors.Green)
                        } else if (data.enabled) {
                            StatusPill("conectando", RichXColors.Orange)
                        } else {
                            StatusPill("offline", RichXColors.TextTertiary)
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0xFF1D1D21))
                            .padding(16.dp)
                    ) {
                        if (preset != null) {
                            Column {
                                MonoLabel("PRESENÇA RICHX")
                                Spacer(Modifier.height(12.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ArtTile(
                                        url = preset.cardImageUrl,
                                        size = 64.dp,
                                        seed = preset.id,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    Spacer(Modifier.width(14.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            preset.activityName.ifBlank { preset.name },
                                            color = RichXColors.TextPrimary,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            preset.subtitle.ifBlank { preset.name },
                                            color = RichXColors.TextSecondary,
                                            fontSize = 13.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        Modifier
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .clickable { onEditPreset(preset.id) }
                                            .padding(10.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            contentDescription = "Editar preset",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (preset.hasCustomStatus) {
                                    Spacer(Modifier.height(12.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(7.dp).clip(CircleShape).background(RichXColors.Blue))
                                        Spacer(Modifier.width(7.dp))
                                        Text(
                                            "${preset.customStatusEmoji} ${preset.customStatusText}".trim(),
                                            color = RichXColors.Blue.copy(alpha = 0.9f),
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        } else {
                            Column {
                                MonoLabel("PRESENÇA RICHX")
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Nenhum preset ativo",
                                    color = RichXColors.TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Escolha um preset para aparecer no seu perfil.",
                                    color = RichXColors.TextSecondary,
                                    fontSize = 13.sp
                                )
                                Spacer(Modifier.height(14.dp))
                                Box(
                                    Modifier
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .clickable(onClick = onOpenPresets)
                                        .padding(horizontal = 16.dp, vertical = 9.dp)
                                ) {
                                    Text("Escolher preset", color = Color.Black, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            GlassCard(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
                Row(
                    Modifier.fillMaxWidth().clickable(onClick = onOpenAccounts).padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Gerenciar contas", color = RichXColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "${data.accounts.size} conta(s) conectada(s) • alternar é instantâneo",
                            color = RichXColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = RichXColors.TextTertiary)
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(RichXColors.Stroke))
                Row(
                    Modifier.fillMaxWidth().clickable(onClick = onOpenPresets).padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Trocar preset", color = RichXColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text("Aplique outra presença sem desconectar", color = RichXColors.TextSecondary, fontSize = 12.sp)
                    }
                    Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = RichXColors.TextTertiary)
                }
            }
        }

        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF101012))
                    .border(1.dp, RichXColors.Stroke, RoundedCornerShape(22.dp))
                    .clickable(enabled = account != null) { confirmSignOut = true }
                    .padding(vertical = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Sair do Discord",
                    color = if (account != null) RichXColors.TextPrimary else RichXColors.TextTertiary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
