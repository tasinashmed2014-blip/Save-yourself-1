package com.example.streak

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class Ymd(val year: Int, val month: Int, val day: Int)

data class CalendarDayCell(
    val epochDay: Long,
    val dayOfMonth: Int,
    val isInCurrentMonth: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean,
    val isCheckedIn: Boolean,
    val isInActiveStreak: Boolean,
    val isResetDay: Boolean
)

/**
 * Pure proleptic Gregorian epoch-day calculator compatible with API 24+ (no java.time needed).
 * Immune to Daylight Saving Time 23h/25h transitions and timezone offset shifts because
 * dates are converted strictly using local (year, month, day) calendar fields.
 */
object StreakDateCalculator {

    private val monthNames = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    private val shortMonthNames = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    private val shortWeekdays = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    fun todayEpochDay(
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMs }
        return epochDayOf(
            year = cal.get(Calendar.YEAR),
            month1Based = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    /** Howard Hinnant's civil-to-days algorithm (exact for all proleptic Gregorian dates). */
    fun epochDayOf(year: Int, month1Based: Int, day: Int): Long {
        val y = year.toLong() - if (month1Based <= 2) 1L else 0L
        val era = (if (y >= 0) y else y - 399L) / 400L
        val yoe = y - era * 400L
        val m = month1Based.toLong()
        val doy = (153L * (m + if (m > 2) -3L else 9L) + 2L) / 5L + day.toLong() - 1L
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
        return era * 146_097L + doe - 719_468L
    }

    /** Howard Hinnant's days-to-civil algorithm. */
    fun toYmd(epochDay: Long): Ymd {
        val z = epochDay + 719_468L
        val era = (if (z >= 0) z else z - 146_096L) / 146_097L
        val doe = z - era * 146_097L
        val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
        val y = yoe + era * 400L
        val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
        val mp = (5L * doy + 2L) / 153L
        val d = doy - (153L * mp + 2L) / 5L + 1L
        val m = mp + if (mp < 10L) 3L else -9L
        val finalYear = y + if (m <= 2L) 1L else 0L
        return Ymd(finalYear.toInt(), m.toInt(), d.toInt())
    }

    fun daysSinceReset(lastResetEpochDay: Long, todayEpochDay: Long): Int {
        if (lastResetEpochDay < 0L) return 0
        return (todayEpochDay - lastResetEpochDay).coerceAtLeast(0L).toInt()
    }

    /** Returns 0 for Sunday, 1 for Monday, ..., 6 for Saturday (1970-01-01 was Thursday = 4). */
    fun dayOfWeekIndex(epochDay: Long): Int {
        val mod = ((epochDay + 4L) % 7L + 7L) % 7L
        return mod.toInt()
    }

    fun shortWeekdayLabel(epochDay: Long): String = shortWeekdays[dayOfWeekIndex(epochDay)]

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun daysInMonth(year: Int, month1Based: Int): Int = when (month1Based) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 30
    }

    fun formatShortDate(epochDay: Long): String {
        if (epochDay < 0L) return "Not set"
        val ymd = toYmd(epochDay)
        val m = shortMonthNames.getOrElse(ymd.month - 1) { "—" }
        return String.format(Locale.getDefault(), "%s %d, %d", m, ymd.day, ymd.year)
    }

    fun formatMonthYear(year: Int, month1Based: Int): String {
        val m = monthNames.getOrElse(month1Based - 1) { "" }
        return "$m $year"
    }

    fun shiftMonth(year: Int, month1Based: Int, deltaMonths: Int): Pair<Int, Int> {
        val total = year * 12 + (month1Based - 1) + deltaMonths
        val newYear = Math.floorDiv(total, 12)
        val newMonth = Math.floorMod(total, 12) + 1
        return newYear to newMonth
    }

    /** Last 7 calendar days ending on [todayEpochDay], oldest to newest. */
    fun lastSevenDays(todayEpochDay: Long): List<Long> =
        ((todayEpochDay - 6L)..todayEpochDay).toList()

    /** Builds a 7-column Sunday-start calendar grid for the given month. */
    fun buildMonthGrid(
        year: Int,
        month1Based: Int,
        todayEpochDay: Long,
        checkedInDays: Set<Long>,
        activeResetEpochDay: Long,
        historicalResetDays: Set<Long>
    ): List<CalendarDayCell> {
        val firstEpochDay = epochDayOf(year, month1Based, 1)
        val leadingBlanks = dayOfWeekIndex(firstEpochDay)
        val totalDays = daysInMonth(year, month1Based)
        val totalCells = ((leadingBlanks + totalDays + 6) / 7) * 7
        val startGridDay = firstEpochDay - leadingBlanks.toLong()

        return (0 until totalCells).map { offset ->
            val day = startGridDay + offset.toLong()
            val ymd = toYmd(day)
            val inMonth = ymd.year == year && ymd.month == month1Based
            val inActiveStreak = activeResetEpochDay >= 0L && day in activeResetEpochDay..todayEpochDay
            val isReset = day == activeResetEpochDay || day in historicalResetDays
            CalendarDayCell(
                epochDay = day,
                dayOfMonth = ymd.day,
                isInCurrentMonth = inMonth,
                isToday = day == todayEpochDay,
                isFuture = day > todayEpochDay,
                isCheckedIn = day in checkedInDays,
                isInActiveStreak = inActiveStreak,
                isResetDay = isReset
            )
        }
    }

    /** Converts an epochDay to midday UTC millis safely for Android DatePickerDialog initialization. */
    fun epochDayToPickerMillis(epochDay: Long): Long {
        val ymd = toYmd(epochDay)
        return Calendar.getInstance(TimeZone.getDefault()).apply {
            clear()
            set(ymd.year, ymd.month - 1, ymd.day, 12, 0, 0)
        }.timeInMillis
    }
}

data class StreakMilestone(
    val days: Int,
    val title: String,
    val subtitle: String
)

object StreakMilestones {
    val all: List<StreakMilestone> = listOf(
        StreakMilestone(1, "First Step", "You showed up and started with intention."),
        StreakMilestone(3, "Steady Start", "Three mindful days of building new rhythm."),
        StreakMilestone(7, "One Full Week", "Seven days of balanced routine and focus."),
        StreakMilestone(14, "Two Weeks", "Consistency is becoming a natural habit."),
        StreakMilestone(30, "One Month", "Thirty days of calm, deliberate choices."),
        StreakMilestone(60, "Sixty Days", "Stronger focus and everyday steadiness."),
        StreakMilestone(90, "Ninety Days", "A full season of grounded digital wellbeing."),
        StreakMilestone(180, "Half Year", "Six months of thoughtful personal growth."),
        StreakMilestone(365, "One Year", "A full year of calm, intentional living.")
    )

    val supportiveMessages: List<String> = listOf(
        "Progress is built one calm, ordinary day at a time.",
        "Every fresh start counts. Kindness toward yourself keeps you moving forward.",
        "Healthy routines grow stronger through patience, not perfection.",
        "Focus on today's choice—small steady steps create lasting balance.",
        "Rest, movement, and connection all support clear thinking.",
        "A reset is simply recalibrating your path, never losing your progress."
    )
}
