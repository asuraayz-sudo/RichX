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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.richx.app.data.Account
import com.richx.app.data.AppData
import com.richx.app.discord.DiscordManager
import com.richx.app.ui.components.BlurEffectCache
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
import com.richx.app.ui.motion.FrostedHeader
import com.richx.app.ui.motion.frostSource
import com.richx.app.ui.motion.pressable
import com.richx.app.ui.motion.rememberFrostedState
import com.richx.app.ui.motion.rememberHeaderCollapse
import com.richx.app.ui.motion.statusBarInset
import com.richx.app.ui.motion.reveal
import com.richx.app.ui.components.SectionHeader
import com.richx.app.ui.theme.RichXColors
import com.richx.app.ui.tr
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun HomeScreen(
    data: AppData,
    connection: DiscordManager.State,
    onOpenDiscord: () -> Unit,
    onOpenEditor: (String) -> Unit,
    onApplyPreset: (String) -> Unit,
    onStop: () -> Unit,
    onOpenAccounts: () -> Unit,
    onNewPreset: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    profileBannerBackground: Boolean
) {
    val account = data.activeAccount
    val activePreset = data.activePreset
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val heroScroll by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset else 520
        }
    }

    Box(Modifier.fillMaxSize()) {
        val hazeState = rememberFrostedState()
        val topInset = statusBarInset()
        val headerCollapse = rememberHeaderCollapse(listState)
        Box(Modifier.fillMaxSize().frostSource(hazeState)) {
            ArtworkBackdrop(activePreset?.artwork.orEmpty(), heroScroll, enabled = data.showArtworkBackground)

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

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 192.dp + topInset, bottom = 220.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item {
                    IdentityCard(
                        account = account,
                    modifier = Modifier.reveal(0),
                    tiltEnabled = data.tilt3d,
                    showBanner = profileBannerBackground,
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

        FrostedHeader(hazeState, Modifier.fillMaxWidth()) {
            HomeHeader(
                account = account,
                collapse = headerCollapse,
                onOpenAccounts = onOpenAccounts,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp)
            )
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
    val density = LocalDensity.current
    var rootPosition by remember { mutableStateOf(Offset.Zero) }
    var collapsedAbsolute by remember { mutableStateOf(Offset.Zero) }
    val rowHeight = 44.dp
    val expandedTop = 26.dp
    val expandedY = with(density) { (rowHeight + expandedTop).toPx() }
    val logoSize = rowHeight - 6.dp * c
    val scale = 1f + (0.62f - 1f) * c
    val blurPx = sin(c * PI.toFloat()) * 26f

    Box(
        modifier
            .fillMaxWidth()
            .height(rowHeight + 122.dp * (1f - c))
            .onGloballyPositioned { rootPosition = it.positionInRoot() }
    ) {
        Row(
            Modifier.fillMaxWidth().height(rowHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RichXLogo(size = logoSize)
            Text(
                text = tr("Início", "Home"),
                color = RichXColors.TextPrimary,
                fontSize = 21.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
                maxLines = 1,
                modifier = Modifier
                    .padding(start = 12.dp)
                    .graphicsLayer { alpha = 0f }
                    .onGloballyPositioned { coords ->
                        collapsedAbsolute = coords.positionInRoot()
                    }
            )
            Spacer(Modifier.weight(1f))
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
        Box(
            Modifier
                .offset {
                    val targetX = collapsedAbsolute.x - rootPosition.x
                    val targetY = collapsedAbsolute.y - rootPosition.y
                    val x = targetX * c
                    val y = expandedY + (targetY - expandedY) * c
                    IntOffset(x.roundToInt(), y.roundToInt())
                }
                .wrapContentHeight(unbounded = true)
                .fillMaxWidth()
                .padding(end = 64.dp)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = scale
                    scaleY = scale
                    renderEffect = BlurEffectCache.element(
                        blurPx,
                        android.graphics.Shader.TileMode.DECAL
                    )
                }
        ) {
            Text(
                text = tr(
                    "Bom ver você, ${account?.displayName ?: "visitante"}!",
                    "Good to see you, ${account?.displayName ?: "guest"}!"
                ),
                color = RichXColors.TextPrimary,
                fontSize = 34.sp,
                lineHeight = 39.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1.3).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = (1f - c * 1.6f).coerceIn(0f, 1f) }
            )
            Text(
                text = tr("Início", "Home"),
                color = RichXColors.TextPrimary,
                fontSize = 34.sp,
                lineHeight = 39.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1.3).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = ((c - 0.25f) / 0.75f).coerceIn(0f, 1f) }
            )
        }
    }
}
