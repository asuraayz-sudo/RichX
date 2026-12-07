package com.richx.app.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppLog {
    private const val MAX_LINES = 800
    private val formatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private val _lines = MutableStateFlow<List<String>>(emptyList())
    val lines: StateFlow<List<String>> = _lines.asStateFlow()

    fun d(tag: String, message: String) {
        synchronized(this) {
            val line = "${formatter.format(Date())} $tag: $message"
            val current = _lines.value
            _lines.value = if (current.size >= MAX_LINES) {
                current.drop(current.size - MAX_LINES + 1) + line
            } else {
                current + line
            }
        }
    }

    fun clear() {
        _lines.value = emptyList()
    }
}
