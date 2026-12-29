package com.example.data.preferences

enum class ThemeMode { DARK, LIGHT, SYSTEM }

data class AppSettings(
    val onboardingCompleted: Boolean = false,
    val permissionExplained: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val selectedProviderId: String = "cloudflare_family",
    val customDnsHostname: String = "",
    val protectionIntentEnabled: Boolean = false,
    val pinEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val pinFailedAttempts: Int = 0,
    val pinLockoutUntilMs: Long = 0L,
    val guardianEnabled: Boolean = false,
    val guardianName: String = "",
    val guardianPinHash: String = "",
    val guardianPinSalt: String = "",
    val guardianApproveBlocklist: Boolean = true,
    val guardianApproveSettings: Boolean = true,
    val notifyTamper: Boolean = true,
    val notifyWellbeing: Boolean = true,
    val dailyFocusGoalMinutes: Int = 60,
    val motivationMessage: String = "Every calm choice strengthens your focus and peace of mind.",
    val lastCheckTimestamp: Long = 0L,
    val lastCheckStatus: String = "UNVERIFIED",
    val lastCheckSummary: String = "No verification check run yet.",
    // Strictly private local Personal Streak Tracker fields (never shared with guardians or notifications)
    val streakConfigured: Boolean = false,
    val streakGoalDays: Int = 30,
    val streakGoalStartEpochDay: Long = -1L,
    val streakLastResetEpochDay: Long = -1L,
    val streakMotivationIndex: Int = 0,
    // Motiva AI Companion local preferences (Personal Streak is NEVER included)
    val motivaLanguage: String = "AUTO", // AUTO, BANGLA, ENGLISH, MIXED
    val motivaCoachingMode: String = "DISCIPLINE",
    val motivaResponseLength: String = "BALANCED", // CONCISE, BALANCED, DETAILED
    val motivaEmojiFrequency: String = "NATURAL", // MINIMAL, NATURAL, EXPRESSIVE
    val motivaVoiceSpeed: Float = 1.0f,
    val motivaVoiceName: String = "",
    val motivaContextualEnabled: Boolean = true,
    val motivaOptionalGoal: String = "",
    val motivaGoalConsent: Boolean = false,
    // Real local DNS VpnService counters (0 when never run; never fabricated)
    val vpnDnsActiveIntent: Boolean = false,
    val vpnBlockedToday: Int = 0,
    val vpnQueriesToday: Int = 0,
    val vpnCounterEpochDay: Long = -1L
)
