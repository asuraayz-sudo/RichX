package com.richx.app.ui.components

import android.graphics.Shader
import android.os.Build
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

// Mirrors Mochy's render-effect cache: radii are snapped and cached so the
// title morph animation never allocates a native blur target every frame.
object BlurEffectCache {
    private val composeCache = ConcurrentHashMap<Int, RenderEffect>()

    fun get(
        radius: Float,
        tileMode: Shader.TileMode = Shader.TileMode.CLAMP,
        allowLargeRadius: Boolean = false
    ): RenderEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || radius <= 0.5f) return null
        val effectiveRadius = if (Build.VERSION.SDK_INT <= 34 && !allowLargeRadius) {
            radius.coerceAtMost(54f)
        } else {
            radius
        }
        val quant = when {
            effectiveRadius <= 16f -> 0.5f
            effectiveRadius <= 32f -> 1.0f
            effectiveRadius <= 64f -> 2.0f
            else -> 4.0f
        }
        val step = (effectiveRadius / quant).roundToInt().coerceAtLeast(1)
        val key = (step * 100) + (quant * 10).toInt() + tileMode.ordinal
        return composeCache.getOrPut(key) {
            val r = step * quant
            android.graphics.RenderEffect
                .createBlurEffect(r, r, tileMode)
                .asComposeRenderEffect()
        }
    }

    fun element(radius: Float, tileMode: Shader.TileMode = Shader.TileMode.CLAMP): RenderEffect? {
        if (radius <= 0.5f) return null
        val snapped = when {
            radius <= 16f -> (radius / 2f).roundToInt().coerceAtLeast(1) * 2f
            radius <= 32f -> (radius / 4f).roundToInt().coerceAtLeast(4) * 4f
            else -> (radius / 6f).roundToInt().coerceAtLeast(6) * 6f
        }
        return get(snapped, tileMode)
    }
}
