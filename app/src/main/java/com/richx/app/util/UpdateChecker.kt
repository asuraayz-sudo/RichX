package com.richx.app.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

object UpdateChecker {

    data class Update(val version: String, val url: String)

    private const val API = "https://api.github.com/repos/asuraayz-sudo/RichX/releases/latest"
    private val client = OkHttpClient()

    suspend fun check(context: Context): Update? = withContext(Dispatchers.IO) {
        runCatching {
            val current = context.packageManager
                .getPackageInfo(context.packageName, 0)
                .versionName
                .orEmpty()
            val request = Request.Builder()
                .url(API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "RichX-Android")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@withContext null
                val json = JSONObject(body)
                val tag = json.optString("tag_name").removePrefix("v").removePrefix("V")
                if (tag.isBlank() || !isNewer(tag, current)) return@withContext null
                val assets = json.optJSONArray("assets")
                var url = json.optString("html_url")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        if (asset.optString("name").equals("RichX.apk", ignoreCase = true)) {
                            url = asset.optString("browser_download_url", url)
                            break
                        }
                    }
                }
                if (url.isBlank()) null else Update(tag, url)
            }
        }.getOrNull()
    }

    private fun isNewer(remote: String, current: String): Boolean {
        val a = parts(remote)
        val b = parts(current)
        if (a.isEmpty() || b.isEmpty()) return false
        val size = maxOf(a.size, b.size)
        for (i in 0 until size) {
            val left = a.getOrElse(i) { 0 }
            val right = b.getOrElse(i) { 0 }
            if (left != right) return left > right
        }
        return false
    }

    private fun parts(version: String): List<Int> =
        version.split(".", "-", "+").mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
}
