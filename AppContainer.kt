package com.example

import android.content.Context
import com.example.data.local.AppEventRepository
import com.example.data.local.DomainRuleRepository
import com.example.data.local.FocusSessionRepository
import com.example.data.local.MotivaRepository
import com.example.data.local.SaveYourselfDatabase
import com.example.data.local.StreakRepository
import com.example.data.local.VerificationLogRepository
import com.example.data.preferences.SettingsRepository
import com.example.dns.DnsProtectionManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: SaveYourselfDatabase = SaveYourselfDatabase.getInstance(appContext)
    val settingsRepository: SettingsRepository = SettingsRepository(appContext)
    val domainRuleRepository: DomainRuleRepository = DomainRuleRepository(database.domainRuleDao())
    val verificationLogRepository: VerificationLogRepository =
        VerificationLogRepository(database.verificationLogDao())
    val focusSessionRepository: FocusSessionRepository =
        FocusSessionRepository(database.focusSessionDao())
    val appEventRepository: AppEventRepository = AppEventRepository(database.appEventDao())
    val streakRepository: StreakRepository = StreakRepository(database.streakDao())
    val motivaRepository: MotivaRepository = MotivaRepository(database.motivaDao())
    val dnsProtectionManager: DnsProtectionManager = DnsProtectionManager(appContext)
}
