package com.richx.app.media

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NowPlaying(
    val packageName: String,
    val appLabel: String,
    val title: String,
    val artist: String,
    val album: String,
    val playing: Boolean
)

object MediaWatcher {
    private val state = MutableStateFlow<NowPlaying?>(null)
    val now = state.asStateFlow()

    fun update(value: NowPlaying) {
        state.value = value
    }

    fun clear() {
        state.value = null
    }
}
