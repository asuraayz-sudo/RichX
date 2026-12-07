package com.richx.app.util

import android.content.Context

object Appearance {
    private const val PREFS = "richx_ui"
    private const val KEY_LIGHT = "light_theme"

    fun isLight(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_LIGHT, false)

    fun setLight(context: Context, light: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_LIGHT, light)
            .apply()
    }
}
