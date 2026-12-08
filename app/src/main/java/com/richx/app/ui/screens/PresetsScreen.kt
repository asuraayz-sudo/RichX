package com.richx.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.richx.app.data.AppData
import com.richx.app.ui.components.EmptyState
import com.richx.app.ui.components.GlassCard
import com.richx.app.ui.components.MonoLabel
import com.richx.app.ui.components.PresetCard
import com.richx.app.ui.components.RichSearchField
import com.richx.app.ui.components.ScreenHeader
import com.richx.app.ui.motion.pressable
import com.richx.app.ui.motion.frostSource
import com.richx.app.ui.motion.FrostedHeader
import com.richx.app.ui.motion.rememberFrostedState
import com.richx.app.ui.motion.statusBarInset
import com.richx.app.ui.motion.rememberHeaderCollapse
import com.richx.app.ui.motion.reveal
import com.richx.app.ui.theme.RichXColors

@Composable
fun PresetsScreen(
    data: AppData,
    onOpenEditor: (String) -> Unit,
    onApply: (String) -> Unit,
    onStop: () -> Unit,
    onNew: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = data.presets.filter { preset ->
        query.isBlank() ||
            preset.name.contains(query, ignoreCase = true) ||
            preset.details.contains(query, ignoreCase = true) ||
            preset.state.contains(query, ignoreCase = true) ||
            preset.activityName.contains(query, ignoreCase = true) ||
            preset.customStatusText.contains(query, ignoreCase = true)
    }

    val listState = rememberLazyListState()
    val headerCollapse = rememberHeaderCollapse(listState)
    val hazeState = rememberFrostedState()
    val topInset = statusBarInset()

    Box(Modifier.fillMaxSize()) {
        FrostedHeader(hazeState, Modifier.fillMaxWidth()) {
        ScreenHeader(
            title = "Presets",
            subtitle = "${data.presets.size} cartões • ${if (data.enabled) "presença ativa" else "presença parada"}",
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp),
            collapse = headerCollapse,
            trailing = {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(RichXColors.TextPrimary)
                        .pressable(onClick = onNew)
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = RichXColors.Bg, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Novo", color = RichXColors.Bg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
            Icon(Icons.Filled.Search, contentDescription = null, tint = RichXColors.TextTertiary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            RichSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Pesquisar presets",
                modifier = Modifier.weight(1f)
            )
        }
        }

        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().frostSource(hazeState),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 238.dp + topInset, bottom = 210.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        when {
            data.presets.isEmpty() -> item {
                EmptyState(
                    title = "Nenhum preset ainda",
                    subtitle = "Monte seu cartão de presença com imagens, botões e status personalizado.",
                    action = {
                        Row(
                            Modifier
                                .clip(CircleShape)
                                .background(RichXColors.TextPrimary)
                                .pressable(onClick = onNew)
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Novo preset", color = RichXColors.Bg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                )
            }

            filtered.isEmpty() -> item {
                EmptyState(
                    title = "Nada encontrado",
                    subtitle = "Nenhum preset combina com \"$query\"."
                )
            }

            else -> itemsIndexed(filtered, key = { _, p -> p.id }) { index, preset ->
                PresetCard(
                    preset = preset,
                    modifier = Modifier.reveal(index),
                    isActive = data.enabled && preset.id == data.activePresetId,
                    tiltEnabled = data.tilt3d,
                    onOpen = { onOpenEditor(preset.id) },
                    onToggle = {
                        if (data.enabled && preset.id == data.activePresetId) onStop() else onApply(preset.id)
                    }
                )
            }
        }

        item {
            GlassCard(
                Modifier.fillMaxWidth().pressable(onClick = onNew),
                color = RichXColors.Card,
                shape = RoundedCornerShape(24.dp),
                padding = PaddingValues(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(46.dp).clip(CircleShape).background(RichXColors.SurfaceSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = RichXColors.TextPrimary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Novo preset", color = RichXColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "Detalhes, imagens, botões e custom status",
                            color = RichXColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                    MonoLabel("CRIAR", color = RichXColors.TextTertiary, fontSize = 10)
                }
            }
        }
    }
    }
}
