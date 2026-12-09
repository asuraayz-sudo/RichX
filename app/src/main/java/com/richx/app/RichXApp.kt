package com.richx.app

import android.app.Application
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.richx.app.data.AppRepository
import com.richx.app.discord.DiscordManager

class RichXApp : Application(), ImageLoaderFactory {
    lateinit var repository: AppRepository
        private set
    lateinit var discord: DiscordManager
        private set

    val staticImageLoader: ImageLoader by lazy {
        ImageLoader.Builder(this)
            .crossfade(true)
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        repository = AppRepository(this)
        discord = DiscordManager()
    }

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .components {
            add(GifDecoder.Factory())
            if (Build.VERSION.SDK_INT >= 28) add(ImageDecoderDecoder.Factory())
        }
        .crossfade(true)
        .build()
}
