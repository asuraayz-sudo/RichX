package com.richx.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.richx.app.RichXApp
import com.richx.app.util.AppLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AutomationBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = appContext as? RichXApp ?: return@launch
                val data = app.repository.data.first()
                val wanted = (data.enabled && data.activeAccount != null && data.activePreset != null) ||
                    (data.automation.enabled && data.automation.autoStart &&
                        data.automation.links.isNotEmpty() && data.activeAccount != null)
                AppLog.d("SVC", "receiver ${intent.action} · automacao=$wanted")
                if (wanted) PresenceService.start(appContext)
            } finally {
                pending.finish()
            }
        }
    }
}
