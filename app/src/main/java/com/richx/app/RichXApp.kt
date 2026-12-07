package com.richx.app

import android.app.Application
import com.richx.app.data.AppRepository
import com.richx.app.discord.DiscordManager

class RichXApp : Application() {
    lateinit var repository: AppRepository
        private set
    lateinit var discord: DiscordManager
        private set

    override fun onCreate() {
        super.onCreate()
        repository = AppRepository(this)
        discord = DiscordManager()
    }
}
