package com.richx.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.richx.app.data.AppData
import com.richx.app.data.AutomationCondition
import com.richx.app.data.AutomationGraph
import com.richx.app.data.AutomationLink
import com.richx.app.data.AutomationNode
import com.richx.app.data.Preset
import com.richx.app.ui.components.CircleIconButton
import com.richx.app.ui.components.InfoRow
import com.richx.app.ui.components.MonoLabel
import com.richx.app.ui.components.RichSwitch
import com.richx.app.ui.components.RichTextField
import com.richx.app.ui.theme.RichXColors
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

private val EventWidth = 256.dp
private val RpcWidth = 192.dp
private val LyricsWidth = 208.dp
private val EventAnchorY = 22.dp
private val RpcAnchorY = 46.dp
private val RpcLyricsAnchorY = 148.dp
private val LyricsAnchorY = 24.dp
private val Fields = listOf("name" to "Nome da atividade", "details" to "Detalhes", "state" to "Estado")
private val EventTypes = listOf(2 to "Ouvindo", 0 to "Jogando", 3 to "Assistindo", 1 to "Transmitindo")

private data class ConditionEdit(val nodeId: String, val index: Int, val text: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutomationScreen(
    data: AppData,
    onBack: () -> Unit,
    onSave: (AutomationGraph) -> Unit
) {
    val density = LocalDensity.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var nodes by remember { mutableStateOf(data.automation.nodes) }
    var links by remember { mutableStateOf(data.automation.links) }
    var enabled by remember { mutableStateOf(data.automation.enabled) }
    var autoStart by remember { mutableStateOf(data.automation.autoStart) }
    var scale by remember { mutableFloatStateOf(0.72f) }
    var editCondition by remember { mutableStateOf<ConditionEdit?>(null) }
    var pan by remember {
        mutableStateOf(with(density) { Offset(16.dp.toPx(), 132.dp.toPx()) })
    }
    var linkFrom by remember { mutableStateOf<String?>(null) }
    var linkPoint by remember { mutableStateOf<Offset?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var lrcTarget by remember { mutableStateOf<String?>(null) }

    fun updateNode(id: String, transform: (AutomationNode) -> AutomationNode) {
        nodes = nodes.map { if (it.id == id) transform(it) else it }
    }

    fun removeNode(id: String) {
        nodes = nodes.filterNot { it.id == id }
        links = links.filterNot { it.from == id || it.to == id }
        if (linkFrom == id) {
            linkFrom = null
            linkPoint = null
        }
    }

    val lrcPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target = lrcTarget
        lrcTarget = null
        if (uri == null || target == null) return@rememberLauncherForActivityResult
        val dir = File(context.filesDir, "lyrics").apply { mkdirs() }
        val file = File(dir, UUID.randomUUID().toString() + ".lrc")
        val copied = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            } ?: return@runCatching false
            true
        }.getOrDefault(false)
        if (copied) updateNode(target) { it.copy(lrcPath = file.absolutePath) }
    }

    fun toScreen(x: Float, y: Float): Offset {
        val d = density.density
        return Offset(pan.x + x * d * scale, pan.y + y * d * scale)
    }

    fun toWorld(point: Offset): Offset {
        val d = density.density * scale
        return Offset((point.x - pan.x) / d, (point.y - pan.y) / d)
    }

    fun startLink(id: String) {
        val node = nodes.firstOrNull { it.id == id } ?: return
        linkFrom = id
        val x = if (node.isEvent) node.x + EventWidth.value else node.x + RpcWidth.value
        val y = if (node.isEvent) node.y + EventAnchorY.value else node.y + RpcLyricsAnchorY.value
        linkPoint = toScreen(x, y)
        focusManager.clearFocus()
    }

    fun endLink() {
        val from = linkFrom
        val point = linkPoint
        linkFrom = null
        linkPoint = null
        if (from == null || point == null) return
        val source = nodes.firstOrNull { it.id == from } ?: return
        val world = toWorld(point)
        val target = if (source.isEvent) {
            nodes.firstOrNull { node ->
                if (node.isEvent || node.isLyrics) return@firstOrNull false
                val dx = node.x - world.x
                val dy = (node.y + RpcAnchorY.value) - world.y
                val hitRadius = 32f / scale
                val nearDot = kotlin.math.hypot(dx, dy) <= hitRadius
                val margin = 10f / scale
                val onCard = world.x >= node.x - margin &&
                    world.x <= node.x + RpcWidth.value + margin &&
                    world.y >= node.y - margin &&
                    world.y <= node.y + 300f
                nearDot || onCard
            }
        } else {
            nodes.firstOrNull { node ->
                if (!node.isLyrics) return@firstOrNull false
                val dx = node.x - world.x
                val dy = (node.y + LyricsAnchorY.value) - world.y
                val hitRadius = 32f / scale
                val nearDot = kotlin.math.hypot(dx, dy) <= hitRadius
                val margin = 10f / scale
                val onCard = world.x >= node.x - margin &&
                    world.x <= node.x + LyricsWidth.value + margin &&
                    world.y >= node.y - margin &&
                    world.y <= node.y + 220f
                nearDot || onCard
            }
        } ?: return
        if (source.isEvent) {
            if (links.none { it.from == from && it.to == target.id }) {
                links = links + AutomationLink(from, target.id)
            }
        } else {
            links = links.filterNot { link ->
                link.from == from && nodes.firstOrNull { it.id == link.to }?.isLyrics == true
            } + AutomationLink(from, target.id)
        }
    }

    fun canvasCenter(): Offset {
        if (canvasSize.width <= 0 || canvasSize.height <= 0) return Offset(140f, 220f)
        return toWorld(Offset(canvasSize.width / 2f, canvasSize.height / 2f))
    }

    fun addEvent() {
        val center = canvasCenter()
        nodes = nodes + AutomationNode(
            kind = "event",
            x = center.x - EventWidth.value / 2f,
            y = center.y - 150f
        )
    }

    fun addRpc() {
        val center = canvasCenter()
        nodes = nodes + AutomationNode(
            kind = "rpc",
            x = center.x - RpcWidth.value / 2f,
            y = center.y - 130f
        )
    }

    fun addLyrics() {
        val center = canvasCenter()
        nodes = nodes + AutomationNode(
            kind = "lyrics",
            x = center.x - LyricsWidth.value / 2f,
            y = center.y - 90f
        )
    }

    fun saveAndExit() {
        onSave(AutomationGraph(enabled = enabled, autoStart = autoStart, nodes = nodes, links = links))
        onBack()
    }

    BackHandler { saveAndExit() }


    val lyricsOutlets = links.mapNotNull { link ->
        val from = nodes.firstOrNull { it.id == link.from }
        val to = nodes.firstOrNull { it.id == link.to }
        if (from != null && from.isEvent && from.lyricsEnabled && from.activityType == 2 &&
            to != null && !to.isEvent && !to.isLyrics
        ) link.to else null
    }.toSet()

    Box(Modifier.fillMaxSize().background(RichXColors.Bg).onSizeChanged { canvasSize = it }) {
        Canvas(Modifier.fillMaxSize()) {
            val step = 30.dp.toPx() * scale
            if (step > 4f) {
                val startX = ((pan.x % step) + step) % step - step
                val startY = ((pan.y % step) + step) % step - step
                var x = startX
                while (x < size.width + step) {
                    var y = startY
                    while (y < size.height + step) {
                        drawCircle(
                            color = RichXColors.TextPrimary.copy(alpha = 0.07f),
                            radius = 1.1.dp.toPx(),
                            center = Offset(x, y)
                        )
                        y += step
                    }
                    x += step
                }
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures {
                        focusManager.clearFocus()
                        keyboard?.hide()
                    }
                }
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, panChange, zoom, _ ->
                        val next = (scale * zoom).coerceIn(0.02f, 3f)
                        val factor = next / scale
                        pan = centroid + (pan - centroid) * factor + panChange
                        scale = next
                    }
                }
        )

        Box(
            Modifier
                .size(2000.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = pan.x
                    translationY = pan.y
                    transformOrigin = TransformOrigin(0f, 0f)
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val d = density.density
                val byId = nodes.associateBy { it.id }
                for (link in links) {
                    val from = byId[link.from] ?: continue
                    val to = byId[link.to] ?: continue
                    val start: Offset
                    val end: Offset
                    if (from.isEvent && !to.isEvent && !to.isLyrics) {
                        start = Offset((from.x + EventWidth.value) * d, (from.y + EventAnchorY.value) * d)
                        end = Offset(to.x * d, (to.y + RpcAnchorY.value) * d)
                    } else if (!from.isEvent && !from.isLyrics && to.isLyrics) {
                        start = Offset((from.x + RpcWidth.value) * d, (from.y + RpcLyricsAnchorY.value) * d)
                        end = Offset(to.x * d, (to.y + LyricsAnchorY.value) * d)
                    } else {
                        continue
                    }
                    val path = Path().apply {
                        moveTo(start.x, start.y)
                        val bend = (end.x - start.x) * 0.5f
                        cubicTo(start.x + bend, start.y, end.x - bend, end.y, end.x, end.y)
                    }
                    drawPath(
                        path = path,
                        color = RichXColors.TextPrimary.copy(alpha = 0.42f),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawCircle(RichXColors.TextPrimary.copy(alpha = 0.7f), radius = 3.dp.toPx(), center = end)
                }
            }

            for (node in nodes) {
                if (node.isEvent) {
                    EventNode(
                        node = node,
                        modifier = Modifier.offset(x = node.x.dp, y = node.y.dp),
                        scale = scale,
                        linking = linkFrom == node.id,
                        onMove = { dx, dy -> updateNode(node.id) { it.copy(x = it.x + dx, y = it.y + dy) } },
                        onDelete = { removeNode(node.id) },
                        onChange = { updated -> updateNode(node.id) { updated } },
                        onToggleLyrics = { enabling ->
                            if (!enabling) {
                                val rpcIds = links.filter { it.from == node.id }.map { it.to }.toSet()
                                val lyricsIds = nodes.filter { it.isLyrics }.map { it.id }.toSet()
                                links = links.filterNot { it.from in rpcIds && it.to in lyricsIds }
                            }
                            updateNode(node.id) { current ->
                                if (enabling) current.copy(activityType = 2, lyricsEnabled = true)
                                else current.copy(lyricsEnabled = false)
                            }
                        },
                        onEditCondition = { index, text ->
                            editCondition = ConditionEdit(node.id, index, text)
                        },
                        onLinkStart = { startLink(node.id) },
                        onLinkDrag = { delta -> linkPoint = linkPoint?.plus(delta * scale) },
                        onLinkEnd = { endLink() },
                        onLinkCancel = {
                            linkFrom = null
                            linkPoint = null
                        }
                    )
                } else if (node.isLyrics) {
                    LyricsNode(
                        node = node,
                        modifier = Modifier.offset(x = node.x.dp, y = node.y.dp),
                        scale = scale,
                        linking = linkFrom != null,
                        onMove = { dx, dy -> updateNode(node.id) { it.copy(x = it.x + dx, y = it.y + dy) } },
                        onDelete = { removeNode(node.id) },
                        onChange = { updated -> updateNode(node.id) { updated } },
                        onPickLrc = {
                            lrcTarget = node.id
                            lrcPicker.launch(arrayOf("text/plain", "application/octet-stream", "*/*"))
                        }
                    )
                } else {
                    RpcNode(
                        node = node,
                        presets = data.presets,
                        modifier = Modifier.offset(x = node.x.dp, y = node.y.dp),
                        scale = scale,
                        linking = linkFrom != null,
                        lyricsOutlet = node.id in lyricsOutlets,
                        lyricsLinking = linkFrom == node.id,
                        onMove = { dx, dy -> updateNode(node.id) { it.copy(x = it.x + dx, y = it.y + dy) } },
                        onDelete = { removeNode(node.id) },
                        onChange = { updated -> updateNode(node.id) { updated } },
                        onLyricsLinkStart = { startLink(node.id) },
                        onLyricsLinkDrag = { delta -> linkPoint = linkPoint?.plus(delta * scale) },
                        onLyricsLinkEnd = { endLink() },
                        onLyricsLinkCancel = {
                            linkFrom = null
                            linkPoint = null
                        }
                    )
                }
            }
        }

        Row(
            Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(top = 78.dp, start = 16.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(RichXColors.Surface)
                .border(1.dp, RichXColors.Stroke, RoundedCornerShape(16.dp))
                .padding(start = 12.dp, end = 6.dp, top = 3.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Iniciar RPC sozinho", color = RichXColors.TextSecondary, fontSize = 11.sp)
            Spacer(Modifier.width(6.dp))
            RichSwitch(autoStart, { autoStart = it })
        }

        if (linkFrom != null && linkPoint != null) {
            val source = nodes.firstOrNull { it.id == linkFrom }
            if (source != null) {
                val sx = if (source.isEvent) source.x + EventWidth.value else source.x + RpcWidth.value
                val sy = if (source.isEvent) source.y + EventAnchorY.value else source.y + RpcLyricsAnchorY.value
                val start = toScreen(sx, sy)
                val end = linkPoint ?: Offset.Zero
                Canvas(Modifier.fillMaxSize()) {
                    val path = Path().apply {
                        moveTo(start.x, start.y)
                        val bend = (end.x - start.x) * 0.5f
                        cubicTo(start.x + bend, start.y, end.x - bend, end.y, end.x, end.y)
                    }
                    drawPath(
                        path = path,
                        color = RichXColors.TextPrimary.copy(alpha = 0.75f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawCircle(RichXColors.TextPrimary, radius = 5.dp.toPx(), center = end)
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIconButton(Icons.Filled.ArrowBack, onClick = { saveAndExit() })
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    "Automatizar",
                    color = RichXColors.TextPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                )
                MonoLabel(
                    "${nodes.count { it.isEvent }} EVENTOS · ${nodes.count { !it.isEvent && !it.isLyrics }} RPCS" +
                        if (nodes.any { it.isLyrics }) " · ${nodes.count { it.isLyrics }} LETRAS" else "",
                    color = RichXColors.TextTertiary,
                    fontSize = 9
                )
            }
            RichSwitch(enabled, { enabled = it })
            Spacer(Modifier.width(6.dp))
            CircleIconButton(Icons.Filled.Check, onClick = { saveAndExit() })
        }

        if (linkFrom != null) {
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 82.dp)
                    .clip(CircleShape)
                    .background(RichXColors.SurfaceSoft)
                    .border(1.dp, RichXColors.StrokeStrong, CircleShape)
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val source = nodes.firstOrNull { it.id == linkFrom }
                Text(
                    if (source?.isEvent == true) "Solte na pontinha do RPC"
                    else "Solte na pontinha da Letra RPC",
                    color = RichXColors.TextPrimary,
                    fontSize = 12.sp
                )
            }
        }

        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
                .clip(CircleShape)
                .background(RichXColors.TextPrimary)
                .clickable { showAdd = true }
                .padding(horizontal = 22.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = RichXColors.Bg, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Adicionar", color = RichXColors.Bg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }

        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 20.dp)
                .size(42.dp)
                .clip(CircleShape)
                .background(RichXColors.Surface)
                .border(1.dp, RichXColors.Stroke, CircleShape)
                .clickable {
                    scale = 0.72f
                    pan = with(density) { Offset(16.dp.toPx(), 132.dp.toPx()) }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = "Centralizar", tint = RichXColors.TextSecondary, modifier = Modifier.size(18.dp))
        }

        if (nodes.isEmpty()) {
            Column(
                Modifier.align(Alignment.Center).padding(horizontal = 46.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Monte seu fluxo",
                    color = RichXColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Adicione um evento, escolha o RPC e arraste a pontinha do evento até o RPC. Ative ♪ no evento Ouvindo para conectar uma Letra RPC.",
                    color = RichXColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }
        }
    }

    editCondition?.let { target ->
        ConditionEditDialog(
            initialText = target.text,
            onDismiss = { editCondition = null },
            onApply = { text ->
                updateNode(target.nodeId) { node ->
                    if (target.index in node.conditions.indices) {
                        val list = node.conditions.toMutableList()
                        list[target.index] = list[target.index].copy(text = text)
                        node.copy(conditions = list)
                    } else {
                        node
                    }
                }
                editCondition = null
            }
        )
    }

    if (showAdd) {
        ModalBottomSheet(
            onDismissRequest = { showAdd = false },
            containerColor = RichXColors.Surface,
            contentColor = RichXColors.TextPrimary
        ) {
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
                MonoLabel("ADICIONAR AO FLUXO", color = RichXColors.TextTertiary, fontSize = 9)
                Spacer(Modifier.height(6.dp))
                InfoRow(
                    icon = Icons.Filled.Notifications,
                    title = "Evento",
                    subtitle = "Quando um RPC da sua conta estiver ativo",
                    onClick = {
                        addEvent()
                        showAdd = false
                    }
                )
                InfoRow(
                    icon = Icons.Filled.PlayArrow,
                    title = "RPC personalizado",
                    subtitle = "Um cartão de preset para ativar",
                    onClick = {
                        addRpc()
                        showAdd = false
                    }
                )
                InfoRow(
                    icon = Icons.Filled.Search,
                    title = "Letra RPC",
                    subtitle = "Sincroniza a letra no Estado de um RPC custom",
                    onClick = {
                        addLyrics()
                        showAdd = false
                    }
                )
            }
        }
    }
}

@Composable
private fun ConditionEditDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RichXColors.SurfaceElevated,
        title = {
            Text("Editar condição", color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold)
        },
        text = {
            RichTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = "Digite o texto",
                modifier = Modifier.focusRequester(focusRequester)
            )
        },
        confirmButton = {
            TextButton(onClick = { onApply(text) }) {
                Text("Aplicar", color = RichXColors.TextPrimary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = RichXColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun EventNode(
    node: AutomationNode,
    modifier: Modifier,
    scale: Float,
    linking: Boolean,
    onMove: (Float, Float) -> Unit,
    onDelete: () -> Unit,
    onChange: (AutomationNode) -> Unit,
    onToggleLyrics: (Boolean) -> Unit,
    onEditCondition: (Int, String) -> Unit,
    onLinkStart: () -> Unit,
    onLinkDrag: (Offset) -> Unit,
    onLinkEnd: () -> Unit,
    onLinkCancel: () -> Unit
) {
    val density = LocalDensity.current
    Box(modifier.width(EventWidth)) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(RichXColors.Surface)
                .border(1.dp, if (linking) RichXColors.TextPrimary.copy(alpha = 0.55f) else RichXColors.Stroke, RoundedCornerShape(22.dp))
                .padding(14.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .pointerInput(node.id, scale) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            val d = density.density
                            onMove(drag.x / d, drag.y / d)
                        }
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(RichXColors.TextPrimary))
                Spacer(Modifier.width(8.dp))
                MonoLabel("EVENTO", color = RichXColors.TextSecondary, fontSize = 9)
                Spacer(Modifier.weight(1f))
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "Remover evento",
                    tint = RichXColors.TextTertiary,
                    modifier = Modifier.size(16.dp).clickable(onClick = onDelete)
                )
            }
            Spacer(Modifier.height(11.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EventTypes.take(2).forEach { (type, label) ->
                    TypeChip(label, node.activityType == type, Modifier.weight(1f)) {
                        onChange(node.copy(activityType = type))
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EventTypes.drop(2).forEach { (type, label) ->
                    TypeChip(label, node.activityType == type, Modifier.weight(1f)) {
                        onChange(node.copy(activityType = type))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonoLabel("CONDIÇÕES", color = RichXColors.TextTertiary, fontSize = 8, modifier = Modifier.weight(1f))
                if (node.conditions.size > 1) {
                    Text(
                        if (node.matchAll) "TODAS" else "QUALQUER",
                        color = RichXColors.TextSecondary,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.clickable { onChange(node.copy(matchAll = !node.matchAll)) }
                    )
                }
            }
            Spacer(Modifier.height(7.dp))
            for ((index, condition) in node.conditions.withIndex()) {
                ConditionRow(
                    condition = condition,
                    canRemove = node.conditions.size > 1,
                    showLyricsButton = index == 0 && node.activityType == 2,
                    lyricsEnabled = node.lyricsEnabled,
                    onToggleLyrics = { onToggleLyrics(!node.lyricsEnabled) },
                    onEdit = { onEditCondition(index, condition.text) },
                    onChange = { updated ->
                        val list = node.conditions.toMutableList()
                        list[index] = updated
                        onChange(node.copy(conditions = list))
                    },
                    onRemove = {
                        onChange(node.copy(conditions = node.conditions.filterIndexed { i, _ -> i != index }))
                    }
                )
                if (index != node.conditions.lastIndex) Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(9.dp))
            Row(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        onChange(node.copy(conditions = node.conditions + AutomationCondition()))
                    }
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = RichXColors.TextSecondary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(5.dp))
                Text("Adicionar condição", color = RichXColors.TextSecondary, fontSize = 11.sp)
            }
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 9.dp, y = EventAnchorY - 10.dp)
                .size(20.dp)
                .clip(CircleShape)
                .background(if (linking) RichXColors.TextPrimary else RichXColors.SurfaceSoft)
                .border(1.dp, RichXColors.StrokeStrong, CircleShape)
                .pointerInput(node.id, scale) {
                    detectDragGestures(
                        onDragStart = { onLinkStart() },
                        onDrag = { change, drag ->
                            change.consume()
                            onLinkDrag(drag)
                        },
                        onDragEnd = { onLinkEnd() },
                        onDragCancel = { onLinkCancel() }
                    )
                }
        )
    }
}

@Composable
private fun TypeChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) RichXColors.TextPrimary else RichXColors.SurfaceSoft)
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) RichXColors.Bg else RichXColors.TextSecondary,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConditionRow(
    condition: AutomationCondition,
    canRemove: Boolean,
    showLyricsButton: Boolean = false,
    lyricsEnabled: Boolean = false,
    onToggleLyrics: (() -> Unit)? = null,
    onEdit: () -> Unit,
    onChange: (AutomationCondition) -> Unit,
    onRemove: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(RichXColors.SurfaceSoft)
                        .clickable { menu = true }
                        .padding(start = 8.dp, end = 5.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        Fields.firstOrNull { it.first == condition.field }?.second ?: Fields.first().second,
                        color = RichXColors.TextSecondary,
                        fontSize = 10.sp
                    )
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = RichXColors.TextTertiary, modifier = Modifier.size(13.dp))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    Fields.forEach { (field, label) ->
                        DropdownMenuItem(
                            text = { Text(label, fontSize = 13.sp, color = RichXColors.TextPrimary) },
                            onClick = {
                                onChange(condition.copy(field = field))
                                menu = false
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            Row(
                Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (condition.exact) RichXColors.TextPrimary else Color.Transparent)
                    .border(1.dp, if (condition.exact) Color.Transparent else RichXColors.StrokeStrong, RoundedCornerShape(9.dp))
                    .clickable { onChange(condition.copy(exact = !condition.exact)) }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "=",
                    color = if (condition.exact) RichXColors.Bg else RichXColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    if (condition.exact) "igual" else "contém",
                    color = if (condition.exact) RichXColors.Bg else RichXColors.TextTertiary,
                    fontSize = 9.sp
                )
            }
            if (showLyricsButton && onToggleLyrics != null) {
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (lyricsEnabled) RichXColors.TextPrimary else Color.Transparent)
                        .border(
                            1.dp,
                            if (lyricsEnabled) Color.Transparent else RichXColors.StrokeStrong,
                            RoundedCornerShape(9.dp)
                        )
                        .clickable(onClick = onToggleLyrics)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        "♪",
                        color = if (lyricsEnabled) RichXColors.Bg else RichXColors.TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            if (canRemove) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "Remover condição",
                    tint = RichXColors.TextTertiary,
                    modifier = Modifier.size(14.dp).clickable(onClick = onRemove)
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(RichXColors.SurfaceSoft)
                .border(1.dp, RichXColors.Stroke, RoundedCornerShape(18.dp))
                .clickable(onClick = onEdit)
                .padding(horizontal = 16.dp, vertical = 15.dp)
        ) {
            Text(
                condition.text.ifBlank { "Digite o texto" },
                color = if (condition.text.isBlank()) RichXColors.TextTertiary else RichXColors.TextPrimary,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RpcNode(
    node: AutomationNode,
    presets: List<Preset>,
    modifier: Modifier,
    scale: Float,
    linking: Boolean,
    lyricsOutlet: Boolean,
    lyricsLinking: Boolean,
    onMove: (Float, Float) -> Unit,
    onDelete: () -> Unit,
    onChange: (AutomationNode) -> Unit,
    onLyricsLinkStart: () -> Unit,
    onLyricsLinkDrag: (Offset) -> Unit,
    onLyricsLinkEnd: () -> Unit,
    onLyricsLinkCancel: () -> Unit
) {
    val density = LocalDensity.current
    val selected = presets.firstOrNull { it.id == node.presetId }
    var menu by remember { mutableStateOf(false) }
    Box(modifier.width(RpcWidth)) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(RichXColors.Surface)
                .border(
                    1.dp,
                    if (linking) RichXColors.TextPrimary.copy(alpha = 0.45f) else RichXColors.Stroke,
                    RoundedCornerShape(20.dp)
                )
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .background(RichXColors.SurfaceSoft)
            ) {
                val art = selected?.artwork.orEmpty()
                if (art.isNotBlank()) {
                    AsyncImage(
                        model = art,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = RichXColors.TextTertiary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        MonoLabel("RPC CUSTOM", color = RichXColors.TextTertiary, fontSize = 8)
                    }
                }
            }
            Column(Modifier.padding(13.dp)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .pointerInput(node.id, scale) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                val d = density.density
                                onMove(drag.x / d, drag.y / d)
                            }
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(RichXColors.TextTertiary))
                    Spacer(Modifier.width(8.dp))
                    MonoLabel("RPC", color = RichXColors.TextSecondary, fontSize = 9)
                    Spacer(Modifier.weight(1f))
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Remover RPC",
                        tint = RichXColors.TextTertiary,
                        modifier = Modifier.size(16.dp).clickable(onClick = onDelete)
                    )
                }
                Spacer(Modifier.height(9.dp))
                Box {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RichXColors.SurfaceSoft)
                            .clickable { menu = true }
                            .padding(10.dp)
                    ) {
                        Text(
                            selected?.name?.takeIf { it.isNotBlank() } ?: "Escolher cartão",
                            color = if (selected != null) RichXColors.TextPrimary else RichXColors.TextTertiary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            selected?.subtitle?.takeIf { it.isNotBlank() } ?: "Preset do RichX",
                            color = RichXColors.TextSecondary,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        if (presets.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Nenhum preset criado", color = RichXColors.TextSecondary, fontSize = 13.sp) },
                                onClick = { menu = false }
                            )
                        }
                        presets.forEach { preset ->
                            DropdownMenuItem(
                                text = { Text(preset.name.ifBlank { "Sem nome" }, color = RichXColors.TextPrimary, fontSize = 13.sp) },
                                onClick = {
                                    onChange(node.copy(presetId = preset.id))
                                    menu = false
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                MonoLabel(
                    if (selected == null) "ESCOLHA UM CARTÃO" else "PRONTO",
                    color = RichXColors.TextTertiary,
                    fontSize = 8
                )
            }
        }
        Box(
            Modifier
                .align(Alignment.TopStart)
                .offset(x = (-9).dp, y = RpcAnchorY - 10.dp)
                .size(20.dp)
                .clip(CircleShape)
                .background(if (linking) RichXColors.TextPrimary else RichXColors.SurfaceSoft)
                .border(1.dp, RichXColors.StrokeStrong, CircleShape)
        )
        if (lyricsOutlet) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 9.dp, y = RpcLyricsAnchorY - 10.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (lyricsLinking) RichXColors.TextPrimary else RichXColors.SurfaceSoft)
                    .border(1.dp, RichXColors.StrokeStrong, CircleShape)
                    .pointerInput(node.id, scale) {
                        detectDragGestures(
                            onDragStart = { onLyricsLinkStart() },
                            onDrag = { change, drag ->
                                change.consume()
                                onLyricsLinkDrag(drag)
                            },
                            onDragEnd = { onLyricsLinkEnd() },
                            onDragCancel = { onLyricsLinkCancel() }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("♪", color = RichXColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LyricsNode(
    node: AutomationNode,
    modifier: Modifier,
    scale: Float,
    linking: Boolean,
    onMove: (Float, Float) -> Unit,
    onDelete: () -> Unit,
    onChange: (AutomationNode) -> Unit,
    onPickLrc: () -> Unit
) {
    val density = LocalDensity.current
    val fileName = node.lrcPath.takeIf { it.isNotBlank() }?.let { File(it).name }
    Box(modifier.width(LyricsWidth)) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(RichXColors.Surface)
                .border(1.dp, if (linking) RichXColors.TextPrimary.copy(alpha = 0.55f) else RichXColors.Stroke, RoundedCornerShape(20.dp))
                .padding(14.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .pointerInput(node.id, scale) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            val d = density.density
                            onMove(drag.x / d, drag.y / d)
                        }
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(RichXColors.TextPrimary))
                Spacer(Modifier.width(8.dp))
                MonoLabel("LETRA RPC", color = RichXColors.TextSecondary, fontSize = 9)
                Spacer(Modifier.weight(1f))
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "Remover Letra RPC",
                    tint = RichXColors.TextTertiary,
                    modifier = Modifier.size(16.dp).clickable(onClick = onDelete)
                )
            }
            Spacer(Modifier.height(10.dp))
            MonoLabel("ESTADO DO RPC", color = RichXColors.TextTertiary, fontSize = 8)
            Spacer(Modifier.height(4.dp))
            Text(
                "Usa Detalhes do Ouvindo",
                color = RichXColors.TextPrimary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
            Text(
                "LRCLIB + lyrics.ovh",
                color = RichXColors.TextTertiary,
                fontSize = 10.sp
            )
            Spacer(Modifier.height(10.dp))
            if (fileName == null) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(RichXColors.SurfaceSoft)
                        .clickable(onClick = onPickLrc)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Importar .lrc", color = RichXColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Text(
                    fileName,
                    color = RichXColors.TextPrimary,
                    fontSize = 10.sp,
                    maxLines = 1
                )
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Trocar .lrc",
                        color = RichXColors.TextSecondary,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onPickLrc)
                            .padding(horizontal = 7.dp, vertical = 5.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Remover",
                        color = RichXColors.TextTertiary,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onChange(node.copy(lrcPath = "")) }
                            .padding(horizontal = 7.dp, vertical = 5.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonoLabel("ADIANTAR", color = RichXColors.TextTertiary, fontSize = 8)
                Spacer(Modifier.weight(1f))
                Text(
                    String.format(Locale.US, "%.1f s", node.lyricLeadMs / 1000f),
                    color = RichXColors.TextPrimary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            Slider(
                value = node.lyricLeadMs.toFloat(),
                onValueChange = { value ->
                    val rounded = (value / 250f).roundToInt() * 250
                    onChange(node.copy(lyricLeadMs = rounded.coerceIn(0, 8_000)))
                },
                valueRange = 0f..8_000f,
                steps = 31,
                colors = SliderDefaults.colors(
                    thumbColor = RichXColors.TextPrimary,
                    activeTrackColor = RichXColors.TextPrimary,
                    inactiveTrackColor = RichXColors.StrokeStrong
                ),
                modifier = Modifier.fillMaxWidth().height(28.dp)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Compensa o atraso do Discord",
                    color = RichXColors.TextTertiary,
                    fontSize = 9.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "PADRÃO",
                    color = RichXColors.TextSecondary,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .clickable { onChange(node.copy(lyricLeadMs = 2000)) }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            MonoLabel("CONECTE NA PONTINHA DO RPC", color = RichXColors.TextTertiary, fontSize = 8)
        }
        Box(
            Modifier
                .align(Alignment.TopStart)
                .offset(x = (-9).dp, y = LyricsAnchorY - 10.dp)
                .size(20.dp)
                .clip(CircleShape)
                .background(if (linking) RichXColors.TextPrimary else RichXColors.SurfaceSoft)
                .border(1.dp, RichXColors.StrokeStrong, CircleShape)
        )
    }
}
