package com.richx.app.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.richx.app.data.Account
import com.richx.app.data.Preset
import com.richx.app.ui.theme.RichXColors
import com.richx.app.util.formatDate
import com.richx.app.util.shortId
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

@Composable
fun RichXLogo(modifier: Modifier = Modifier, size: Dp = 40.dp, color: Color = Color.White) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.085f
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.34f, h * 0.82f)
            lineTo(w * 0.34f, h * 0.18f)
            lineTo(w * 0.53f, h * 0.18f)
            cubicTo(w * 0.70f, h * 0.18f, w * 0.73f, h * 0.54f, w * 0.53f, h * 0.55f)
            lineTo(w * 0.36f, h * 0.55f)
            moveTo(w * 0.53f, h * 0.55f)
            lineTo(w * 0.72f, h * 0.82f)
        }
        drawPath(path, color = color, style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

@Composable
fun MonoLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = RichXColors.TextSecondary,
    fontSize: Int = 11
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = fontSize.sp,
        letterSpacing = 1.4.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun DottedBackground(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(RichXColors.Black)) {
        Canvas(Modifier.fillMaxSize()) {
            val spacing = 30.dp.toPx()
            val radius = 1.1.dp.toPx()
            var y = 24.dp.toPx()
            while (y < size.height) {
                var x = 18.dp.toPx()
                while (x < size.width) {
                    drawCircle(Color.White.copy(alpha = 0.05f), radius, Offset(x, y))
                    x += spacing
                }
                y += spacing
            }
            val purpleCenter = Offset(size.width * 0.92f, size.height * 0.06f)
            drawCircle(
                Brush.radialGradient(
                    colors = listOf(RichXColors.Purple.copy(alpha = 0.20f), Color.Transparent),
                    center = purpleCenter,
                    radius = size.width * 0.85f
                ),
                radius = size.width * 0.85f,
                center = purpleCenter
            )
            val blueCenter = Offset(size.width * 0.02f, size.height * 0.52f)
            drawCircle(
                Brush.radialGradient(
                    colors = listOf(RichXColors.Blue.copy(alpha = 0.10f), Color.Transparent),
                    center = blueCenter,
                    radius = size.width * 0.75f
                ),
                radius = size.width * 0.75f,
                center = blueCenter
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    color: Color = RichXColors.Surface,
    padding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(color.copy(alpha = 0.98f), color.copy(alpha = 0.82f))
                )
            )
            .border(1.dp, RichXColors.Stroke, shape)
            .padding(padding),
        content = content
    )
}

fun presetBrush(seed: String): Brush {
    val palettes = listOf(
        listOf(Color(0xFF2B2350), Color(0xFF7D5CFF), Color(0xFF17171C)),
        listOf(Color(0xFF3B2A12), Color(0xFFE89A3C), Color(0xFF16130E)),
        listOf(Color(0xFF0C2C3A), Color(0xFF2FA7C9), Color(0xFF0D1418)),
        listOf(Color(0xFF35121F), Color(0xFFD8566F), Color(0xFF170D11)),
        listOf(Color(0xFF14301E), Color(0xFF54C37E), Color(0xFF0D1510)),
        listOf(Color(0xFF2A2A30), Color(0xFF9A9AA5), Color(0xFF121214))
    )
    val index = (seed.hashCode().absoluteValue) % palettes.size
    return Brush.linearGradient(palettes[index])
}

@Composable
fun ArtTile(
    url: String,
    size: Dp,
    seed: String,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape
) {
    Box(
        modifier.size(size).clip(shape).background(presetBrush(seed)),
        contentAlignment = Alignment.Center
    ) {
        if (url.isNotBlank()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        } else {
            Text(
                text = (seed.firstOrNull()?.uppercaseChar() ?: 'R').toString(),
                color = Color.White.copy(alpha = 0.85f),
                fontSize = (size.value / 2.7f).sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.SansSerif
            )
        }
        Box(
            Modifier.matchParentSize().border(1.dp, Color.White.copy(alpha = 0.12f), shape)
        )
    }
}

@Composable
fun Modifier.tilt3d(enabled: Boolean = true, maxDegrees: Float = 3.4f): Modifier {
    val context = LocalContext.current
    var rotationX by remember { mutableFloatStateOf(0f) }
    var rotationY by remember { mutableFloatStateOf(0f) }

    DisposableEffect(enabled, context) {
        if (!enabled) {
            rotationX = 0f
            rotationY = 0f
            return@DisposableEffect onDispose { }
        }
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: manager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (manager == null || sensor == null) {
            return@DisposableEffect onDispose { }
        }
        val listener = object : SensorEventListener {
            private var lastUpdate = 0L
            override fun onSensorChanged(event: SensorEvent) {
                val now = System.currentTimeMillis()
                if (now - lastUpdate < 45) return
                lastUpdate = now
                val matrix = FloatArray(9)
                SensorManager.getRotationMatrixFromVector(matrix, event.values)
                val orientation = FloatArray(3)
                SensorManager.getOrientation(matrix, orientation)
                val pitch = Math.toDegrees(orientation[1].toDouble()).toFloat()
                val roll = Math.toDegrees(orientation[2].toDouble()).toFloat()
                rotationX = (-pitch * 0.55f).coerceIn(-maxDegrees, maxDegrees)
                rotationY = (roll * 0.55f).coerceIn(-maxDegrees, maxDegrees)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { manager.unregisterListener(listener) }
    }

    val animatedX by animateFloatAsState(
        targetValue = if (enabled) rotationX else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "tiltX"
    )
    val animatedY by animateFloatAsState(
        targetValue = if (enabled) rotationY else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "tiltY"
    )

    return this.graphicsLayer {
        rotationX = animatedX
        rotationY = animatedY
        cameraDistance = 18f * density
    }
}

@Composable
fun CircleIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = Color.White,
    background: Color = Color(0xFF1E1E21)
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .border(1.dp, RichXColors.Stroke, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.46f))
    }
}

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                CircleIconButton(Icons.Filled.ArrowBack, onBack)
            } else {
                RichXLogo(size = 38.dp)
            }
            Spacer(Modifier.weight(1f))
            trailing?.invoke(this)
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.displayLarge,
            color = RichXColors.TextPrimary
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = RichXColors.TextSecondary
            )
        }
    }
}

@Composable
fun SectionHeader(title: String, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        MonoLabel(title.uppercase(), color = RichXColors.TextSecondary, modifier = Modifier.weight(1f))
        action?.invoke()
    }
}

@Composable
fun RichSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, enabled: Boolean = true) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = Color(0xFF8A8A90),
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = Color(0xFFE8E8EC),
            uncheckedTrackColor = Color(0xFF2B2B2F),
            uncheckedBorderColor = Color.Transparent
        )
    )
}

@Composable
fun RichTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        visualTransformation = visualTransformation,
        modifier = modifier.fillMaxWidth(),
        placeholder = {
            Text(placeholder, color = RichXColors.TextTertiary, fontSize = 15.sp)
        },
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = RichXColors.TextPrimary),
        shape = RoundedCornerShape(18.dp),
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color(0xFF131316),
            unfocusedContainerColor = Color(0xFF101012),
            focusedBorderColor = Color.White.copy(alpha = 0.26f),
            unfocusedBorderColor = RichXColors.Stroke,
            cursorColor = Color.White,
            focusedTextColor = RichXColors.TextPrimary,
            unfocusedTextColor = RichXColors.TextPrimary
        )
    )
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (enabled) Color.White else Color(0xFF232326))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = if (enabled) Color.Black else RichXColors.TextTertiary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text,
                color = if (enabled) Color.Black else RichXColors.TextTertiary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
fun StatusPill(text: String, color: Color) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        MonoLabel(text.uppercase(), color = color, fontSize = 10)
    }
}

@Composable
fun IdentityCard(
    account: Account?,
    tiltEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(238.dp)
            .tilt3d(tiltEnabled)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF202024), Color(0xFF121214), Color(0xFF0C0C0E))
                )
            )
            .border(1.dp, RichXColors.Stroke, shape)
            .clickable(onClick = onClick)
    ) {
        account?.bannerUrl?.let { banner ->
            AsyncImage(
                model = banner,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().alpha(0.30f)
            )
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    listOf(Color(0x22000000), Color(0xB3000000), Color(0xF0000000))
                )
            )
        )
        Column(Modifier.fillMaxSize().padding(22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonoLabel("PERFIL USR#${account?.let { shortId(it.id, 10) } ?: "0000000000"}")
                Spacer(Modifier.width(7.dp))
                Icon(
                    Icons.Filled.Edit,
                    contentDescription = null,
                    tint = RichXColors.TextSecondary,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.weight(1f))
                if (account != null) StatusPill("conectada", RichXColors.Green)
            }
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(112.dp)
                        .clip(CircleShape)
                        .border(2.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                ) {
                    if (account != null) {
                        AsyncImage(
                            model = account.avatarUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                    } else {
                        Box(Modifier.matchParentSize().background(presetBrush("guest")), contentAlignment = Alignment.Center) {
                            Text("?", color = Color.White.copy(alpha = 0.8f), fontSize = 40.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
                Spacer(Modifier.width(20.dp))
                Column(Modifier.weight(1f)) {
                    MonoLabel("IDENTIDADE DE")
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = account?.displayName ?: "Sem conta",
                            color = RichXColors.TextPrimary,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.8).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = null,
                            tint = RichXColors.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = account?.let { "entrou em ${formatDate(it.addedAt)}" }
                            ?: "toque para conectar uma conta",
                        color = RichXColors.TextSecondary,
                        fontSize = 13.sp,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
fun PresetCard(
    preset: Preset,
    isActive: Boolean,
    tiltEnabled: Boolean,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(242.dp)
            .tilt3d(tiltEnabled)
            .clip(shape)
            .background(presetBrush(preset.id))
            .border(1.dp, if (isActive) RichXColors.Green.copy(alpha = 0.35f) else RichXColors.Stroke, shape)
            .clickable(onClick = onOpen)
    ) {
        if (preset.cardImageUrl.isNotBlank()) {
            AsyncImage(
                model = preset.cardImageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().alpha(0.45f)
            )
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    listOf(Color(0x55000000), Color(0xCC0B0B0D), Color(0xF70B0B0D))
                )
            )
        )
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 40.dp)
                .width(230.dp)
                .height(22.dp)
                .rotate(90f)
                .alpha(0.30f),
            contentAlignment = Alignment.Center
        ) {
            MonoLabel("CARTÃO DE PRESENÇA • CARTÃO DE PRESENÇA")
        }
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonoLabel("PRESET ${shortId(preset.id, 6)}")
                Spacer(Modifier.width(7.dp))
                Icon(
                    Icons.Filled.Edit,
                    contentDescription = null,
                    tint = RichXColors.TextSecondary,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.weight(1f))
                if (isActive) StatusPill("ativo", RichXColors.Green)
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ArtTile(
                    url = preset.cardImageUrl,
                    size = 102.dp,
                    seed = preset.id,
                    modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                )
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    MonoLabel("PRESENÇA DE")
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = preset.name.ifBlank { "Sem nome" },
                        color = RichXColors.TextPrimary,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.7).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = preset.subtitle.ifBlank {
                            if (preset.hasCustomStatus) preset.customStatusText else "toque para editar"
                        },
                        color = RichXColors.TextSecondary,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (preset.hasCustomStatus) {
                    StatusPill("status", RichXColors.Blue)
                    Spacer(Modifier.width(8.dp))
                }
                MonoLabel(
                    text = if (isActive) "presença aplicada" else "pronto para aplicar",
                    color = if (isActive) RichXColors.Green else RichXColors.TextTertiary,
                    fontSize = 10
                )
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (isActive) Color.White.copy(alpha = 0.14f) else Color.White)
                        .clickable(onClick = onToggle),
                    contentAlignment = Alignment.Center
                ) {
                    if (isActive) {
                        Box(Modifier.size(13.dp).clip(RoundedCornerShape(3.dp)).background(Color.White))
                    } else {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = "Aplicar preset",
                            tint = Color.Black,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

data class NavItem(val route: String, val icon: ImageVector, val label: String)

@Composable
fun RichXBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        NavItem("home", Icons.Filled.Home, "Início"),
        NavItem("presets", Icons.Filled.Search, "Presets"),
        NavItem("accounts", Icons.Filled.Person, "Contas"),
        NavItem("settings", Icons.Filled.Settings, "Ajustes")
    )
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(RoundedCornerShape(34.dp))
                .background(Color(0xF20B0B0D))
                .border(1.dp, RichXColors.StrokeStrong, RoundedCornerShape(34.dp))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val active = currentRoute == item.route
                Box(
                    Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (active) Color(0xFF2A2A2E) else Color.Transparent)
                        .clickable { onNavigate(item.route) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        item.icon,
                        contentDescription = item.label,
                        tint = if (active) Color.White else RichXColors.TextTertiary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun InfoRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF202024)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = RichXColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = RichXColors.TextSecondary, fontSize = 13.sp, maxLines = 2)
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(RichXColors.Surface.copy(alpha = 0.6f))
            .border(1.dp, RichXColors.Stroke, RoundedCornerShape(28.dp)).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RichXLogo(size = 34.dp, color = RichXColors.TextTertiary)
        Spacer(Modifier.height(16.dp))
        Text(title, color = RichXColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = RichXColors.TextSecondary, fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(18.dp))
            action()
        }
    }
}

@Composable
fun BoxScope.GlowDot(color: Color) {
    Box(
        Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(color)
    )
}

fun dpFromPercent(value: Float): Dp = (value * 100f).roundToInt().dp
