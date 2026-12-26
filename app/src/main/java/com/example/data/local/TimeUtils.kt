package com.example.data.local

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object TimeUtils {

    private val dateKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String =
        dateKeyFormat.format(Date(nowMillis))

    fun minutesOfDay(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun secondsOfDay(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return cal.get(Calendar.HOUR_OF_DAY) * 3600 +
            cal.get(Calendar.MINUTE) * 60 +
            cal.get(Calendar.SECOND)
    }

    fun formatMinutesTo12Hour(minutesOfDay: Int, nepaliDigits: Boolean = false): String {
        val normalized = ((minutesOfDay % 1440) + 1440) % 1440
        val hour24 = normalized / 60
        val min = normalized % 60
        val amPm = if (hour24 < 12) {
            if (nepaliDigits) "बिहान" else "AM"
        } else {
            if (nepaliDigits) {
                when {
                    hour24 < 17 -> "दिउँसो"
                    hour24 < 20 -> "साँझ"
                    else -> "राति"
                }
            } else "PM"
        }
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val text = String.format(Locale.US, "%02d:%02d", hour12, min)
        return if (nepaliDigits) "${toNepaliDigits(text)} $amPm" else "$text $amPm"
    }

    fun formatTimeRange(startMinutes: Int, endMinutes: Int, nepaliDigits: Boolean = false): String {
        if (startMinutes == endMinutes) return formatMinutesTo12Hour(startMinutes, nepaliDigits)
        return "${formatMinutesTo12Hour(startMinutes, nepaliDigits)} – ${formatMinutesTo12Hour(endMinutes, nepaliDigits)}"
    }

    fun formatDurationMinutes(minutes: Int, nepali: Boolean = false): String {
        if (minutes <= 0) return if (nepali) "अलार्म" else "Alarm"
        val hrs = minutes / 60
        val mins = minutes % 60
        return when {
            hrs > 0 && mins > 0 -> if (nepali) "${toNepaliDigits("$hrs")} घण्टा ${toNepaliDigits("$mins")} मिनेट" else "${hrs}h ${mins}m"
            hrs > 0 -> if (nepali) "${toNepaliDigits("$hrs")} घण्टा" else "${hrs}h"
            else -> if (nepali) "${toNepaliDigits("$mins")} मिनेट" else "$mins min"
        }
    }

    fun formatCountdownSeconds(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun sleepDurationMinutes(bedtimeMinutes: Int, wakeUpMinutes: Int): Int {
        val b = ((bedtimeMinutes % 1440) + 1440) % 1440
        val w = ((wakeUpMinutes % 1440) + 1440) % 1440
        val diff = if (w > b) w - b else (1440 - b) + w
        return if (diff == 0) 480 else diff
    }

    /**
     * Computes the next future wall-clock trigger timestamp for the given minute-of-day.
     * If that minute has already passed today (or is within the past 5 seconds), schedules tomorrow.
     */
    fun nextOccurrenceMillis(targetMinutesOfDay: Int, nowMillis: Long = System.currentTimeMillis()): Long {
        val normalized = ((targetMinutesOfDay % 1440) + 1440) % 1440
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, normalized / 60)
            set(Calendar.MINUTE, normalized % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis + 2_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun todayOccurrenceMillis(targetMinutesOfDay: Int, nowMillis: Long = System.currentTimeMillis()): Long {
        val normalized = ((targetMinutesOfDay % 1440) + 1440) % 1440
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, normalized / 60)
            set(Calendar.MINUTE, normalized % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun toNepaliDigits(input: String): String {
        val map = mapOf(
            '0' to '०', '1' to '१', '2' to '२', '3' to '३', '4' to '४',
            '5' to '५', '6' to '६', '7' to '७', '8' to '८', '9' to '९'
        )
        return buildString {
            for (c in input) append(map[c] ?: c)
        }
    }

    fun currentDateLabel(nowMillis: Long = System.currentTimeMillis(), nepali: Boolean = false): String {
        val fmt = SimpleDateFormat("EEEE, d MMMM yyyy", if (nepali) Locale.forLanguageTag("ne-NP") else Locale.US)
        return fmt.format(Date(nowMillis))
    }

    fun currentClockLabel(nowMillis: Long = System.currentTimeMillis(), nepali: Boolean = false): String {
        val fmt = SimpleDateFormat("hh:mm:ss a", Locale.US)
        val raw = fmt.format(Date(nowMillis))
        return if (nepali) {
            val hms = raw.substringBefore(" ")
            val amPm = if (raw.endsWith("AM")) "AM" else "PM"
            "${toNepaliDigits(hms)} $amPm"
        } else raw
    }

    fun formatShortTime(millis: Long): String =
        SimpleDateFormat("hh:mm a", Locale.US).format(Date(millis))
}
