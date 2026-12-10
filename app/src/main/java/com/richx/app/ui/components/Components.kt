package com.richx.app.ui.components

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.richx.app.R
import com.richx.app.data.Account
import com.richx.app.data.Preset
import com.richx.app.ui.motion.pressable
import com.richx.app.ui.motion.rememberDeviceTilt
import com.richx.app.ui.motion.reveal
import com.richx.app.ui.theme.RichXColors
import com.richx.app.util.formatDate
import com.richx.app.ui.tr
import com.richx.app.util.shortId
import kotlin.math.PI
import kotlin.math.sin

private const val HeaderTitleCollapsedScale = 0.62f
private const val HeaderTitleMorphMaxBlurPx = 26f
private val HeaderRowHeight = 42.dp
private val HeaderExpandedTitleTop = 26.dp
private val HeaderCollapsedTitleX = 54.dp

@Composable
fun RichXLogo(modifier: Modifier = Modifier, size: Dp = 40.dp, color: Color = RichXColors.TextPrimary) {
    Canvas(modifier.size(size)) {
        val s = this.size.width / 24f
        val path = androidx.compose.ui.graphics.Path().apply {
            fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
            moveTo(10 * s, 6 * s); lineTo(14 * s, 6 * s); lineTo(14 * s, 7 * s); lineTo(16 * s, 7 * s)
            lineTo(16 * s, 9 * s); lineTo(17 * s, 9 * s); lineTo(17 * s, 12 * s); lineTo(18 * s, 12 * s)
            lineTo(18 * s, 16 * s); lineTo(18 * s, 17 * s); lineTo(16 * s, 17 * s); lineTo(16 * s, 18 * s)
            lineTo(8 * s, 18 * s); lineTo(8 * s, 17 * s); lineTo(6 * s, 17 * s); lineTo(6 * s, 16 * s)
            lineTo(5 * s, 16 * s); lineTo(5 * s, 14 * s); lineTo(4 * s, 14 * s); lineTo(4 * s, 11 * s)
            lineTo(5 * s, 11 * s); lineTo(5 * s, 9 * s); lineTo(6 * s, 9 * s); lineTo(6 * s, 7 * s)
            lineTo(7 * s, 7 * s); lineTo(7 * s, 6 * s); close()
            moveTo(9 * s, 10 * s); lineTo(11 * s, 10 * s); lineTo(11 * s, 15 * s); lineTo(9 * s, 15 * s); close()
            moveTo(14 * s, 10 * s); lineTo(16 * s, 10 * s); lineTo(16 * s, 15 * s); lineTo(14 * s, 15 * s); close()
        }
        drawPath(path, color = color)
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
        fontWeight = FontWeight.Normal,
        fontSize = fontSize.sp,
        letterSpacing = 1.2.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun DottedBackground(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(RichXColors.Bg)) {
        Canvas(Modifier.fillMaxSize()) {
            val spacing = 27.dp.toPx()
            val radius = 0.9.dp.toPx()
            var y = 18.dp.toPx()
            while (y < size.height) {
                var x = 16.dp.toPx()
                while (x < size.width) {
                    drawCircle(RichXColors.TextPrimary.copy(alpha = 0.05f), radius, Offset(x, y))
                    x += spacing
                }
                y += spacing
            }

            val big = size.width * 0.9f
            drawRoundRect(
                color = RichXColors.SurfaceSoft,
                topLeft = Offset(size.width * 0.62f, size.height * 0.06f),
                size = Size(big, big),
                cornerRadius = CornerRadius(size.width * 0.26f)
            )
            drawRoundRect(
                color = RichXColors.TextPrimary.copy(alpha = 0.022f),
                topLeft = Offset(size.width * 0.62f, size.height * 0.06f),
                size = Size(big, big),
                cornerRadius = CornerRadius(size.width * 0.26f),
                style = Stroke(width = 1.2.dp.toPx())
            )
            drawCircle(
                color = RichXColors.SurfaceSoft,
                radius = size.width * 0.55f,
                center = Offset(-size.width * 0.10f, size.height * 0.82f)
            )
            drawCircle(
                color = RichXColors.TextPrimary.copy(alpha = 0.02f),
                radius = size.width * 0.55f,
                center = Offset(-size.width * 0.10f, size.height * 0.82f),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    color: Color = RichXColors.Surface,
    padding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .clip(shape)
            .background(color)
            .border(1.dp, RichXColors.Stroke, shape)
            .padding(padding),
        content = content
    )
}

fun presetBrush(seed: String): Brush {
    val tones = listOf(
        RichXColors.SurfaceElevated,
        RichXColors.SurfaceSoft,
        RichXColors.SurfaceSoft,
        RichXColors.Card
    )
    val index = (seed.hashCode().let { if (it == Int.MIN_VALUE) 0 else kotlin.math.abs(it) }) % tones.size
    return SolidColor(tones[index])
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
                color = RichXColors.TextPrimary.copy(alpha = 0.55f),
                fontSize = (size.value / 3.1f).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.SansSerif
            )
        }
        Box(
            Modifier.matchParentSize().border(1.dp, RichXColors.TextPrimary.copy(alpha = 0.08f), shape)
        )
    }
}

@Composable
fun Modifier.tilt3d(enabled: Boolean = true, maxDegrees: Float = 12f): Modifier {
    val tilt = rememberDeviceTilt(enabled = enabled, maxDegrees = maxDegrees)
    return this.graphicsLayer {
        rotationX = tilt.rotationX
        rotationY = tilt.rotationY
        cameraDistance = 14f * density
    }
}

@Composable
fun CircleIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    tint: Color = RichXColors.TextPrimary,
    background: Color = RichXColors.SurfaceSoft
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.44f))
    }
}

@Composable
fun DiscordBadge(size: Dp = 44.dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(RichXColors.SurfaceSoft),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.ic_discord),
            contentDescription = "Discord",
            modifier = Modifier.size(size * 0.62f)
        )
    }
}

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    modifier: Modifier = Modifier,
    collapse: Float = 0f
) {
    val c = collapse.coerceIn(0f, 1f)
    val density = LocalDensity.current
    var titleHeightPx by remember { mutableIntStateOf(0) }
    val blockHeight = (if (subtitle.isNullOrBlank()) 72.dp else 108.dp) * (1f - c)
    val scale = 1f + (HeaderTitleCollapsedScale - 1f) * c
    val titleHeight = with(density) { titleHeightPx.toDp() }
    val collapsedTop = (HeaderRowHeight - titleHeight * HeaderTitleCollapsedScale) / 2f
    val targetY = collapsedTop - (HeaderRowHeight + HeaderExpandedTitleTop)
    val blurPx = sin(c * PI.toFloat()) * HeaderTitleMorphMaxBlurPx

    Box(modifier.fillMaxWidth().height(HeaderRowHeight + blockHeight)) {
        Row(
            Modifier.fillMaxWidth().height(HeaderRowHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                CircleIconButton(Icons.Filled.ArrowBack, onBack)
            } else {
                RichXLogo(size = HeaderRowHeight)
            }
            Spacer(Modifier.weight(1f))
            trailing?.invoke(this)
        }
        Text(
            text = title,
            modifier = Modifier
                .offset(y = HeaderRowHeight + HeaderExpandedTitleTop)
                .wrapContentHeight(unbounded = true)
                .fillMaxWidth()
                .padding(end = 64.dp)
                .onSizeChanged { titleHeightPx = it.height }
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = scale
                    scaleY = scale
                    translationX = HeaderCollapsedTitleX.toPx() * c
                    translationY = targetY.toPx() * c
                    renderEffect = BlurEffectCache.element(
                        blurPx,
                        android.graphics.Shader.TileMode.DECAL
                    )
                },
            style = MaterialTheme.typography.displayLarge,
            color = RichXColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                modifier = Modifier
                    .offset(y = HeaderRowHeight + HeaderExpandedTitleTop + titleHeight + 8.dp)
                    .wrapContentHeight(unbounded = true)
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = (1f - c * 2.6f).coerceIn(0f, 1f)
                        renderEffect = BlurEffectCache.element(
                            (c * 3f).coerceIn(0f, 1f) * 18f,
                            android.graphics.Shader.TileMode.DECAL
                        )
                    },
                style = MaterialTheme.typography.bodyLarge,
                color = RichXColors.TextSecondary
            )
        }
    }
}

@Composable
fun SectionHeader(title: String, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        MonoLabel(title.uppercase(), color = RichXColors.TextTertiary, modifier = Modifier.weight(1f))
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
            checkedThumbColor = RichXColors.TextPrimary,
            checkedTrackColor = RichXColors.TextTertiary,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = RichXColors.TextPrimary,
            uncheckedTrackColor = RichXColors.SurfaceSoft,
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
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onFocus: ((Boolean) -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        visualTransformation = visualTransformation,
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { onFocus?.invoke(it.isFocused) },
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
            focusedContainerColor = RichXColors.SurfaceSoft,
            unfocusedContainerColor = RichXColors.SurfaceSoft,
            focusedBorderColor = RichXColors.TextPrimary.copy(alpha = 0.22f),
            unfocusedBorderColor = RichXColors.Stroke,
            cursorColor = RichXColors.TextPrimary,
            focusedTextColor = RichXColors.TextPrimary,
            unfocusedTextColor = RichXColors.TextPrimary
        )
    )
}

@Composable
fun RichSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = RichXColors.TextPrimary),
        cursorBrush = SolidColor(RichXColors.TextPrimary),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(placeholder, color = RichXColors.TextTertiary, fontSize = 15.sp)
                }
                inner()
            }
        }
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
            .background(if (enabled) RichXColors.TextPrimary else RichXColors.SurfaceElevated)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = if (enabled) RichXColors.Bg else RichXColors.TextTertiary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text,
                color = if (enabled) RichXColors.Bg else RichXColors.TextTertiary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
fun StatusPill(text: String, color: Color = RichXColors.TextSecondary) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.22f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        MonoLabel(text.uppercase(), color = color, fontSize = 9)
    }
}

@Composable
fun IdentityCard(
    account: Account?,
    tiltEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showBanner: Boolean = false
) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(228.dp)
            .tilt3d(tiltEnabled)
            .pressable(onClick = onClick)
            .clip(shape)
            .background(RichXColors.SurfaceSoft)

    ) {
        if (showBanner) {
            val banner = account?.bannerUrl
            if (banner != null) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.58f)
                        .align(Alignment.TopCenter)
                ) {
                    AsyncImage(
                        model = banner,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(Color.Black.copy(alpha = 0.16f))
                    )
                }
            }
        }
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonoLabel(
                    "PERFIL USR#${account?.let { shortId(it.id, 10) } ?: "0000000000"}",
                    color = RichXColors.TextSecondary,
                    fontSize = 11
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.Filled.Edit,
                    contentDescription = null,
                    tint = RichXColors.TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .background(RichXColors.Surface)
                ) {
                    if (account != null) {
                        AsyncImage(
                            model = account.avatarUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                    } else {
                        Box(
                            Modifier.matchParentSize().background(RichXColors.SurfaceSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("?", color = RichXColors.TextPrimary.copy(alpha = 0.4f), fontSize = 42.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    MonoLabel("IDENTIDADE DE", color = RichXColors.TextSecondary, fontSize = 11)
                    Spacer(Modifier.height(7.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = account?.displayName ?: "Sem conta",
                            color = RichXColors.TextPrimary,
                            fontSize = 31.sp,
                            lineHeight = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-1.1).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = null,
                            tint = RichXColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(
                        text = account?.let { "entrou em ${formatDate(it.addedAt)}" }
                            ?: "toque para conectar uma conta",
                        color = RichXColors.TextSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
            .height(268.dp)
            .tilt3d(tiltEnabled)
            .pressable(onClick = onOpen)
            .clip(shape)
            .background(RichXColors.Card)
            .border(
                1.dp,
                if (isActive) RichXColors.TextPrimary.copy(alpha = 0.22f) else RichXColors.Stroke,
                shape
            )

    ) {
        Column(Modifier.fillMaxSize().padding(26.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonoLabel(
                    "PRESET ${shortId(preset.id, 6)}",
                    color = RichXColors.TextSecondary,
                    fontSize = 12
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.Filled.Edit,
                    contentDescription = null,
                    tint = RichXColors.TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.weight(1f))
                if (isActive) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(RichXColors.TextPrimary))
                        Spacer(Modifier.width(7.dp))
                        MonoLabel("ATIVO", color = RichXColors.TextPrimary, fontSize = 10)
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ArtTile(
                    url = preset.artwork,
                    size = 138.dp,
                    seed = preset.id
                )
                Spacer(Modifier.width(24.dp))
                Column(Modifier.weight(1f)) {
                    MonoLabel("PRESENÇA DE", color = RichXColors.TextSecondary, fontSize = 12)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = preset.name.ifBlank { "Sem nome" },
                        color = RichXColors.TextPrimary,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1.1).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = preset.subtitle.ifBlank {
                            if (preset.hasCustomStatus) preset.customStatusText else "toque para editar"
                        },
                        color = RichXColors.TextSecondary,
                        fontSize = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 22.dp, bottom = 22.dp)
                .size(50.dp)
                .clip(CircleShape)
                .background(if (isActive) RichXColors.TextPrimary.copy(alpha = 0.10f) else RichXColors.TextPrimary)
                .pressable(onClick = onToggle),
            contentAlignment = Alignment.Center
        ) {
            if (isActive) {
                Box(Modifier.size(14.dp).clip(RoundedCornerShape(3.dp)).background(RichXColors.TextPrimary))
            } else {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = "Aplicar preset",
                    tint = RichXColors.Bg,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

data class NavItem(val route: String, val icon: ImageVector?, val label: String)

@Composable
fun RichXBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        NavItem("home", Icons.Filled.Home, tr("Início", "Home")),
        NavItem("presets", null, "Presets"),
        NavItem("accounts", Icons.Filled.Person, tr("Contas", "Accounts")),
        NavItem("settings", Icons.Filled.Settings, tr("Ajustes", "Settings"))
    )
    Row(
        modifier
            .fillMaxWidth()
            .height(66.dp)
            .clip(RoundedCornerShape(33.dp))
            .background(RichXColors.Surface.copy(alpha = 0.88f))
            .border(1.dp, RichXColors.StrokeStrong, RoundedCornerShape(33.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 9.dp)) {
            val activeIndex = items.indexOfFirst { it.route == currentRoute }
            val itemWidth = maxWidth / items.size.toFloat()
            val indicatorOffset by animateDpAsState(
                targetValue = itemWidth * activeIndex.coerceAtLeast(0).toFloat(),
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = 380f
                ),
                label = "navIndicator"
            )
            val indicatorAlpha by animateFloatAsState(
                targetValue = if (activeIndex >= 0) 1f else 0f,
                animationSpec = tween(220),
                label = "navIndicatorAlpha"
            )
            val squish = remember { Animatable(0f) }
            LaunchedEffect(activeIndex) {
                if (activeIndex >= 0) {
                    squish.snapTo(1f)
                    squish.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f)
                    )
                }
            }
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = indicatorOffset)
                    .width(itemWidth)
                    .height(48.dp)
                    .graphicsLayer {
                        alpha = indicatorAlpha
                        transformOrigin = TransformOrigin.Center
                        scaleX = 1f + 0.09f * squish.value
                        scaleY = 1f - 0.07f * squish.value
                    }
                    .clip(RoundedCornerShape(20.dp))
                    .background(RichXColors.SurfaceSoft)
            )
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                items.forEach { item ->
                    val active = currentRoute == item.route
                    val interaction = remember(item.route) { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (pressed) 0.84f else 1f,
                        animationSpec = spring(
                            dampingRatio = 0.42f,
                            stiffness = 720f
                        ),
                        label = "navPress"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (active) RichXColors.TextPrimary else RichXColors.TextTertiary,
                        animationSpec = tween(260),
                        label = "navTint"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (active) 1.12f else 1f,
                        animationSpec = spring(
                            dampingRatio = 0.45f,
                            stiffness = 420f
                        ),
                        label = "navScale"
                    )
                    val iconLift by animateDpAsState(
                        targetValue = if (active) (-2).dp else 0.dp,
                        animationSpec = spring(
                            dampingRatio = 0.5f,
                            stiffness = 420f
                        ),
                        label = "navLift"
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .height(52.dp)
                            .graphicsLayer {
                                transformOrigin = TransformOrigin.Center
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .clickable(
                                interactionSource = interaction,
                                indication = null
                            ) { onNavigate(item.route) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (item.icon != null) {
                            Icon(
                                item.icon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier
                                    .offset(y = iconLift)
                                    .size(24.dp)
                                    .graphicsLayer {
                                        transformOrigin = TransformOrigin.Center
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                        } else {
                            ArtIllustration(
                                size = 32.dp,
                                color = tint,
                                eyeColor = RichXColors.SurfaceSoft,
                                modifier = Modifier
                                    .offset(y = iconLift)
                                    .graphicsLayer {
                                        transformOrigin = TransformOrigin.Center
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NowPlayingPill(
    preset: Preset,
    active: Boolean,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(RichXColors.Surface.copy(alpha = 0.88f))
            .border(1.dp, RichXColors.StrokeStrong, RoundedCornerShape(24.dp))
            .pressable(onClick = onClick)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtTile(
            url = preset.artwork,
            size = 50.dp,
            seed = preset.id,
            shape = RoundedCornerShape(16.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = preset.name.ifBlank { preset.activityName },
                color = RichXColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = preset.subtitle.ifBlank {
                    if (active) "presença ativa agora" else "pronto para aplicar"
                },
                color = RichXColors.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (active) RichXColors.TextPrimary.copy(alpha = 0.10f) else RichXColors.TextPrimary)
                .pressable(onClick = onToggle),
            contentAlignment = Alignment.Center
        ) {
            if (active) {
                Box(Modifier.size(13.dp).clip(RoundedCornerShape(3.dp)).background(RichXColors.TextPrimary))
            } else {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Aplicar", tint = RichXColors.Bg, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun InfoRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val clickModifier = when {
        onClick != null && onLongClick != null ->
            Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
        onClick != null -> Modifier.clickable(onClick = onClick)
        else -> Modifier
    }
    Row(
        Modifier
            .fillMaxWidth()
            .then(clickModifier)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(46.dp).clip(CircleShape).background(RichXColors.SurfaceSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = RichXColors.TextPrimary, modifier = Modifier.size(21.dp))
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
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(RichXColors.Surface)
            .border(1.dp, RichXColors.Stroke, RoundedCornerShape(28.dp))
            .padding(26.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RichXLogo(size = 34.dp, color = RichXColors.TextTertiary)
        Spacer(Modifier.height(16.dp))
        Text(title, color = RichXColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(
            subtitle,
            color = RichXColors.TextSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp
        )
        if (action != null) {
            Spacer(Modifier.height(18.dp))
            action()
        }
    }
}

@Composable
fun ChevronDown(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Filled.KeyboardArrowDown,
            contentDescription = "Expandir",
            tint = RichXColors.TextTertiary,
            modifier = Modifier.size(30.dp)
        )
    }
}

@Composable
fun ArtIllustration(
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    color: Color = RichXColors.TextPrimary.copy(alpha = 0.92f),
    eyeColor: Color = RichXColors.Surface
) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val white = color
        drawCircle(white, radius = w * 0.20f, center = Offset(w * 0.34f, h * 0.52f))
        drawCircle(white, radius = w * 0.26f, center = Offset(w * 0.54f, h * 0.46f))
        drawCircle(white, radius = w * 0.18f, center = Offset(w * 0.72f, h * 0.56f))
        drawRoundRect(
            color = white,
            topLeft = Offset(w * 0.28f, h * 0.53f),
            size = Size(w * 0.50f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
        )
        val eye = eyeColor
        drawRoundRect(
            color = eye,
            topLeft = Offset(w * 0.44f, h * 0.40f),
            size = Size(w * 0.035f, h * 0.13f),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
        )
        drawRoundRect(
            color = eye,
            topLeft = Offset(w * 0.56f, h * 0.38f),
            size = Size(w * 0.035f, h * 0.14f),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
        )
    }
}
