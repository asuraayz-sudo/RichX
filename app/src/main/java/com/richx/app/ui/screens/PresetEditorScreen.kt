package com.richx.app.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.richx.app.data.AppData
import com.richx.app.data.Preset
import com.richx.app.ui.components.GlassCard
import com.richx.app.ui.components.MonoLabel
import com.richx.app.ui.components.PresetCard
import com.richx.app.ui.components.PrimaryButton
import com.richx.app.ui.components.RichSwitch
import com.richx.app.ui.components.RichTextField
import com.richx.app.ui.components.ScreenHeader
import com.richx.app.ui.motion.frostSource
import com.richx.app.ui.motion.FrostedHeader
import com.richx.app.ui.motion.rememberFrostedState
import com.richx.app.ui.motion.statusBarInset
import com.richx.app.ui.motion.rememberHeaderCollapse
import com.richx.app.ui.components.SectionHeader
import com.richx.app.ui.theme.RichXColors
import coil.compose.AsyncImage
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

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
    var editingDuration by remember { mutableStateOf(false) }
    var durationInput by remember { mutableStateOf("") }
    var pickTarget by remember { mutableStateOf("") }
    val context = LocalContext.current

    fun importImage(uri: Uri, target: String) {
        runCatching {
            val mime = context.contentResolver.getType(uri)
            val name = uri.lastPathSegment.orEmpty().lowercase()
            val ext = when {
                mime == "image/gif" || name.endsWith(".gif") -> "gif"
                mime == "image/webp" || name.endsWith(".webp") -> "webp"
                mime == "image/png" || name.endsWith(".png") -> "png"
                else -> "jpg"
            }
            val dir = File(context.filesDir, "media").apply { mkdirs() }
            val file = File(dir, "${UUID.randomUUID()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Não foi possível ler a imagem")
            draft = when (target) {
                "card" -> draft.copy(cardImageUrl = Uri.fromFile(file).toString())
                "large" -> draft.copy(largeImage = Uri.fromFile(file).toString())
                else -> draft.copy(smallImage = Uri.fromFile(file).toString())
            }
        }.onFailure {
            Toast.makeText(context, it.message ?: "Falha ao importar imagem", Toast.LENGTH_SHORT).show()
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && pickTarget.isNotBlank()) importImage(uri, pickTarget)
    }

    fun pick(target: String) {
        pickTarget = target
        imagePicker.launch("image/*")
    }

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

    if (editingDuration) {
        AlertDialog(
            onDismissRequest = { editingDuration = false },
            containerColor = RichXColors.SurfaceElevated,
            title = { Text("Duração da mídia", color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold) },
            text = {
                Column {
                    Text(
                        "Digite no formato MM:SS ou HH:MM:SS.",
                        color = RichXColors.TextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = durationInput,
                        onValueChange = { durationInput = it },
                        singleLine = true,
                        label = { Text("MM:SS ou HH:MM:SS") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsed = parseMediaDuration(durationInput)
                    if (parsed != null) {
                        draft = draft.copy(mediaDurationSeconds = parsed.coerceIn(0, 14400))
                        editingDuration = false
                    }
                }) { Text("Aplicar", color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { editingDuration = false }) {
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
            title = if (existing == null) "Novo preset" else "Editar preset",
            subtitle = "Molde seu cartão de presença",
            onBack = onBack,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp),
            collapse = headerCollapse
        )

        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().frostSource(hazeState),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 180.dp + topInset, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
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
                RichTextField(draft.activityName, { draft = draft.copy(activityName = it) }, "Nome da atividade (ex: RichX)")
                Spacer(Modifier.height(12.dp))
                MonoLabel("TIPO DE ATIVIDADE", color = RichXColors.TextTertiary, fontSize = 10)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Jogando", 2 to "Ouvindo").forEach { (type, label) ->
                        ActivityTypeChip(label, draft.activityType == type) {
                            draft = draft.copy(activityType = type)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3 to "Assistindo", 5 to "Competindo").forEach { (type, label) ->
                        ActivityTypeChip(label, draft.activityType == type) {
                            draft = draft.copy(activityType = type)
                        }
                    }
                }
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
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Atividade ao lado de Jogando", color = RichXColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text("Usa os detalhes como nome e deixa o cartão só com o estado", color = RichXColors.TextSecondary, fontSize = 12.sp)
                    }
                    RichSwitch(draft.titleOutsideCard, { draft = draft.copy(titleOutsideCard = it) })
                }
                if (draft.activityType == 2 || draft.activityType == 3) {
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Duração da mídia", color = RichXColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text("Barra de progresso que reinicia ao chegar no fim", color = RichXColors.TextSecondary, fontSize = 12.sp)
                        }
                        Text(
                            formatMediaDuration(draft.mediaDurationSeconds),
                            color = RichXColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .pointerInput(draft.mediaDurationSeconds) {
                                    detectTapGestures(
                                        onDoubleTap = {
                                            durationInput = formatMediaDuration(draft.mediaDurationSeconds)
                                            editingDuration = true
                                        }
                                    )
                                }
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                    Slider(
                        value = draft.mediaDurationSeconds.toFloat(),
                        onValueChange = { value ->
                            val duration = (value / 15f).roundToInt().coerceIn(0, 960) * 15
                            draft = draft.copy(
                                mediaDurationSeconds = duration,
                                mediaStartSeconds = draft.mediaStartSeconds.coerceAtMost((duration - 1).coerceAtLeast(0))
                            )
                        },
                        valueRange = 0f..14400f,
                        colors = SliderDefaults.colors(
                            thumbColor = RichXColors.TextPrimary,
                            activeTrackColor = RichXColors.TextPrimary,
                            inactiveTrackColor = RichXColors.SurfaceSoft
                        )
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("00:00", color = RichXColors.TextTertiary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        Text("04:00:00", color = RichXColors.TextTertiary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Início da barra", color = RichXColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Text(
                            formatMediaDuration(draft.mediaStartSeconds.coerceAtMost((draft.mediaDurationSeconds - 1).coerceAtLeast(0))),
                            color = RichXColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Slider(
                        value = draft.mediaStartSeconds.toFloat().coerceIn(0f, (draft.mediaDurationSeconds - 1).coerceAtLeast(0).toFloat()),
                        onValueChange = { value ->
                            draft = draft.copy(
                                mediaStartSeconds = ((value / 5f).roundToInt() * 5)
                                    .coerceIn(0, (draft.mediaDurationSeconds - 1).coerceAtLeast(0))
                            )
                        },
                        valueRange = 0f..(draft.mediaDurationSeconds - 1).coerceAtLeast(1).toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = RichXColors.TextPrimary,
                            activeTrackColor = RichXColors.TextPrimary,
                            inactiveTrackColor = RichXColors.SurfaceSoft
                        )
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Manter início fixo", color = RichXColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text("Não reinicia e não atualiza o tempo automaticamente", color = RichXColors.TextSecondary, fontSize = 12.sp)
                        }
                        RichSwitch(draft.holdMediaProgress, { draft = draft.copy(holdMediaProgress = it) })
                    }
                }
            }
        }

        item {
            FieldGroup("Imagens no Discord") {
                RichTextField(draft.appId, { draft = draft.copy(appId = it) }, "Application ID (opcional — app padrão do RichX)", keyboardType = KeyboardType.Number)
                Spacer(Modifier.height(12.dp))
                RichTextField(draft.largeImage, { draft = draft.copy(largeImage = it) }, "Imagem do preset/RPC — chave, URL ou arquivo")
                Spacer(Modifier.height(8.dp))
                ImagePickerRow(
                    value = draft.largeImage,
                    onPick = { pick("large") },
                    onClear = { draft = draft.copy(largeImage = "") }
                )
                Spacer(Modifier.height(10.dp))
                RichTextField(draft.largeText, { draft = draft.copy(largeText = it) }, "Texto da imagem grande")
                Spacer(Modifier.height(12.dp))
                RichTextField(draft.smallImage, { draft = draft.copy(smallImage = it) }, "Imagem pequena — chave, URL ou arquivo")
                Spacer(Modifier.height(8.dp))
                ImagePickerRow(
                    value = draft.smallImage,
                    onPick = { pick("small") },
                    onClear = { draft = draft.copy(smallImage = "") }
                )
                Spacer(Modifier.height(10.dp))
                RichTextField(draft.smallText, { draft = draft.copy(smallText = it) }, "Texto da imagem pequena")
                Spacer(Modifier.height(12.dp))
                Text(
                    "A imagem grande é a arte do preset nos cards e no Discord. Imagens e GIFs escolhidos do aparelho são enviados uma vez ao catbox.moe para virar URL pública no RPC. Se deixar vazio, o RichX usa o Application ID padrão. Chaves de asset também funcionam.",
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
                        .background(RichXColors.SurfaceElevated)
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
}

private fun formatMediaDuration(totalSeconds: Int): String {
    val seconds = totalSeconds.coerceAtLeast(0)
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val rest = seconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, rest)
    } else {
        "%02d:%02d".format(minutes, rest)
    }
}

private fun parseMediaDuration(text: String): Int? {
    val parts = text.trim().split(":")
    if (parts.isEmpty() || parts.size > 3) return null
    if (parts.any { it.isBlank() || !it.all(Char::isDigit) }) return null
    var total = 0L
    for (part in parts) {
        total = total * 60 + part.toLong()
        if (total > 14400) return null
    }
    return total.toInt()
}

@Composable
private fun ActivityTypeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) RichXColors.TextPrimary else RichXColors.SurfaceElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        Text(
            label,
            color = if (selected) RichXColors.Bg else RichXColors.TextSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ImagePickerRow(value: String, onPick: () -> Unit, onClear: () -> Unit) {
    val hasMedia = value.startsWith("http") || value.startsWith("/") || value.startsWith("file:")
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (hasMedia) {
            AsyncImage(
                model = value,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(RichXColors.SurfaceElevated)
            )
            Spacer(Modifier.width(10.dp))
        }
        Box(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(RichXColors.TextPrimary)
                .clickable(onClick = onPick)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text("Escolher imagem/GIF", color = RichXColors.Bg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        if (value.isNotBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                "Remover",
                color = RichXColors.TextTertiary,
                fontSize = 12.sp,
                modifier = Modifier.clickable(onClick = onClear).padding(horizontal = 6.dp, vertical = 8.dp)
            )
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
            color = RichXColors.Surface,
            shape = RoundedCornerShape(24.dp),
            padding = PaddingValues(16.dp)
        ) {
            content()
        }
    }
}
