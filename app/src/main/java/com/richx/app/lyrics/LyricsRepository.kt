package com.richx.app.lyrics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.text.Normalizer
import java.util.concurrent.TimeUnit

data class LyricLine(val timeMs: Long, val text: String)

data class Lyrics(val lines: List<LyricLine>, val source: String) {
    fun lineAt(progressMs: Long): LyricLine? =
        lines.lastOrNull { it.timeMs <= progressMs + 120 }
}

object LyricsRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .callTimeout(12, TimeUnit.SECONDS)
        .build()

    private const val USER_AGENT = "RichX/1.0 (https://github.com/asuraayz-sudo/RichX)"

    private val cache = object : LinkedHashMap<String, Lyrics>(24, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Lyrics>?): Boolean =
            size > 48
    }

    private val failed = object : LinkedHashMap<String, Long>(24, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?): Boolean =
            size > 48
    }

    fun local(path: String): Lyrics? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.isFile) return null
        val key = "file:" + file.absolutePath + ":" + file.length() + ":" + file.lastModified()
        synchronized(cache) { cache[key] }?.let { return it }
        val lyrics = runCatching {
            parseLrc(file.readText()).takeIf { it.lines.isNotEmpty() }
        }.getOrNull() ?: return null
        synchronized(cache) { cache[key] = lyrics }
        return lyrics
    }

    suspend fun fetch(title: String, artist: String, durationMs: Long): Lyrics? {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return null
        val cleanArtist = artist.trim()
        val key = (cleanTitle + "|" + cleanArtist).lowercase()
        synchronized(cache) { cache[key] }?.let { return it }
        val now = System.currentTimeMillis()
        val failedAt = synchronized(cache) { failed[key] }
        if (failedAt != null && now - failedAt < 60_000L) return null
        val result = withContext(Dispatchers.IO) {
            fetchLrclib(cleanTitle, cleanArtist) ?: fetchLyricsOvh(cleanTitle, cleanArtist, durationMs)
        }
        if (result == null) {
            synchronized(cache) { failed[key] = now }
            return null
        }
        synchronized(cache) { cache[key] = result }
        return result
    }

    private fun fetchLrclib(title: String, artist: String): Lyrics? {
        val getUrl = "https://lrclib.net/api/get?track_name=${enc(title)}&artist_name=${enc(artist)}"
        request(getUrl)?.let { body ->
            val obj = runCatching { JSONObject(body) }.getOrNull()
            val synced = obj?.optString("syncedLyrics").orEmpty()
            if (synced.isNotBlank()) {
                val lyrics = parseLrc(synced, "LRCLIB")
                if (lyrics.lines.isNotEmpty()) return lyrics
            }
        }
        val searchUrl = "https://lrclib.net/api/search?q=${enc("$title $artist")}"
        val body = request(searchUrl) ?: return null
        val array = runCatching { JSONArray(body) }.getOrNull() ?: return null
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val trackName = item.optString("trackName")
            val artistName = item.optString("artistName")
            if (!titleMatches(title, trackName)) continue
            if (artist.isNotBlank() && !artistMatches(artist, artistName)) continue
            val synced = item.optString("syncedLyrics").orEmpty()
            if (synced.isBlank()) continue
            val lyrics = parseLrc(synced, "LRCLIB")
            if (lyrics.lines.isNotEmpty()) return lyrics
        }
        return null
    }

    private fun normalize(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()

    private fun titleMatches(requested: String, candidate: String): Boolean {
        val a = normalize(requested)
        val b = normalize(candidate)
        if (a.isBlank() || b.isBlank()) return false
        return a == b || b.startsWith("$a ") || b.endsWith(" $a") ||
            a.startsWith("$b ") || a.endsWith(" $b")
    }

    private fun artistMatches(requested: String, candidate: String): Boolean {
        val a = normalize(requested)
        val b = normalize(candidate)
        if (a.isBlank() || b.isBlank()) return false
        return a == b || b.contains(a) || a.contains(b)
    }

    private fun fetchLyricsOvh(title: String, artist: String, durationMs: Long): Lyrics? {
        if (artist.isBlank()) return null
        val url = "https://api.lyrics.ovh/v1/${enc(artist)}/${enc(title)}"
        val body = request(url) ?: return null
        val plain = runCatching { JSONObject(body).optString("lyrics") }.getOrNull().orEmpty()
        if (plain.isBlank()) return null
        val lines = plain.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null
        val duration = durationMs.takeIf { it in 30_000..900_000 } ?: 180_000L
        val step = duration / (lines.size + 1)
        return Lyrics(
            lines.mapIndexed { index, text -> LyricLine(step * (index + 1), text) },
            "lyrics.ovh (aproximado)"
        )
    }

    private fun request(url: String): String? = runCatching {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use null
            response.body?.string()
        }
    }.getOrNull()

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    fun parseLrc(raw: String, source: String = "arquivo .lrc"): Lyrics {
        val timeTag = Regex("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?]")
        var offset = 0L
        val result = mutableListOf<LyricLine>()
        for (rawLine in raw.lines()) {
            val line = rawLine.trim()
            val offsetMatch = Regex("\\[offset:([+-]?\\d+)]", RegexOption.IGNORE_CASE).find(line)
            if (offsetMatch != null) {
                offset = offsetMatch.groupValues[1].toLongOrNull() ?: 0L
                continue
            }
            val tags = timeTag.findAll(line).toList()
            if (tags.isEmpty()) continue
            val text = timeTag.replace(line, "").trim()
            for (tag in tags) {
                val minutes = tag.groupValues[1].toLongOrNull() ?: continue
                val seconds = tag.groupValues[2].toLongOrNull() ?: continue
                val fractionRaw = tag.groupValues[3]
                val fraction = when (fractionRaw.length) {
                    0 -> 0L
                    1 -> fractionRaw.toLongOrNull()?.times(100) ?: 0L
                    2 -> fractionRaw.toLongOrNull()?.times(10) ?: 0L
                    else -> fractionRaw.take(3).toLongOrNull() ?: 0L
                }
                result += LyricLine(minutes * 60_000 + seconds * 1_000 + fraction + offset, text)
            }
        }
        result.sortBy { it.timeMs }
        return Lyrics(result, source)
    }
}
