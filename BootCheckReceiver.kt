package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.EventCategory
import com.example.data.local.EventSeverity
import com.example.data.local.SaveYourselfDatabase
import com.example.data.local.AppEventRepository
import com.example.data.preferences.SettingsRepository
import com.example.dns.DnsProtectionManager
import com.example.dns.DnsProviders
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Transparent device restart receiver that verifies current Private DNS state
 * and notifies the user if protection appears inactive after reboot.
 */
class BootCheckReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = SettingsRepository(context).settings.first()
                if (!settings.protectionIntentEnabled || !settings.notifyTamper) return@launch
                val provider = DnsProviders.resolveProvider(
                    settings.selectedProviderId,
                    settings.customDnsHostname
                )
                val (_, active, hostAndTransport) = DnsProtectionManager(context).inspectSystemPrivateDns()
                val matches = active && hostAndTransport.first.equals(provider.hostname, ignoreCase = true)
                val db = SaveYourselfDatabase.getInstance(context)
                val eventsRepo = AppEventRepository(db.appEventDao())
                if (!matches) {
                    eventsRepo.logEvent(
                        category = EventCategory.TAMPER,
                        severity = EventSeverity.WARN,
                        title = "Protection check needed after restart",
                        message = "Private DNS does not currently match ${provider.hostname}. Open Save Yourself to verify."
                    )
                    NotificationHelper.postNotification(
                        context = context,
                        channelId = NotificationHelper.CHANNEL_PROTECTION,
                        notificationId = 4101,
                        title = "Check DNS protection after restart",
                        body = "Tap to verify Private DNS (${provider.hostname}) is active."
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
