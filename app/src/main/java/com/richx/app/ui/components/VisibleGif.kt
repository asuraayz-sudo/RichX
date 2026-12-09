package com.richx.app.ui.components

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage

@Composable
fun rememberOnScreen(): Pair<Boolean, Modifier> {
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var onScreen by remember { mutableStateOf(true) }
    var resumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> resumed = true
                Lifecycle.Event.ON_PAUSE -> resumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val modifier = Modifier.onGloballyPositioned { coordinates ->
        val bounds = coordinates.boundsInWindow()
        val visible = coordinates.isAttached &&
            bounds.bottom > 0f &&
            bounds.top < view.height &&
            bounds.right > 0f &&
            bounds.left < view.width
        if (onScreen != visible) onScreen = visible
    }
    return (onScreen && resumed) to modifier
}

@Composable
fun GifAsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    gateAlways: Boolean = false
) {
    val (visible, visibility) = rememberOnScreen()
    val animated = remember(model, gateAlways) {
        gateAlways || isAnimatedImage(model)
    }
    AsyncImage(
        model = if (animated && !visible) null else model,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier.then(visibility)
    )
}

private fun isAnimatedImage(model: Any?): Boolean {
    val text = when (model) {
        is String -> model
        is Uri -> model.toString()
        else -> return false
    }
    val path = text.substringBefore('?').lowercase()
    return path.endsWith(".gif") || path.endsWith(".webp")
}
