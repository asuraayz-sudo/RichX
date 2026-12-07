package com.richx.app.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ptBr = Locale("pt", "BR")

fun formatDate(millis: Long): String =
    runCatching { SimpleDateFormat("d 'de' MMM 'de' yyyy", ptBr).format(Date(millis)) }
        .getOrDefault("--")

fun formatDateShort(millis: Long): String =
    runCatching { SimpleDateFormat("dd/MM/yyyy", ptBr).format(Date(millis)) }
        .getOrDefault("--")

fun shortId(value: String, size: Int = 8): String =
    if (value.length <= size) value.uppercase() else value.takeLast(size).uppercase()

fun initialsOf(name: String): String =
    name.trim().split(" ").filter { it.isNotBlank() }.take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifBlank { "R" }
