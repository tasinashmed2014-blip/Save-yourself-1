package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SaveYourselfApp
import com.example.data.local.AppEventEntity
import com.example.data.local.DomainRuleEntity
import com.example.data.local.EventCategory
import com.example.data.local.EventSeverity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.RuleType
import com.example.data.local.VerificationLogEntity
import com.example.data.preferences.AppSettings
import com.example.data.preferences.ThemeMode
import com.example.dns.DnsCheckResult
import com.example.dns.DnsProvider
import com.example.dns.DnsProviders
import com.example.dns.DnsValidator
import com.example.dns.DomainValidationResult
import com.example.dns.ProtectionVerificationStatus
import com.example.notifications.NotificationHelper
import com.example.security.PinSecurityManager
import com.example.security.PinValidationResult
import com.example.vpn.DnsFilterVpnService
import com.example.vpn.VpnDnsRuntimeState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class FocusTimerState(
    val isRunning: Boolean = false,
    val selectedMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val startedAtMs: Long = 0L,
    val completedBanner: String? = null
)

data class MainUiState(
    val settings: AppSettings = AppSettings(),
    val activeProvider: DnsProvider = DnsProviders.CLOUDFLARE_FAMILY,
    val latestCheck: DnsCheckResult? = null,
    val isCheckingDns: Boolean = false,
    val domainRules: List<DomainRuleEntity> = emptyList(),
    val verificationLogs: List<VerificationLogEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity> = emptyList(),
    val events: List<AppEventEntity> = emptyList(),
    val focusTimer: FocusTimerState = FocusTimerState(),
    val vpnState: VpnDnsRuntimeState = VpnDnsRuntimeState(),
    val snackMessage: String? = null,
    val settingsLoaded: Boolean = false
) {
    val unreadEventsCount: Int get() = events.count { !it.isRead }
    val todayFocusMinutes: Int
        get() {
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val startOfDay = cal.timeInMillis
            return focusSessions.filter { it.completed && it.startTime >= startOfDay }
                .sumOf { it.durationMinutes }
        }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as SaveYourselfApp).container
    private val settingsRepo = container.settingsRepository
    private val ruleRepo = container.domainRuleRepository
    private val verificationRepo = container.verificationLogRepository
    private val focusRepo = container.focusSessionRepository
    private val eventRepo = container.appEventRepository
    private val dnsManager = container.dnsProtectionManager

    private val _latestCheck = MutableStateFlow<DnsCheckResult?>(null)
    private val _isCheckingDns = MutableStateFlow(false)
    private val _focusTimer = MutableStateFlow(FocusTimerState())
    private val _snackMessage = MutableStateFlow<String?>(null)
    private val _settingsLoaded = MutableStateFlow(false)

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            settingsRepo.settings.collect {
                _settingsLoaded.value = true
            }
        }
    }

    private data class AuxiliaryState(
        val latestCheck: DnsCheckResult?,
        val isChecking: Boolean,
        val timer: FocusTimerState,
        val snack: String?,
        val loaded: Boolean
    )

    private val auxiliaryFlow = combine(
        _latestCheck,
        _isCheckingDns,
        _focusTimer,
        _snackMessage,
        _settingsLoaded
    ) { check, checking, timer, snack, loaded ->
        AuxiliaryState(check, checking, timer, snack, loaded)
    }

    private val dbFlow = combine(
        ruleRepo.rules,
        verificationRepo.logs,
        focusRepo.sessions,
        eventRepo.events
    ) { rules, logs, sessions, events ->
        DbSnapshot(rules, logs, sessions, events)
    }

    private data class DbSnapshot(
        val rules: List<DomainRuleEntity>,
        val logs: List<VerificationLogEntity>,
        val sessions: List<FocusSessionEntity>,
        val events: List<AppEventEntity>
    )

    val uiState: StateFlow<MainUiState> = combine(
        settingsRepo.settings,
        dbFlow,
        auxiliaryFlow,
        DnsFilterVpnService.runtimeState
    ) { settings, db, aux, vpn ->
        MainUiState(
            settings = settings,
            activeProvider = DnsProviders.resolveProvider(
                settings.selectedProviderId,
                settings.customDnsHostname
            ),
            latestCheck = aux.latestCheck,
            isCheckingDns = aux.isChecking,
            domainRules = db.rules,
            verificationLogs = db.logs,
            focusSessions = db.sessions,
            events = db.events,
            focusTimer = aux.timer,
            vpnState = vpn,
            snackMessage = aux.snack,
            settingsLoaded = aux.loaded
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    fun clearSnack() {
        _snackMessage.value = null
    }

    fun showMessage(message: String) {
        _snackMessage.value = message
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsRepo.setOnboardingCompleted(true)
        }
    }

    fun markPermissionExplained() {
        viewModelScope.launch {
            settingsRepo.setPermissionExplained(true)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepo.setThemeMode(mode)
        }
    }

    fun selectDnsProvider(providerId: String, customHostname: String = ""): String? {
        if (providerId == "custom") {
            when (val res = DnsValidator.validateDotHostname(customHostname)) {
                is DomainValidationResult.Invalid -> return res.reason
                is DomainValidationResult.Valid -> {
                    viewModelScope.launch {
                        settingsRepo.setDnsProvider("custom", res.normalized)
                        eventRepo.logEvent(
                            EventCategory.PROTECTION,
                            EventSeverity.INFO,
                            "Custom DNS selected",
                            "Target resolver updated to ${res.normalized}."
                        )
                        _snackMessage.value = "Saved custom resolver: ${res.normalized}"
                    }
                    return null
                }
            }
        }
        viewModelScope.launch {
            settingsRepo.setDnsProvider(providerId)
            val chosen = DnsProviders.resolveProvider(providerId, "")
            eventRepo.logEvent(
                EventCategory.PROTECTION,
                EventSeverity.INFO,
                "DNS provider changed",
                "Target resolver set to ${chosen.name} (${chosen.hostname})."
            )
            _snackMessage.value = "Selected ${chosen.name}"
        }
        return null
    }

    fun setProtectionIntent(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setProtectionIntentEnabled(enabled)
            eventRepo.logEvent(
                EventCategory.PROTECTION,
                if (enabled) EventSeverity.INFO else EventSeverity.WARN,
                if (enabled) "Protection reminders enabled" else "Protection reminders paused",
                if (enabled) "Save Yourself will monitor and notify you if Private DNS is not verified."
                else "Protection reminder checks have been paused."
            )
        }
    }

    fun runDnsVerification() {
        if (_isCheckingDns.value) return
        viewModelScope.launch {
            _isCheckingDns.value = true
            try {
                val settings = uiState.value.settings
                val provider = DnsProviders.resolveProvider(
                    settings.selectedProviderId,
                    settings.customDnsHostname
                )
                val targetHost = if (provider.id == "custom" && provider.hostname.isBlank()) {
                    DnsProviders.CLOUDFLARE_FAMILY.hostname
                } else {
                    provider.hostname
                }
                val result = dnsManager.verifyProtection(targetHost)
                _latestCheck.value = result

                settingsRepo.recordCheckResult(
                    timestamp = result.checkedAtMs,
                    status = result.status.name,
                    summary = result.headline
                )
                verificationRepo.record(
                    VerificationLogEntity(
                        timestamp = result.checkedAtMs,
                        providerHostname = result.expectedHostname,
                        status = result.status.name,
                        systemPrivateDnsActive = result.systemPrivateDnsActive,
                        systemPrivateDnsHost = result.systemPrivateDnsServerName,
                        reachable = result.resolverReachable,
                        latencyMs = result.latencyMs,
                        summary = result.headline
                    )
                )

                val severity = when (result.status) {
                    ProtectionVerificationStatus.VERIFIED_MATCH -> EventSeverity.INFO
                    ProtectionVerificationStatus.ACTIVE_DIFFERENT_HOST,
                    ProtectionVerificationStatus.ACTIVE_OPPORTUNISTIC,
                    ProtectionVerificationStatus.NOT_ACTIVE -> EventSeverity.WARN
                    else -> EventSeverity.ALERT
                }
                val category = if (settings.protectionIntentEnabled &&
                    result.status != ProtectionVerificationStatus.VERIFIED_MATCH &&
                    result.status != ProtectionVerificationStatus.UNKNOWN_LEGACY_API
                ) EventCategory.TAMPER else EventCategory.PROTECTION

                eventRepo.logEvent(category, severity, result.headline, result.detail)

                if (category == EventCategory.TAMPER && settings.notifyTamper) {
                    NotificationHelper.postNotification(
                        context = getApplication(),
                        channelId = NotificationHelper.CHANNEL_PROTECTION,
                        notificationId = 4102,
                        title = result.headline,
                        body = result.detail
                    )
                }
            } finally {
                _isCheckingDns.value = false
            }
        }
    }

    fun addDomainRule(rawDomain: String, type: RuleType, note: String): String? {
        val validation = DnsValidator.validateRuleDomain(rawDomain)
        if (validation is DomainValidationResult.Invalid) return validation.reason
        val normalized = (validation as DomainValidationResult.Valid).normalized
        val settings = uiState.value.settings
        val needsApproval = type == RuleType.ALLOW &&
            settings.guardianEnabled &&
            settings.guardianApproveBlocklist

        viewModelScope.launch {
            if (ruleRepo.exists(normalized, type)) {
                _snackMessage.value = "$normalized is already in your ${if (type == RuleType.BLOCK) "blocklist" else "allowlist"}."
                return@launch
            }
            ruleRepo.addRule(
                domain = normalized,
                type = type,
                note = note.trim(),
                requiresGuardianApproval = needsApproval,
                isApproved = !needsApproval
            )
            eventRepo.logEvent(
                EventCategory.PROTECTION,
                EventSeverity.INFO,
                if (needsApproval) "Allowlist request pending" else "Domain rule added",
                if (needsApproval) "$normalized awaits Trusted Adult approval."
                else "$normalized added to ${if (type == RuleType.BLOCK) "blocklist" else "exceptions"}."
            )
            _snackMessage.value = if (needsApproval) {
                "Added $normalized (waiting for guardian approval)"
            } else {
                "Added $normalized"
            }
        }
        return null
    }

    fun approveDomainRule(rule: DomainRuleEntity, guardianPin: String): Boolean {
        val settings = uiState.value.settings
        val valid = PinSecurityManager.verifyPin(
            guardianPin,
            settings.guardianPinHash,
            settings.guardianPinSalt
        )
        if (valid) {
            viewModelScope.launch {
                ruleRepo.approveRule(rule)
                eventRepo.logEvent(
                    EventCategory.SECURITY,
                    EventSeverity.INFO,
                    "Exception approved",
                    "${settings.guardianName.ifBlank { "Trusted Adult" }} approved ${rule.domain}."
                )
                _snackMessage.value = "${rule.domain} approved"
            }
        }
        return valid
    }

    fun deleteDomainRule(rule: DomainRuleEntity) {
        viewModelScope.launch {
            ruleRepo.deleteRule(rule)
            _snackMessage.value = "Removed ${rule.domain}"
        }
    }

    // --- PIN & Trusted Adult Security ---

    fun setupUserPin(pin: String): String? {
        val validation = PinSecurityManager.validatePinFormat(pin)
        if (validation is PinValidationResult.Invalid) return validation.message
        val hashed = PinSecurityManager.hashPin(pin)
        viewModelScope.launch {
            settingsRepo.saveUserPin(hashed.hashBase64, hashed.saltBase64)
            eventRepo.logEvent(
                EventCategory.SECURITY,
                EventSeverity.INFO,
                "App PIN enabled",
                "Salted PBKDF2 PIN hash stored securely on device."
            )
            _snackMessage.value = "PIN security enabled"
        }
        return null
    }

    fun verifyUserPin(pin: String): Pair<Boolean, String?> {
        val settings = uiState.value.settings
        val now = System.currentTimeMillis()
        if (settings.pinLockoutUntilMs > now) {
            val secs = ((settings.pinLockoutUntilMs - now) / 1000L).coerceAtLeast(1L)
            return false to "Too many attempts. Please wait ${secs}s before trying again."
        }
        val matches = PinSecurityManager.verifyPin(pin, settings.pinHash, settings.pinSalt)
        if (matches) {
            viewModelScope.launch { settingsRepo.resetPinFailures() }
            return true to null
        }
        val nextFailures = settings.pinFailedAttempts + 1
        val lockoutMs = PinSecurityManager.computeLockoutDurationMs(nextFailures)
        val until = if (lockoutMs > 0) now + lockoutMs else 0L
        viewModelScope.launch {
            settingsRepo.recordPinFailure(nextFailures, until)
            if (lockoutMs > 0) {
                eventRepo.logEvent(
                    EventCategory.SECURITY,
                    EventSeverity.WARN,
                    "PIN verification delayed",
                    "$nextFailures failed attempts detected. Protection delay active."
                )
            }
        }
        val msg = if (lockoutMs > 0) {
            "Incorrect PIN. Please wait ${lockoutMs / 1000L}s before retrying."
        } else {
            "Incorrect PIN ($nextFailures failed attempt${if (nextFailures == 1) "" else "s"})."
        }
        return false to msg
    }

    fun removeUserPin() {
        viewModelScope.launch {
            settingsRepo.clearUserPin()
            eventRepo.logEvent(
                EventCategory.SECURITY,
                EventSeverity.WARN,
                "App PIN removed",
                "PIN lock for protected settings was turned off."
            )
            _snackMessage.value = "PIN removed"
        }
    }

    fun setupGuardian(
        name: String,
        guardianPin: String,
        approveBlocklist: Boolean,
        approveSettings: Boolean
    ): String? {
        if (name.trim().length < 2) return "Enter the trusted adult's name."
        val validation = PinSecurityManager.validatePinFormat(guardianPin)
        if (validation is PinValidationResult.Invalid) return validation.message
        val hashed = PinSecurityManager.hashPin(guardianPin)
        viewModelScope.launch {
            settingsRepo.saveGuardian(
                name = name.trim(),
                pinHash = hashed.hashBase64,
                pinSalt = hashed.saltBase64,
                approveBlocklist = approveBlocklist,
                approveSettings = approveSettings
            )
            eventRepo.logEvent(
                EventCategory.SECURITY,
                EventSeverity.INFO,
                "Trusted Adult connected",
                "${name.trim()} completed transparent setup with guardian authorization."
            )
            _snackMessage.value = "${name.trim()} added as Trusted Adult"
        }
        return null
    }

    fun verifyGuardianPin(pin: String): Boolean {
        val settings = uiState.value.settings
        if (!settings.guardianEnabled) return false
        return PinSecurityManager.verifyPin(pin, settings.guardianPinHash, settings.guardianPinSalt)
    }

    fun updateGuardianPermissions(approveBlocklist: Boolean, approveSettings: Boolean) {
        viewModelScope.launch {
            settingsRepo.updateGuardianRules(approveBlocklist, approveSettings)
            _snackMessage.value = "Guardian permissions updated"
        }
    }

    fun removeGuardian() {
        viewModelScope.launch {
            settingsRepo.clearGuardian()
            eventRepo.logEvent(
                EventCategory.SECURITY,
                EventSeverity.INFO,
                "Trusted Adult disconnected",
                "Guardian approval controls were removed transparently."
            )
            _snackMessage.value = "Trusted Adult removed"
        }
    }

    // --- Focus Timer & Wellbeing ---

    fun selectFocusDuration(minutes: Int) {
        if (_focusTimer.value.isRunning) return
        _focusTimer.value = FocusTimerState(
            selectedMinutes = minutes,
            remainingSeconds = minutes * 60
        )
    }

    fun startFocusTimer() {
        if (_focusTimer.value.isRunning) return
        val startMs = System.currentTimeMillis()
        val initialSeconds = _focusTimer.value.remainingSeconds.takeIf { it > 0 }
            ?: (_focusTimer.value.selectedMinutes * 60)
        _focusTimer.value = _focusTimer.value.copy(
            isRunning = true,
            remainingSeconds = initialSeconds,
            startedAtMs = startMs,
            completedBanner = null
        )
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_focusTimer.value.remainingSeconds > 0 && _focusTimer.value.isRunning) {
                delay(1_000L)
                _focusTimer.value = _focusTimer.value.copy(
                    remainingSeconds = (_focusTimer.value.remainingSeconds - 1).coerceAtLeast(0)
                )
            }
            if (_focusTimer.value.remainingSeconds == 0 && _focusTimer.value.isRunning) {
                val mins = _focusTimer.value.selectedMinutes
                focusRepo.record(startMs, mins, completed = true)
                eventRepo.logEvent(
                    EventCategory.WELLBEING,
                    EventSeverity.INFO,
                    "Focus session complete",
                    "You completed a ${mins}-minute mindful focus session. Great steadiness!"
                )
                if (uiState.value.settings.notifyWellbeing) {
                    NotificationHelper.postNotification(
                        context = getApplication(),
                        channelId = NotificationHelper.CHANNEL_WELLBEING,
                        notificationId = 4201,
                        title = "Focus session complete",
                        body = "Nice work finishing $mins minutes of intentional focus."
                    )
                }
                _focusTimer.value = FocusTimerState(
                    selectedMinutes = mins,
                    remainingSeconds = mins * 60,
                    completedBanner = "Well done! You completed $mins focused minutes."
                )
            }
        }
    }

    fun stopFocusTimer() {
        val current = _focusTimer.value
        timerJob?.cancel()
        if (current.isRunning) {
            val elapsedMinutes = ((current.selectedMinutes * 60 - current.remainingSeconds) / 60)
            if (elapsedMinutes >= 1) {
                viewModelScope.launch {
                    focusRepo.record(current.startedAtMs, elapsedMinutes, completed = false)
                }
            }
        }
        _focusTimer.value = FocusTimerState(
            selectedMinutes = current.selectedMinutes,
            remainingSeconds = current.selectedMinutes * 60
        )
    }

    fun updateWellbeingPrefs(dailyGoalMinutes: Int, motivationMessage: String) {
        viewModelScope.launch {
            settingsRepo.setWellbeingPrefs(dailyGoalMinutes, motivationMessage)
            _snackMessage.value = "Wellbeing preferences saved"
        }
    }

    // --- Notifications & Data Controls ---

    fun setNotificationPrefs(tamper: Boolean, wellbeing: Boolean) {
        viewModelScope.launch {
            settingsRepo.setNotificationPrefs(tamper, wellbeing)
        }
    }

    fun sendTestProtectionNotification(context: Context) {
        val posted = NotificationHelper.postNotification(
            context = context,
            channelId = NotificationHelper.CHANNEL_PROTECTION,
            notificationId = 4199,
            title = "Save Yourself notification test",
            body = "Protection and tamper alerts are working on this device."
        )
        viewModelScope.launch {
            eventRepo.logEvent(
                EventCategory.PROTECTION,
                EventSeverity.INFO,
                if (posted) "Test notification sent" else "Notification permission needed",
                if (posted) "Delivered to the Protection & Tamper Alerts channel."
                else "Enable notifications in Android Settings to receive tamper alerts."
            )
            _snackMessage.value = if (posted) "Test notification delivered" else "Notifications permission not granted"
        }
    }

    fun markAllEventsRead() {
        viewModelScope.launch { eventRepo.markAllRead() }
    }

    fun clearAllEvents() {
        viewModelScope.launch {
            eventRepo.clearAll()
            _snackMessage.value = "Notification history cleared"
        }
    }

    fun clearVerificationLogs() {
        viewModelScope.launch {
            verificationRepo.clearAll()
            _snackMessage.value = "Verification history cleared"
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
