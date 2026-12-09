package com.richx.app.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.richx.app.ui.components.GifAsyncImage
import com.richx.app.data.AppData
import com.richx.app.discord.DiscordManager
import com.richx.app.ui.components.ArtTile
import com.richx.app.ui.components.DiscordBadge
import com.richx.app.ui.components.GlassCard
import com.richx.app.ui.components.RichSwitch
import com.richx.app.ui.components.RichXLogo
import com.richx.app.ui.components.ScreenHeader
import com.richx.app.ui.motion.frostSource
import com.richx.app.ui.motion.FrostedHeader
import com.richx.app.ui.motion.rememberFrostedState
import com.richx.app.ui.motion.statusBarInset
import com.richx.app.ui.motion.rememberHeaderCollapse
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

    val listState = rememberLazyListState()
    val headerCollapse = rememberHeaderCollapse(listState)
    val hazeState = rememberFrostedState()
    val topInset = statusBarInset()

    Box(Modifier.fillMaxSize()) {
        FrostedHeader(hazeState, Modifier.fillMaxWidth()) {
        ScreenHeader(
            title = "Discord",
            subtitle = "Presença avançada no seu perfil",
            onBack = onBack,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp),
            collapse = headerCollapse
        )

        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().frostSource(hazeState),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 182.dp + topInset, bottom = 210.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
        item {
            GlassCard(
                Modifier.fillMaxWidth(),
                color = RichXColors.Card,
                shape = RoundedCornerShape(24.dp),
                padding = PaddingValues(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DiscordBadge(size = 46.dp)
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
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(RichXColors.Card)
                    .border(1.dp, RichXColors.Stroke, RoundedCornerShape(28.dp))
            ) {
                Box(Modifier.fillMaxWidth().height(188.dp)) {
                    val banner = account?.bannerUrl
                    if (banner != null) {
                        GifAsyncImage(
                            model = banner,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                    } else {
                        Box(Modifier.matchParentSize().background(RichXColors.SurfaceElevated)) {
                            Canvas(Modifier.fillMaxSize()) {
                                val spacing = 24.dp.toPx()
                                var y = 12.dp.toPx()
                                while (y < size.height) {
                                    var x = 12.dp.toPx()
                                    while (x < size.width) {
                                        drawCircle(RichXColors.TextPrimary.copy(alpha = 0.06f), 1.dp.toPx(), Offset(x, y))
                                        x += spacing
                                    }
                                    y += spacing
                                }
                            }
                            RichXLogo(
                                size = 150.dp,
                                color = RichXColors.TextPrimary.copy(alpha = 0.10f),
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                    Box(
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 24.dp)
                            .offset(y = 58.dp)
                            .size(116.dp)
                            .clip(CircleShape)
                            .background(RichXColors.Card)
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(RichXColors.SurfaceSoft)
                    ) {
                        if (account != null) {
                            GifAsyncImage(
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

                Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 66.dp, bottom = 24.dp)) {
                    Text(
                        account?.displayName ?: "Nenhuma conta",
                        color = RichXColors.TextPrimary,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.8).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        account?.handle ?: "conecte uma conta do Discord",
                        color = RichXColors.TextSecondary,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable(onClick = onOpenAccounts)
                    )
                    Spacer(Modifier.height(20.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(RichXColors.SurfaceElevated)
                            .padding(16.dp)
                    ) {
                        if (preset != null) {
                            Column {
                                Text(
                                    "Rich Presence",
                                    color = RichXColors.TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(Modifier.height(14.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ArtTile(
                                        url = preset.artwork,
                                        size = 76.dp,
                                        seed = preset.id,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    Spacer(Modifier.width(16.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            preset.activityName.ifBlank { preset.name },
                                            color = RichXColors.TextPrimary,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = (-0.4).sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            preset.subtitle.ifBlank { preset.name },
                                            color = RichXColors.TextSecondary,
                                            fontSize = 14.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(RichXColors.TextPrimary.copy(alpha = 0.07f))
                                            .clickable { onEditPreset(preset.id) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            contentDescription = "Editar preset",
                                            tint = RichXColors.TextPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (preset.hasCustomStatus) {
                                    Spacer(Modifier.height(14.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(6.dp).clip(CircleShape).background(RichXColors.TextPrimary.copy(alpha = 0.6f)))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            "${preset.customStatusEmoji} ${preset.customStatusText}".trim(),
                                            color = RichXColors.TextSecondary,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        } else {
                            Column {
                                Text(
                                    "Rich Presence",
                                    color = RichXColors.TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "Nenhum preset ativo",
                                    color = RichXColors.TextPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Escolha um preset para aparecer no seu perfil.",
                                    color = RichXColors.TextSecondary,
                                    fontSize = 13.sp
                                )
                                Spacer(Modifier.height(16.dp))
                                Box(
                                    Modifier
                                        .clip(CircleShape)
                                        .background(RichXColors.TextPrimary)
                                        .clickable(onClick = onOpenPresets)
                                        .padding(horizontal = 16.dp, vertical = 9.dp)
                                ) {
                                    Text("Escolher preset", color = RichXColors.Bg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(RichXColors.Card)
                    .border(1.dp, RichXColors.Stroke, RoundedCornerShape(24.dp))
                    .clickable(enabled = account != null) { confirmSignOut = true }
                    .padding(vertical = 20.dp),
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

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Text(
                    "conectado via gateway • nenhum servidor intermediário",
                    color = RichXColors.TextTertiary,
                    fontSize = 11.sp
                )
            }
        }
    }
    }
}
