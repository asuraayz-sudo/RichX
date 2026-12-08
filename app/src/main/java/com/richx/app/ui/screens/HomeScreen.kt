package com.richx.app.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.richx.app.data.Account
import com.richx.app.data.AppData
import com.richx.app.discord.DiscordManager
import com.richx.app.ui.components.ChevronDown
import com.richx.app.ui.components.DiscordBadge
import com.richx.app.ui.components.EmptyState
import com.richx.app.ui.components.GlassCard
import com.richx.app.ui.components.IdentityCard
import com.richx.app.ui.components.MonoLabel
import com.richx.app.ui.components.PresetCard
import com.richx.app.ui.components.RichSwitch
import com.richx.app.ui.components.RichXLogo
import com.richx.app.ui.motion.ArtworkBackdrop
import com.richx.app.ui.motion.pressable
import com.richx.app.ui.motion.frostSource
import com.richx.app.ui.motion.frosted
import com.richx.app.ui.motion.rememberFrostedState
import com.richx.app.ui.motion.rememberHeaderCollapse
import com.richx.app.ui.motion.reveal
import com.richx.app.ui.components.SectionHeader
import com.richx.app.ui.theme.RichXColors
import kotlinx.coroutines.launch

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
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val hazeState = rememberFrostedState()
    val heroScroll by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset else 520
        }
    }

    Box(Modifier.fillMaxSize()) {
        ArtworkBackdrop(
            artwork = activePreset?.artwork.orEmpty(),
            scroll = heroScroll,
            modifier = Modifier.frostSource(hazeState)
        )

        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 150.dp)
                .width(30.dp)
                .height(520.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "CARTÃO DE IDENTIDADE • CARTÃO DE IDENTIDADE",
                modifier = Modifier.width(560.dp).rotate(90f).alpha(0.28f),
                color = RichXColors.TextTertiary,
                fontFamily = FontFamily.Monospace,
                fontSize = 22.sp,
                letterSpacing = 3.sp,
                maxLines = 1
            )
        }

        val headerCollapse = rememberHeaderCollapse(listState)
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Box(Modifier.fillMaxWidth().zIndex(1f).frosted(hazeState)) {
                HomeHeader(
                    account = account,
                    collapse = headerCollapse,
                    onOpenAccounts = onOpenAccounts,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp)
                )
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 220.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item {
                    IdentityCard(
                        account = account,
                    modifier = Modifier.reveal(0),
                    tiltEnabled = data.tilt3d,
                    onClick = onOpenAccounts
                )
            }

            item {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    ChevronDown(onClick = {
                        scope.launch { listState.animateScrollToItem(4) }
                    })
                }
            }

            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth().reveal(3).pressable(onClick = onOpenDiscord),
                    color = RichXColors.Card,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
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
                Spacer(Modifier.height(4.dp))
                SectionHeader("Presença ativa") {
                    if (activePreset != null && data.enabled) {
                        Text(
                            "parar",
                            color = RichXColors.TextSecondary,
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
                        modifier = Modifier.reveal(4),
                        isActive = data.enabled,
                        tiltEnabled = data.tilt3d,
                        onOpen = { onOpenEditor(activePreset.id) },
                        onToggle = { if (data.enabled) onStop() else onApplyPreset(activePreset.id) }
                    )
                }
            } else {
                item {
                    EmptyState(
                        title = "Nenhuma presença ativa",
                        subtitle = "Aplique um cartão de presença para aparecer no seu perfil.",
                        action = {
                            Row(
                                Modifier
                                    .clip(CircleShape)
                                    .background(RichXColors.TextPrimary)
                                    .pressable(onClick = onNewPreset)
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Criar preset", color = RichXColors.Bg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    )
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader("Seus presets") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable(onClick = onOpenPresets)
                    ) {
                        Text("ver todos", color = RichXColors.TextSecondary, fontSize = 13.sp)
                    }
                }
            }

            if (data.presets.isEmpty()) {
                item {
                    EmptyState(
                        title = "Crie seu primeiro card",
                        subtitle = "Detalhes, imagens, botões e status personalizado em um só lugar.",
                        action = {
                            Row(
                                Modifier
                                    .clip(CircleShape)
                                    .background(RichXColors.TextPrimary)
                                    .pressable(onClick = onNewPreset)
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Novo preset", color = RichXColors.Bg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    )
                }
            } else {
                itemsIndexed(data.presets.take(2), key = { _, p -> p.id }) { index, preset ->
                    PresetCard(
                        preset = preset,
                        modifier = Modifier.reveal(index + 5),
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
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.Center) {
                    MonoLabel(
                        "SEU TOKEN FICA APENAS NESTE DISPOSITIVO",
                        color = RichXColors.TextTertiary,
                        fontSize = 9
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun HomeHeader(
    account: Account?,
    collapse: Float,
    onOpenAccounts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = collapse.coerceIn(0f, 1f)
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().reveal(0),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RichXLogo(size = 44.dp - 6.dp * c)
            Text(
                text = "Bom ver você...",
                modifier = Modifier.weight(1f).alpha(c).padding(start = 12.dp, end = 8.dp),
                color = RichXColors.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(RichXColors.SurfaceSoft)
                    .pressable(onClick = onOpenAccounts),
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
                    Icon(
                        Icons.Filled.Person,
                        contentDescription = null,
                        tint = RichXColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .height(122.dp * (1f - c))
                .clipToBounds()
        ) {
            Spacer(Modifier.height(26.dp))
            Text(
                text = "Bom ver você, ${account?.displayName ?: "visitante"}!",
                color = RichXColors.TextPrimary,
                fontSize = 34.sp,
                lineHeight = 39.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1.3).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer {
                    alpha = 1f - c
                    translationY = -16.dp.toPx() * c
                }
            )
        }
    }
}
