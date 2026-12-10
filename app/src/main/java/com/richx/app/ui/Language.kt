package com.richx.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalAppLanguage = staticCompositionLocalOf { "pt" }

@Composable
fun tr(pt: String, en: String): String = if (LocalAppLanguage.current == "en") en else pt

fun languageLabel(code: String): String = if (code == "en") "English" else "Português"
