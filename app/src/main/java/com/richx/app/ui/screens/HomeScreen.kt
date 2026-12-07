package com.richx.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.richx.app.data.AppData
import com.richx.app.discord.DiscordManager
import com.richx.app.ui.components.EmptyState
import com.richx.app.ui.components.GlassCard
import com.richx.app.ui.components.IdentityCard
import com.richx.app.ui.components.MonoLabel
import com.richx.app.ui.components.PresetCard
import com.richx.app.ui.components.RichXLogo
import com.richx.app.ui.components.RichSwitch
import com.richx.app.ui.components.SectionHeader
import com.richx.app.ui.components.StatusPill
import com.richx.app.ui.components.DottedBackground
import com.richx.app.ui.theme.RichXColors

@Composable
fun HomeScreen(
    data: AppData,
    connection: DiscordManager.State,
    onOpenDiscord: () -> Unit,
    onOpenPresets: () -> Unit,
    onOpenEditor: (String) -> Unit,
    onApplyPreset: (String) -> Unit,
    onStop: () -> Unit,
    onOpenAccounts: () -> Unit,
    onNewPreset: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit
) {
    val account = data.activeAccount
    val activePreset = data.activePreset

    Box(Modifier.fillMaxSize()) {
        DottedBackground()
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .width(26.dp)
                .height(320.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "CARTÃO DE IDENTIDADE • RICHX",
                modifier = Modifier.width(300.dp).rotate(90f).alpha(0.32f),
                color = RichXColors.TextSecondary,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                letterSpacing = 2.2.sp,
                maxLines = 1
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 26.dp, top = 14.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    RichXLogo(size = 38.dp)
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(RichXColors.SurfaceElevated)
                            .clickable(onClick = onOpenAccounts),
                        contentAlignment = Alignment.Center
                    ) {
                        if (account != null) {
                            AsyncImage(
                                model = account.avatarUrl,
                                contentDescription = "Conta",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                        } else {
                            Icon(Icons.Filled.Person, contentDescription = null, tint = RichXColors.TextSecondary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Bom ver você,\n${account?.displayName ?: "visitante"}!",
                    color = RichXColors.TextPrimary,
                    fontSize = 38.sp,
                    lineHeight = 41.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1.4).sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            item {
                IdentityCard(
                    account = account,
                    tiltEnabled = data.tilt3d,
                    onClick = onOpenAccounts
                )
            }

            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenDiscord),
                    padding = PaddingValues(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DiscordGlyph(size = 44.dp)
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
                                    data.enabled && connection is DiscordManager.State.Connected -> "Ativa no seu perfil agora"
                                    connection is DiscordManager.State.Connecting -> "Conectando ao Discord…"
                                    connection is DiscordManager.State.Reconnecting -> "Reconectando…"
                                    connection is DiscordManager.State.Error -> connection.message
                                    else -> "Desativada no momento"
                                },
                                color = RichXColors.TextSecondary,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        RichSwitch(checked = data.enabled, onCheckedChange = onToggleEnabled)
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MiniStat("PRESETS", data.presets.size.toString(), Modifier.weight(1f))
                    MiniStat("CONTAS", data.accounts.size.toString(), Modifier.weight(1f))
                    MiniStat(
                        "STATUS",
                        when (connection) {
                            is DiscordManager.State.Connected -> "ON"
                            is DiscordManager.State.Connecting, is DiscordManager.State.Reconnecting -> "…"
                            is DiscordManager.State.Error -> "!"
                            else -> "OFF"
                        },
                        Modifier.weight(1f)
                    )
                }
            }

            item {
                SectionHeader("Presença ativa") {
                    if (activePreset != null) {
                        Text(
                            "Parar",
                            color = RichXColors.Red,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clickable(onClick = onStop)
                        )
                    }
                }
            }

            if (activePreset != null) {
                item {
                    PresetCard(
                        preset = activePreset,
                        isActive = data.enabled,
                        tiltEnabled = data.tilt3d,
                        onOpen = { onOpenEditor(activePreset.id) },
                        onToggle = { if (data.enabled) onStop() else onApplyPreset(activePreset.id) }
                    )
                }
            } else {
                item {
                    EmptyState(
                        title = "Nenhuma presença aplicada",
                        subtitle = "Escolha um preset abaixo para deixar seu perfil com a sua cara.",
                        action = {
                            StatusPill("toque em um preset", RichXColors.TextTertiary)
                        }
                    )
                }
            }

            item {
                SectionHeader("Seus presets") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable(onClick = onOpenPresets)
                    ) {
                        MonoLabel("ver todos", color = RichXColors.TextTertiary, fontSize = 10)
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = null,
                            tint = RichXColors.TextTertiary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            if (data.presets.isEmpty()) {
                item {
                    EmptyState(
                        title = "Crie seu primeiro preset",
                        subtitle = "Nome, detalhes, imagens, botões e status personalizado — tudo em um cartão.",
                        action = {
                            Row(
                                Modifier
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .clickable(onClick = onNewPreset)
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Novo preset", color = Color.Black, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                        }
                    )
                }
            } else {
                items(data.presets.take(3), key = { it.id }) { preset ->
                    PresetCard(
                        preset = preset,
                        isActive = data.enabled && preset.id == data.activePresetId,
                        tiltEnabled = data.tilt3d,
                        onOpen = { onOpenEditor(preset.id) },
                        onToggle = {
                            if (data.enabled && preset.id == data.activePresetId) onStop() else onApplyPreset(preset.id)
                        }
                    )
                }
            }

            item {
                Text(
                    "Seu token fica apenas neste dispositivo. O RichX não envia dados para nenhum servidor próprio.",
                    color = RichXColors.TextTertiary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    GlassCard(modifier, shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp), padding = PaddingValues(16.dp)) {
        MonoLabel(label)
        Spacer(Modifier.height(8.dp))
        Text(
            value,
            color = RichXColors.TextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.5).sp
        )
    }
}

@Composable
fun DiscordGlyph(size: androidx.compose.ui.unit.Dp = 44.dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(RichXColors.Blurple),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.18f, h * 0.27f),
                size = Size(w * 0.64f, h * 0.45f),
                cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
            )
            drawCircle(Color.White, radius = w * 0.10f, center = Offset(w * 0.36f, h * 0.72f))
            drawCircle(RichXColors.Blurple, radius = w * 0.058f, center = Offset(w * 0.41f, h * 0.49f))
            drawCircle(RichXColors.Blurple, radius = w * 0.058f, center = Offset(w * 0.59f, h * 0.49f))
        }
    }
}
