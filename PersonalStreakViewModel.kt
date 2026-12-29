package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SaveYourselfApp
import com.example.data.local.StreakCheckInEntity
import com.example.data.local.StreakPeriodEntity
import com.example.data.local.StreakRepository
import com.example.data.preferences.AppSettings
import com.example.data.preferences.SettingsRepository
import com.example.streak.CalendarDayCell
import com.example.streak.StreakDateCalculator
import com.example.streak.StreakMilestones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PersonalStreakUiState(
    val configured: Boolean = false,
    val todayEpochDay: Long = StreakDateCalculator.todayEpochDay(),
    val currentStreakDays: Int = 0,
    val totalCompletedDays: Int = 0,
    val goalDays: Int = 30,
    val goalStartEpochDay: Long = -1L,
    val lastResetEpochDay: Long = -1L,
    val isTodayCheckedIn: Boolean = false,
    val checkedInDays: Set<Long> = emptySet(),
    val periods: List<StreakPeriodEntity> = emptyList(),
    val weekDays: List<Long> = emptyList(),
    val calendarYear: Int = StreakDateCalculator.toYmd(StreakDateCalculator.todayEpochDay()).year,
    val calendarMonth: Int = StreakDateCalculator.toYmd(StreakDateCalculator.todayEpochDay()).month,
    val monthGrid: List<CalendarDayCell> = emptyList(),
    val motivationMessage: String = StreakMilestones.supportiveMessages.first(),
    val feedbackMessage: String? = null
) {
    val goalProgress: Float
        get() = if (goalDays <= 0) 0f else (currentStreakDays.toFloat() / goalDays.toFloat()).coerceIn(0f, 1f)
    val goalPercent: Int get() = (goalProgress * 100f).toInt()
    val daysRemaining: Int get() = (goalDays - currentStreakDays).coerceAtLeast(0)
    val earnedMilestonesCount: Int get() = StreakMilestones.all.count { currentStreakDays >= it.days }
    val longestStreakDays: Int
        get() = maxOf(
            currentStreakDays,
            periods.maxOfOrNull { it.completedDays } ?: 0
        )
}

/**
 * Isolated ViewModel strictly for the private Personal Streak Tracker.
 * By design, this ViewModel never writes to app_events, never posts notifications,
 * never accesses Trusted Adult settings, and never transmits data off-device.
 */
class PersonalStreakViewModel(
    application: Application,
    private val settingsRepo: SettingsRepository,
    private val streakRepo: StreakRepository,
    private val todayProvider: () -> Long = { StreakDateCalculator.todayEpochDay() }
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        settingsRepo = (application as SaveYourselfApp).container.settingsRepository,
        streakRepo = (application as SaveYourselfApp).container.streakRepository
    )

    private val initialYmd = StreakDateCalculator.toYmd(todayProvider())
    private val _calendarMonth = MutableStateFlow(initialYmd.year to initialYmd.month)
    private val _feedback = MutableStateFlow<String?>(null)

    val uiState: StateFlow<PersonalStreakUiState> = combine(
        settingsRepo.settings,
        streakRepo.periods,
        streakRepo.checkIns,
        _calendarMonth,
        _feedback
    ) { settings, periods, checkIns, ym, feedback ->
        buildState(settings, periods, checkIns, ym.first, ym.second, feedback)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PersonalStreakUiState()
    )

    private fun buildState(
        settings: AppSettings,
        periods: List<StreakPeriodEntity>,
        checkIns: List<StreakCheckInEntity>,
        year: Int,
        month: Int,
        feedback: String?
    ): PersonalStreakUiState {
        val today = todayProvider()
        val effectiveReset = settings.streakLastResetEpochDay
        val effectiveStart = settings.streakGoalStartEpochDay
        val currentStreak = if (settings.streakConfigured && effectiveReset >= 0L) {
            StreakDateCalculator.daysSinceReset(effectiveReset, today)
        } else {
            0
        }
        val checkInSet = checkIns.map { it.epochDay }.toSet()
        // Total completed days counts distinct checked-in days OR archived + active days without double-counting
        val historicalDaysSum = periods.sumOf { it.completedDays }
        val totalCompleted = maxOf(
            checkInSet.size,
            historicalDaysSum + currentStreak
        )
        val historicalResetDays = periods.map { it.startEpochDay }.toSet()
        val grid = StreakDateCalculator.buildMonthGrid(
            year = year,
            month1Based = month,
            todayEpochDay = today,
            checkedInDays = checkInSet,
            activeResetEpochDay = if (settings.streakConfigured) effectiveReset else -1L,
            historicalResetDays = historicalResetDays
        )
        val messages = StreakMilestones.supportiveMessages
        val safeIdx = Math.floorMod(settings.streakMotivationIndex, messages.size)

        return PersonalStreakUiState(
            configured = settings.streakConfigured,
            todayEpochDay = today,
            currentStreakDays = currentStreak,
            totalCompletedDays = totalCompleted,
            goalDays = settings.streakGoalDays.coerceIn(1, 3650),
            goalStartEpochDay = effectiveStart,
            lastResetEpochDay = effectiveReset,
            isTodayCheckedIn = today in checkInSet,
            checkedInDays = checkInSet,
            periods = periods,
            weekDays = StreakDateCalculator.lastSevenDays(today),
            calendarYear = year,
            calendarMonth = month,
            monthGrid = grid,
            motivationMessage = messages[safeIdx],
            feedbackMessage = feedback
        )
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun shiftCalendarMonth(delta: Int) {
        val (y, m) = _calendarMonth.value
        _calendarMonth.value = StreakDateCalculator.shiftMonth(y, m, delta)
    }

    fun jumpToCurrentMonth() {
        val ymd = StreakDateCalculator.toYmd(todayProvider())
        _calendarMonth.value = ymd.year to ymd.month
    }

    fun startTracking(goalDays: Int): String? {
        if (goalDays !in 1..3650) {
            return "Choose a personal goal between 1 and 3,650 days."
        }
        val today = todayProvider()
        viewModelScope.launch {
            settingsRepo.updateStreakGoal(goalDays, today)
            streakRepo.markDayCheckedIn(today)
            _feedback.value = "Personal streak started. Take it one calm day at a time."
        }
        return null
    }

    fun updateGoalDays(goalDays: Int): String? {
        if (goalDays !in 1..3650) {
            return "Goal must be between 1 and 3,650 days."
        }
        val today = todayProvider()
        viewModelScope.launch {
            val current = settingsRepo.settings.first()
            val currentStart = current.streakGoalStartEpochDay.takeIf { it >= 0L } ?: today
            settingsRepo.updateStreakGoal(goalDays, currentStart)
            _feedback.value = "Personal goal updated to $goalDays day${if (goalDays == 1) "" else "s"}."
        }
        return null
    }

    fun updateLastResetDate(newResetEpochDay: Long): String? {
        val today = todayProvider()
        if (newResetEpochDay > today) {
            return "Last reset date cannot be in the future."
        }
        val earliestReasonable = StreakDateCalculator.epochDayOf(2000, 1, 1)
        if (newResetEpochDay < earliestReasonable) {
            return "Choose a date from the year 2000 or later."
        }
        viewModelScope.launch {
            val current = settingsRepo.settings.first()
            val currentStart = current.streakGoalStartEpochDay
            val updatedStart = if (currentStart < 0L || newResetEpochDay < currentStart) {
                newResetEpochDay
            } else {
                currentStart
            }
            settingsRepo.updateStreakDates(
                startEpochDay = updatedStart,
                lastResetEpochDay = newResetEpochDay
            )
            _feedback.value = "Last reset date updated to ${StreakDateCalculator.formatShortDate(newResetEpochDay)}."
        }
        return null
    }

    fun performFreshStartReset(reflectionNote: String = "") {
        val today = todayProvider()
        viewModelScope.launch {
            val current = settingsRepo.settings.first()
            if (current.streakConfigured && current.streakLastResetEpochDay >= 0L) {
                val completed = StreakDateCalculator.daysSinceReset(current.streakLastResetEpochDay, today)
                if (completed > 0 || current.streakLastResetEpochDay < today) {
                    streakRepo.recordPeriod(
                        startEpochDay = current.streakLastResetEpochDay,
                        endEpochDay = today,
                        goalDays = current.streakGoalDays,
                        completedDays = completed,
                        note = reflectionNote
                    )
                }
            }
            settingsRepo.updateStreakDates(startEpochDay = today, lastResetEpochDay = today)
            settingsRepo.cycleStreakMotivation(current.streakMotivationIndex + 1)
            _feedback.value = "Fresh start saved. Every step forward still counts."
        }
    }

    fun toggleTodayCheckIn() {
        val today = todayProvider()
        viewModelScope.launch {
            val current = settingsRepo.settings.first()
            if (!current.streakConfigured) {
                settingsRepo.updateStreakGoal(current.streakGoalDays, today)
            }
            val checkedIn = streakRepo.checkIns.first().any { it.epochDay == today }
            if (checkedIn) {
                streakRepo.unmarkDayCheckedIn(today)
                _feedback.value = "Today's check-in removed."
            } else {
                streakRepo.markDayCheckedIn(today)
                _feedback.value = "Nice work checking in today!"
            }
        }
    }

    fun cycleMotivation() {
        viewModelScope.launch {
            val current = settingsRepo.settings.first()
            settingsRepo.cycleStreakMotivation(current.streakMotivationIndex + 1)
        }
    }

    fun deletePeriod(id: Long) {
        viewModelScope.launch {
            streakRepo.deletePeriod(id)
            _feedback.value = "Entry removed from local history."
        }
    }
}
