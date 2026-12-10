package com.richx.app.data

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Account(
    val id: String = "",
    val username: String = "",
    val globalName: String? = null,
    val discriminator: String? = null,
    val avatarHash: String? = null,
    val bannerHash: String? = null,
    val token: String = "",
    val addedAt: Long = System.currentTimeMillis()
) {
    val displayName: String
        get() = globalName?.takeIf { it.isNotBlank() } ?: username

    val handle: String
        get() = if (discriminator.isNullOrBlank() || discriminator == "0") "@$username" else "@$username#$discriminator"

    val avatarUrl: String
        get() = if (avatarHash.isNullOrBlank()) {
            val index = runCatching { (id.toLong() shr 22) % 6 }.getOrDefault(0L)
            "https://cdn.discordapp.com/embed/avatars/${index}.png"
        } else {
            val ext = if (avatarHash.startsWith("a_")) "gif" else "png"
            "https://cdn.discordapp.com/avatars/$id/$avatarHash.$ext?size=256"
        }

    val bannerUrl: String?
        get() = bannerHash?.takeIf { it.isNotBlank() }?.let {
            val ext = if (it.startsWith("a_")) "gif" else "png"
            "https://cdn.discordapp.com/banners/$id/$it.$ext?size=640"
        }
}

@Serializable
data class Preset(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val activityName: String = "RichX",
    val activityType: Int = 0,
    val details: String = "",
    val state: String = "",
    val largeImage: String = "",
    val largeText: String = "",
    val smallImage: String = "",
    val smallText: String = "",
    val appId: String = "",
    val button1Label: String = "",
    val button1Url: String = "",
    val button2Label: String = "",
    val button2Url: String = "",
    val showElapsed: Boolean = true,
    val mediaDurationSeconds: Int = 0,
    val mediaStartSeconds: Int = 0,
    val holdMediaProgress: Boolean = false,
    val titleOutsideCard: Boolean = false,
    val customStatusEnabled: Boolean = false,
    val customStatusText: String = "",
    val customStatusEmoji: String = "",
    val cardImageUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val artwork: String
        get() = when {
            largeImage.startsWith("mp:") -> "https://media.discordapp.net/" + largeImage.removePrefix("mp:")
            largeImage.isNotBlank() -> largeImage
            else -> cardImageUrl
        }

    val subtitle: String
        get() = listOf(details, state).filter { it.isNotBlank() }.joinToString(" · ")

    val hasCustomStatus: Boolean
        get() = customStatusEnabled && customStatusText.isNotBlank()
}

@Serializable
data class AutomationCondition(
    val field: String = "title",
    val text: String = "",
    val exact: Boolean = false
)

@Serializable
data class AutomationNode(
    val id: String = UUID.randomUUID().toString(),
    val kind: String = "event",
    val x: Float = 0f,
    val y: Float = 0f,
    val activityType: Int = 2,
    val source: String = "Spotify",
    val matchAll: Boolean = true,
    val conditions: List<AutomationCondition> = listOf(AutomationCondition()),
    val presetId: String? = null,
    val lyricsEnabled: Boolean = false,
    val lrcPath: String = "",
    val lyricLeadMs: Int = 2000
) {
    val isEvent: Boolean
        get() = kind == "event"
    val isLyrics: Boolean
        get() = kind == "lyrics"
}

@Serializable
data class AutomationLink(
    val from: String,
    val to: String
)

@Serializable
data class AutomationGraph(
    val enabled: Boolean = true,
    val autoStart: Boolean = false,
    val nodes: List<AutomationNode> = emptyList(),
    val links: List<AutomationLink> = emptyList()
)

@Serializable
data class AppIntegration(
    val packageName: String = "",
    val label: String = "",
    val enabled: Boolean = true,
    val useCustomRpc: Boolean = false,
    val customPresetId: String = "",
    val useNativeRpc: Boolean = false
)

@Serializable
data class YouTubeIntegration(
    val connected: Boolean = false,
    val enabled: Boolean = false,
    val useChannelIcon: Boolean = false
)

@Serializable
data class AppData(
    val accounts: List<Account> = emptyList(),
    val activeAccountId: String? = null,
    val presets: List<Preset> = emptyList(),
    val activePresetId: String? = null,
    val enabled: Boolean = false,
    val presenceStartedAt: Long? = null,
    val tilt3d: Boolean = true,
    val showArtworkBackground: Boolean = true,
    val freezeGifs: Boolean = false,
    val freezeGifsEverywhere: Boolean = false,
    val profileBannerBackground: Boolean = false,
    val lightTheme: Boolean = false,
    val onboarded: Boolean = false,
    val automation: AutomationGraph = AutomationGraph(),
    val appIntegrations: List<AppIntegration> = emptyList(),
    val youtube: YouTubeIntegration = YouTubeIntegration()
) {
    val activeAccount: Account?
        get() = accounts.firstOrNull { it.id == activeAccountId } ?: accounts.firstOrNull()

    val activePreset: Preset?
        get() = presets.firstOrNull { it.id == activePresetId }
}
