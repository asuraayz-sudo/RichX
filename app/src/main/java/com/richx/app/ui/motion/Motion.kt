package com.richx.app.ui.motion

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.richx.app.ui.components.DottedBackground
import com.richx.app.ui.theme.RichXColors
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay

@Composable
fun Modifier.reveal(index: Int = 0, fromY: Dp = 26.dp): Modifier {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(index.coerceAtLeast(0) * 55L)
        visible = true
    }
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing),
        label = "reveal"
    )
    return this
        .graphicsLayer {
            alpha = progress
            translationY = (1f - progress) * fromY.toPx()
            scaleX = 0.965f + 0.035f * progress
            scaleY = 0.965f + 0.035f * progress
        }
}

@Composable
fun Modifier.pressable(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.972f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "press"
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interaction,
            indication = LocalIndication.current,
            enabled = enabled,
            onClick = onClick
        )
}



@Composable
fun rememberFrostedState(): HazeState = remember { HazeState() }

@Composable
fun statusBarInset(): Dp =
    WindowInsets.statusBars.asPaddingValues().calculateTopPadding()


@Composable
fun Modifier.frostSource(state: HazeState): Modifier = hazeSource(state)

@OptIn(ExperimentalHazeApi::class)
@Composable
fun FrostedHeader(
    state: HazeState,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier.zIndex(1f)) {
        Box(
            Modifier
                .matchParentSize()
                .hazeEffect(
                    state = state,
                    style = HazeStyle(
                        backgroundColor = Color.Transparent,
                        tints = emptyList(),
                        blurRadius = 34.dp,
                        noiseFactor = 0f
                    )
                ) {
                    blurEnabled = true
                    tints = listOf(HazeTint(RichXColors.Bg.copy(alpha = 0.14f)))
                    inputScale = HazeInputScale.Fixed(0.6f)
                    progressive = HazeProgressive.verticalGradient(
                        startIntensity = 1f,
                        endIntensity = 0f
                    )
                }
        )
        Column(Modifier.fillMaxWidth().statusBarsPadding(), content = content)
    }
}

private val HeaderCollapseEasing = CubicBezierEasing(0.57f, 0.53f, 0f, 1f)
private const val HeaderCollapseDurationMs = 700

@Composable
fun rememberHeaderCollapse(state: LazyListState): Float {
    val enterPx = with(LocalDensity.current) { 24.dp.toPx() }
    val exitPx = with(LocalDensity.current) { 6.dp.toPx() }
    val latch = remember(state) { booleanArrayOf(false) }
    val collapsed by remember(state, enterPx, exitPx) {
        derivedStateOf {
            val offset = state.firstVisibleItemScrollOffset.toFloat()
            val next = when {
                state.firstVisibleItemIndex > 0 -> true
                offset > enterPx -> true
                offset < exitPx -> false
                else -> latch[0]
            }
            latch[0] = next
            next
        }
    }
    val collapse by animateFloatAsState(
        targetValue = if (collapsed) 1f else 0f,
        animationSpec = tween(durationMillis = HeaderCollapseDurationMs, easing = HeaderCollapseEasing),
        label = "headerCollapse"
    )
    return collapse
}

@Composable
fun rememberHeaderCollapse(state: ScrollState): Float {
    val enterPx = with(LocalDensity.current) { 24.dp.toPx() }
    val exitPx = with(LocalDensity.current) { 6.dp.toPx() }
    val latch = remember(state) { booleanArrayOf(false) }
    val collapsed by remember(state, enterPx, exitPx) {
        derivedStateOf {
            val offset = state.value.toFloat()
            val next = when {
                offset > enterPx -> true
                offset < exitPx -> false
                else -> latch[0]
            }
            latch[0] = next
            next
        }
    }
    val collapse by animateFloatAsState(
        targetValue = if (collapsed) 1f else 0f,
        animationSpec = tween(durationMillis = HeaderCollapseDurationMs, easing = HeaderCollapseEasing),
        label = "headerCollapse"
    )
    return collapse
}

@Composable
fun ArtworkBackdrop(
    artwork: String,
    scroll: Int,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "backdrop")
    val zoom by transition.animateFloat(
        initialValue = 1.06f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "zoom"
    )

    Box(modifier.fillMaxSize().clipToBounds()) {
        if (artwork.isBlank()) {
            DottedBackground()
        } else {
            AnimatedContent(
                targetState = artwork,
                transitionSpec = { fadeIn(tween(700)) togetherWith fadeOut(tween(700)) },
                label = "artwork"
            ) { art ->
                val context = LocalContext.current
                val request = remember(art) {
                    ImageRequest.Builder(context)
                        .data(art)
                        .size(360, 640)
                        .allowRgb565(true)
                        .build()
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationY = -scroll * 0.35f
                        }
                ) {
                    AsyncImage(
                        model = request,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxSize(0.34f)
                            .then(
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    Modifier.blur(11.dp)
                                } else {
                                    Modifier
                                }
                            )
                            .graphicsLayer {
                                scaleX = 3f
                                scaleY = 3f
                            }
                    )
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to RichXColors.Bg.copy(alpha = 0.42f),
                            0.45f to RichXColors.Bg.copy(alpha = 0.55f),
                            1f to RichXColors.Bg
                        )
                    )
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            val step = 34.dp.toPx()
            val color = RichXColors.TextPrimary.copy(alpha = 0.035f)
            var x = -size.height
            while (x < size.width + size.height) {
                drawLine(color, Offset(x, 0f), Offset(x + size.height, size.height), 1f)
                x += step
            }
        }
    }
}
