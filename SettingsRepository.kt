package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "save_yourself_settings"
)

class SettingsRepository(private val dataStore: DataStore<Preferences>) {

    constructor(context: Context) : this(context.settingsDataStore)

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val PERMISSION_EXPLAINED = booleanPreferencesKey("permission_explained")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SELECTED_PROVIDER_ID = stringPreferencesKey("selected_provider_id")
        val CUSTOM_DNS_HOSTNAME = stringPreferencesKey("custom_dns_hostname")
        val PROTECTION_INTENT_ENABLED = booleanPreferencesKey("protection_intent_enabled")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val PIN_FAILED_ATTEMPTS = intPreferencesKey("pin_failed_attempts")
        val PIN_LOCKOUT_UNTIL_MS = longPreferencesKey("pin_lockout_until_ms")
        val GUARDIAN_ENABLED = booleanPreferencesKey("guardian_enabled")
        val GUARDIAN_NAME = stringPreferencesKey("guardian_name")
        val GUARDIAN_PIN_HASH = stringPreferencesKey("guardian_pin_hash")
        val GUARDIAN_PIN_SALT = stringPreferencesKey("guardian_pin_salt")
        val GUARDIAN_APPROVE_BLOCKLIST = booleanPreferencesKey("guardian_approve_blocklist")
        val GUARDIAN_APPROVE_SETTINGS = booleanPreferencesKey("guardian_approve_settings")
        val NOTIFY_TAMPER = booleanPreferencesKey("notify_tamper")
        val NOTIFY_WELLBEING = booleanPreferencesKey("notify_wellbeing")
        val DAILY_FOCUS_GOAL_MINUTES = intPreferencesKey("daily_focus_goal_minutes")
        val MOTIVATION_MESSAGE = stringPreferencesKey("motivation_message")
        val LAST_CHECK_TIMESTAMP = longPreferencesKey("last_check_timestamp")
        val LAST_CHECK_STATUS = stringPreferencesKey("last_check_status")
        val LAST_CHECK_SUMMARY = stringPreferencesKey("last_check_summary")
        val STREAK_CONFIGURED = booleanPreferencesKey("streak_configured")
        val STREAK_GOAL_DAYS = intPreferencesKey("streak_goal_days")
        val STREAK_GOAL_START_DAY = longPreferencesKey("streak_goal_start_day")
        val STREAK_LAST_RESET_DAY = longPreferencesKey("streak_last_reset_day")
        val STREAK_MOTIVATION_INDEX = intPreferencesKey("streak_motivation_index")
        val MOTIVA_LANGUAGE = stringPreferencesKey("motiva_language")
        val MOTIVA_COACHING_MODE = stringPreferencesKey("motiva_coaching_mode")
        val MOTIVA_RESPONSE_LENGTH = stringPreferencesKey("motiva_response_length")
        val MOTIVA_EMOJI_FREQUENCY = stringPreferencesKey("motiva_emoji_frequency")
        val MOTIVA_VOICE_SPEED = floatPreferencesKey("motiva_voice_speed")
        val MOTIVA_VOICE_NAME = stringPreferencesKey("motiva_voice_name")
        val MOTIVA_CONTEXTUAL_ENABLED = booleanPreferencesKey("motiva_contextual_enabled")
        val MOTIVA_OPTIONAL_GOAL = stringPreferencesKey("motiva_optional_goal")
        val MOTIVA_GOAL_CONSENT = booleanPreferencesKey("motiva_goal_consent")
        val VPN_DNS_ACTIVE_INTENT = booleanPreferencesKey("vpn_dns_active_intent")
        val VPN_BLOCKED_TODAY = intPreferencesKey("vpn_blocked_today")
        val VPN_QUERIES_TODAY = intPreferencesKey("vpn_queries_today")
        val VPN_COUNTER_EPOCH_DAY = longPreferencesKey("vpn_counter_epoch_day")
    }

    val settings: Flow<AppSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            AppSettings(
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                permissionExplained = prefs[Keys.PERMISSION_EXPLAINED] ?: false,
                themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                    ?: ThemeMode.DARK,
                selectedProviderId = prefs[Keys.SELECTED_PROVIDER_ID] ?: "cloudflare_family",
                customDnsHostname = prefs[Keys.CUSTOM_DNS_HOSTNAME] ?: "",
                protectionIntentEnabled = prefs[Keys.PROTECTION_INTENT_ENABLED] ?: false,
                pinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
                pinHash = prefs[Keys.PIN_HASH] ?: "",
                pinSalt = prefs[Keys.PIN_SALT] ?: "",
                pinFailedAttempts = prefs[Keys.PIN_FAILED_ATTEMPTS] ?: 0,
                pinLockoutUntilMs = prefs[Keys.PIN_LOCKOUT_UNTIL_MS] ?: 0L,
                guardianEnabled = prefs[Keys.GUARDIAN_ENABLED] ?: false,
                guardianName = prefs[Keys.GUARDIAN_NAME] ?: "",
                guardianPinHash = prefs[Keys.GUARDIAN_PIN_HASH] ?: "",
                guardianPinSalt = prefs[Keys.GUARDIAN_PIN_SALT] ?: "",
                guardianApproveBlocklist = prefs[Keys.GUARDIAN_APPROVE_BLOCKLIST] ?: true,
                guardianApproveSettings = prefs[Keys.GUARDIAN_APPROVE_SETTINGS] ?: true,
                notifyTamper = prefs[Keys.NOTIFY_TAMPER] ?: true,
                notifyWellbeing = prefs[Keys.NOTIFY_WELLBEING] ?: true,
                dailyFocusGoalMinutes = prefs[Keys.DAILY_FOCUS_GOAL_MINUTES] ?: 60,
                motivationMessage = prefs[Keys.MOTIVATION_MESSAGE]
                    ?: "Every calm choice strengthens your focus and peace of mind.",
                lastCheckTimestamp = prefs[Keys.LAST_CHECK_TIMESTAMP] ?: 0L,
                lastCheckStatus = prefs[Keys.LAST_CHECK_STATUS] ?: "UNVERIFIED",
                lastCheckSummary = prefs[Keys.LAST_CHECK_SUMMARY] ?: "No verification check run yet.",
                streakConfigured = prefs[Keys.STREAK_CONFIGURED] ?: false,
                streakGoalDays = (prefs[Keys.STREAK_GOAL_DAYS] ?: 30).coerceIn(1, 3650),
                streakGoalStartEpochDay = prefs[Keys.STREAK_GOAL_START_DAY] ?: -1L,
                streakLastResetEpochDay = prefs[Keys.STREAK_LAST_RESET_DAY] ?: -1L,
                streakMotivationIndex = prefs[Keys.STREAK_MOTIVATION_INDEX] ?: 0,
                motivaLanguage = prefs[Keys.MOTIVA_LANGUAGE] ?: "AUTO",
                motivaCoachingMode = prefs[Keys.MOTIVA_COACHING_MODE] ?: "DISCIPLINE",
                motivaResponseLength = prefs[Keys.MOTIVA_RESPONSE_LENGTH] ?: "BALANCED",
                motivaEmojiFrequency = prefs[Keys.MOTIVA_EMOJI_FREQUENCY] ?: "NATURAL",
                motivaVoiceSpeed = (prefs[Keys.MOTIVA_VOICE_SPEED] ?: 1.0f).coerceIn(0.6f, 1.8f),
                motivaVoiceName = prefs[Keys.MOTIVA_VOICE_NAME] ?: "",
                motivaContextualEnabled = prefs[Keys.MOTIVA_CONTEXTUAL_ENABLED] ?: true,
                motivaOptionalGoal = prefs[Keys.MOTIVA_OPTIONAL_GOAL] ?: "",
                motivaGoalConsent = prefs[Keys.MOTIVA_GOAL_CONSENT] ?: false,
                vpnDnsActiveIntent = prefs[Keys.VPN_DNS_ACTIVE_INTENT] ?: false,
                vpnBlockedToday = prefs[Keys.VPN_BLOCKED_TODAY] ?: 0,
                vpnQueriesToday = prefs[Keys.VPN_QUERIES_TODAY] ?: 0,
                vpnCounterEpochDay = prefs[Keys.VPN_COUNTER_EPOCH_DAY] ?: -1L
            )
        }

    suspend fun setOnboardingCompleted(done: Boolean) = dataStore.edit {
        it[Keys.ONBOARDING_COMPLETED] = done
    }

    suspend fun setPermissionExplained(done: Boolean) = dataStore.edit {
        it[Keys.PERMISSION_EXPLAINED] = done
    }

    suspend fun setThemeMode(mode: ThemeMode) = dataStore.edit {
        it[Keys.THEME_MODE] = mode.name
    }

    suspend fun setDnsProvider(providerId: String, customHostname: String = "") = dataStore.edit {
        it[Keys.SELECTED_PROVIDER_ID] = providerId
        if (providerId == "custom") {
            it[Keys.CUSTOM_DNS_HOSTNAME] = customHostname.trim().lowercase()
        }
    }

    suspend fun setCustomDnsHostname(hostname: String) = dataStore.edit {
        it[Keys.CUSTOM_DNS_HOSTNAME] = hostname.trim().lowercase()
    }

    suspend fun setProtectionIntentEnabled(enabled: Boolean) = dataStore.edit {
        it[Keys.PROTECTION_INTENT_ENABLED] = enabled
    }

    suspend fun saveUserPin(hash: String, salt: String) = dataStore.edit {
        it[Keys.PIN_ENABLED] = true
        it[Keys.PIN_HASH] = hash
        it[Keys.PIN_SALT] = salt
        it[Keys.PIN_FAILED_ATTEMPTS] = 0
        it[Keys.PIN_LOCKOUT_UNTIL_MS] = 0L
    }

    suspend fun clearUserPin() = dataStore.edit {
        it[Keys.PIN_ENABLED] = false
        it[Keys.PIN_HASH] = ""
        it[Keys.PIN_SALT] = ""
        it[Keys.PIN_FAILED_ATTEMPTS] = 0
        it[Keys.PIN_LOCKOUT_UNTIL_MS] = 0L
    }

    suspend fun recordPinFailure(failedCount: Int, lockoutUntilMs: Long) = dataStore.edit {
        it[Keys.PIN_FAILED_ATTEMPTS] = failedCount
        it[Keys.PIN_LOCKOUT_UNTIL_MS] = lockoutUntilMs
    }

    suspend fun resetPinFailures() = dataStore.edit {
        it[Keys.PIN_FAILED_ATTEMPTS] = 0
        it[Keys.PIN_LOCKOUT_UNTIL_MS] = 0L
    }

    suspend fun saveGuardian(
        name: String,
        pinHash: String,
        pinSalt: String,
        approveBlocklist: Boolean,
        approveSettings: Boolean
    ) = dataStore.edit {
        it[Keys.GUARDIAN_ENABLED] = true
        it[Keys.GUARDIAN_NAME] = name.trim()
        it[Keys.GUARDIAN_PIN_HASH] = pinHash
        it[Keys.GUARDIAN_PIN_SALT] = pinSalt
        it[Keys.GUARDIAN_APPROVE_BLOCKLIST] = approveBlocklist
        it[Keys.GUARDIAN_APPROVE_SETTINGS] = approveSettings
    }

    suspend fun updateGuardianRules(approveBlocklist: Boolean, approveSettings: Boolean) = dataStore.edit {
        it[Keys.GUARDIAN_APPROVE_BLOCKLIST] = approveBlocklist
        it[Keys.GUARDIAN_APPROVE_SETTINGS] = approveSettings
    }

    suspend fun clearGuardian() = dataStore.edit {
        it[Keys.GUARDIAN_ENABLED] = false
        it[Keys.GUARDIAN_NAME] = ""
        it[Keys.GUARDIAN_PIN_HASH] = ""
        it[Keys.GUARDIAN_PIN_SALT] = ""
    }

    suspend fun setNotificationPrefs(tamper: Boolean, wellbeing: Boolean) = dataStore.edit {
        it[Keys.NOTIFY_TAMPER] = tamper
        it[Keys.NOTIFY_WELLBEING] = wellbeing
    }

    suspend fun setWellbeingPrefs(dailyGoalMinutes: Int, motivationMessage: String) = dataStore.edit {
        it[Keys.DAILY_FOCUS_GOAL_MINUTES] = dailyGoalMinutes.coerceIn(10, 480)
        it[Keys.MOTIVATION_MESSAGE] = motivationMessage.trim()
            .ifBlank { "Every calm choice strengthens your focus and peace of mind." }
    }

    suspend fun recordCheckResult(timestamp: Long, status: String, summary: String) = dataStore.edit {
        it[Keys.LAST_CHECK_TIMESTAMP] = timestamp
        it[Keys.LAST_CHECK_STATUS] = status
        it[Keys.LAST_CHECK_SUMMARY] = summary
    }

    // Strictly local, private Personal Streak Tracker preferences (never synced or notified)
    suspend fun updateStreakGoal(goalDays: Int, startEpochDay: Long) = dataStore.edit {
        it[Keys.STREAK_CONFIGURED] = true
        it[Keys.STREAK_GOAL_DAYS] = goalDays.coerceIn(1, 3650)
        it[Keys.STREAK_GOAL_START_DAY] = startEpochDay
        if ((it[Keys.STREAK_LAST_RESET_DAY] ?: -1L) < 0L) {
            it[Keys.STREAK_LAST_RESET_DAY] = startEpochDay
        }
    }

    suspend fun updateStreakDates(startEpochDay: Long, lastResetEpochDay: Long) = dataStore.edit {
        it[Keys.STREAK_CONFIGURED] = true
        it[Keys.STREAK_GOAL_START_DAY] = startEpochDay
        it[Keys.STREAK_LAST_RESET_DAY] = lastResetEpochDay
    }

    suspend fun cycleStreakMotivation(nextIndex: Int) = dataStore.edit {
        it[Keys.STREAK_MOTIVATION_INDEX] = nextIndex
    }

    // Motiva AI Preferences
    suspend fun setMotivaLanguage(language: String) = dataStore.edit {
        it[Keys.MOTIVA_LANGUAGE] = language
    }

    suspend fun setMotivaCoachingMode(mode: String) = dataStore.edit {
        it[Keys.MOTIVA_COACHING_MODE] = mode
    }

    suspend fun setMotivaResponseLength(length: String) = dataStore.edit {
        it[Keys.MOTIVA_RESPONSE_LENGTH] = length
    }

    suspend fun setMotivaEmojiFrequency(frequency: String) = dataStore.edit {
        it[Keys.MOTIVA_EMOJI_FREQUENCY] = frequency
    }

    suspend fun setMotivaVoiceSpeed(speed: Float) = dataStore.edit {
        it[Keys.MOTIVA_VOICE_SPEED] = speed.coerceIn(0.6f, 1.8f)
    }

    suspend fun setMotivaVoiceName(voiceName: String) = dataStore.edit {
        it[Keys.MOTIVA_VOICE_NAME] = voiceName
    }

    suspend fun setMotivaContextualEnabled(enabled: Boolean) = dataStore.edit {
        it[Keys.MOTIVA_CONTEXTUAL_ENABLED] = enabled
    }

    suspend fun setMotivaOptionalGoal(goal: String, consented: Boolean) = dataStore.edit {
        it[Keys.MOTIVA_OPTIONAL_GOAL] = goal.trim().take(180)
        it[Keys.MOTIVA_GOAL_CONSENT] = consented
    }

    // Real VPN DNS counters
    suspend fun setVpnDnsActiveIntent(enabled: Boolean) = dataStore.edit {
        it[Keys.VPN_DNS_ACTIVE_INTENT] = enabled
    }

    suspend fun updateVpnDailyCounters(epochDay: Long, blockedToday: Int, totalToday: Int) = dataStore.edit {
        it[Keys.VPN_COUNTER_EPOCH_DAY] = epochDay
        it[Keys.VPN_BLOCKED_TODAY] = blockedToday.coerceAtLeast(0)
        it[Keys.VPN_QUERIES_TODAY] = totalToday.coerceAtLeast(0)
    }
}
