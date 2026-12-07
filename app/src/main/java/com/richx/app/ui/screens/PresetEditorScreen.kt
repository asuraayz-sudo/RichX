package com.richx.app.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.richx.app.data.AppData
import com.richx.app.data.Preset
import com.richx.app.ui.components.GlassCard
import com.richx.app.ui.components.MonoLabel
import com.richx.app.ui.components.PresetCard
import com.richx.app.ui.components.PrimaryButton
import com.richx.app.ui.components.RichSwitch
import com.richx.app.ui.components.RichTextField
import com.richx.app.ui.components.ScreenHeader
import com.richx.app.ui.components.SectionHeader
import com.richx.app.ui.theme.RichXColors

@Composable
fun PresetEditorScreen(
    data: AppData,
    presetId: String?,
    onBack: () -> Unit,
    onSave: (Preset, Boolean) -> Unit,
    onDelete: (String) -> Unit
) {
    val existing = data.presets.firstOrNull { it.id == presetId }
    val key = existing?.id ?: "new"
    var draft by remember(key) { mutableStateOf(existing ?: Preset()) }
    var confirmDelete by remember { mutableStateOf(false) }
    val context = LocalContext.current

    fun validate(): Boolean {
        if (draft.name.isBlank()) {
            Toast.makeText(context, "Dê um nome ao preset", Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    if (confirmDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = RichXColors.SurfaceElevated,
            title = { Text("Excluir preset?", color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold) },
            text = { Text("O cartão \"${draft.name}\" será apagado.", color = RichXColors.TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete(existing.id)
                    onBack()
                }) { Text("Excluir", color = RichXColors.Red, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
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
                title = if (existing == null) "Novo preset" else "Editar preset",
                subtitle = "Molde seu cartão de presença",
                onBack = onBack
            )
        }

        item {
            PresetCard(
                preset = draft,
                isActive = false,
                tiltEnabled = data.tilt3d,
                onOpen = {},
                onToggle = {}
            )
        }

        item {
            FieldGroup("Identidade") {
                RichTextField(draft.name, { draft = draft.copy(name = it) }, "Nome do preset")
                Spacer(Modifier.height(10.dp))
                RichTextField(draft.activityName, { draft = draft.copy(activityName = it) }, "Atividade exibida (ex: Jogando RichX)")
                Spacer(Modifier.height(10.dp))
                RichTextField(
                    draft.cardImageUrl,
                    { draft = draft.copy(cardImageUrl = it) },
                    "URL da imagem do card (opcional)",
                    keyboardType = KeyboardType.Uri
                )
            }
        }

        item {
            FieldGroup("Rich Presence") {
                RichTextField(draft.details, { draft = draft.copy(details = it) }, "Detalhes (linha de cima)", singleLine = false, minLines = 2, maxLines = 3)
                Spacer(Modifier.height(10.dp))
                RichTextField(draft.state, { draft = draft.copy(state = it) }, "Estado (linha de baixo)", singleLine = false, minLines = 2, maxLines = 3)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Mostrar tempo decorrido", color = RichXColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text("Conta o tempo desde que você aplicou", color = RichXColors.TextSecondary, fontSize = 12.sp)
                    }
                    RichSwitch(draft.showElapsed, { draft = draft.copy(showElapsed = it) })
                }
            }
        }

        item {
            FieldGroup("Imagens no Discord") {
                RichTextField(draft.appId, { draft = draft.copy(appId = it) }, "Application ID (opcional)", keyboardType = KeyboardType.Number)
                Spacer(Modifier.height(10.dp))
                RichTextField(draft.largeImage, { draft = draft.copy(largeImage = it) }, "Large image key")
                Spacer(Modifier.height(10.dp))
                RichTextField(draft.largeText, { draft = draft.copy(largeText = it) }, "Large image text")
                Spacer(Modifier.height(10.dp))
                RichTextField(draft.smallImage, { draft = draft.copy(smallImage = it) }, "Small image key")
                Spacer(Modifier.height(10.dp))
                RichTextField(draft.smallText, { draft = draft.copy(smallText = it) }, "Small image text")
                Spacer(Modifier.height(12.dp))
                Text(
                    "As imagens usam as assets do Application ID informado. Sem Application ID, o Rich Presence mostra apenas textos, botões e tempo.",
                    color = RichXColors.TextTertiary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }

        item {
            FieldGroup("Botões") {
                RichTextField(draft.button1Label, { draft = draft.copy(button1Label = it) }, "Botão 1 — texto")
                Spacer(Modifier.height(10.dp))
                RichTextField(draft.button1Url, { draft = draft.copy(button1Url = it) }, "Botão 1 — URL (https://…)", keyboardType = KeyboardType.Uri)
                Spacer(Modifier.height(14.dp))
                RichTextField(draft.button2Label, { draft = draft.copy(button2Label = it) }, "Botão 2 — texto")
                Spacer(Modifier.height(10.dp))
                RichTextField(draft.button2Url, { draft = draft.copy(button2Url = it) }, "Botão 2 — URL (https://…)", keyboardType = KeyboardType.Uri)
            }
        }

        item {
            FieldGroup("Status personalizado") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Aplicar junto com o Rich Presence", color = RichXColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text("Um custom status vai além do cartão de presença", color = RichXColors.TextSecondary, fontSize = 12.sp)
                    }
                    RichSwitch(draft.customStatusEnabled, { draft = draft.copy(customStatusEnabled = it) })
                }
                if (draft.customStatusEnabled) {
                    Spacer(Modifier.height(12.dp))
                    RichTextField(draft.customStatusText, { draft = draft.copy(customStatusText = it) }, "Texto do status")
                    Spacer(Modifier.height(10.dp))
                    RichTextField(draft.customStatusEmoji, { draft = draft.copy(customStatusEmoji = it) }, "Emoji (opcional)")
                }
            }
        }

        item {
            Column {
                PrimaryButton("Salvar", {
                    if (validate()) {
                        onSave(draft, false)
                        onBack()
                    }
                })
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF232326))
                        .clickable {
                            if (validate()) {
                                onSave(draft, true)
                                onBack()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Salvar e ativar", color = RichXColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                if (existing != null) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        Modifier.fillMaxWidth().clickable { confirmDelete = true }.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = RichXColors.Red, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("Excluir preset", color = RichXColors.Red, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                MonoLabel("RICHX • CARTÃO DE PRESENÇA", color = RichXColors.TextTertiary, fontSize = 9)
            }
        }
    }
}

@Composable
private fun FieldGroup(title: String, content: @Composable () -> Unit) {
    Column {
        SectionHeader(title)
        Spacer(Modifier.height(10.dp))
        GlassCard(
            Modifier.fillMaxWidth(),
            color = Color(0xFF1C1C1E),
            shape = RoundedCornerShape(24.dp),
            padding = PaddingValues(16.dp)
        ) {
            content()
        }
    }
}
