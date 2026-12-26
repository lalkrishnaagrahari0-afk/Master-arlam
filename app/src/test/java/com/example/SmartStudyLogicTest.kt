package com.example

import com.example.data.local.DefaultRoutineSeed
import com.example.data.local.SettingsRepository
import com.example.data.local.TimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartStudyLogicTest {

    @Test
    fun defaultRoutineContainsAllRequiredMilestonesAndNepaliNotifications() {
        val items = DefaultRoutineSeed.items()
        assertEquals(23, items.size)

        val wake = items.first { it.isWakeUpAlarm }
        assertEquals(5 * 60 + 30, wake.startMinutes)
        assertEquals("शुभ प्रभात! अब उठ्ने समय भयो।", wake.notificationNe)

        val mathMorning = items.first { it.id == 3 }
        assertEquals(5 * 60 + 45, mathMorning.startMinutes)
        assertEquals(6 * 60 + 30, mathMorning.endMinutes)
        assertEquals("अब गणित र विज्ञान पढ्ने समय भयो।", mathMorning.notificationNe)

        val homework = items.first { it.id == 17 }
        assertEquals(19 * 60, homework.startMinutes)
        assertEquals("अब गृहकार्य गर्ने समय भयो।", homework.notificationNe)

        val sleep = items.first { it.isSleepAlarm }
        assertEquals(21 * 60 + 30, sleep.startMinutes)
        assertEquals("अब सुत्ने समय भयो। मोबाइल बन्द गर र आराम गर।", sleep.notificationNe)
    }

    @Test
    fun sleepDurationDefaultsToEightHours() {
        val duration = TimeUtils.sleepDurationMinutes(21 * 60 + 30, 5 * 60 + 30)
        assertEquals(480, duration)
    }

    @Test
    fun nextOccurrenceMillisIsAlwaysInFuture() {
        val now = 1_700_000_000_000L
        val next = TimeUtils.nextOccurrenceMillis(5 * 60 + 30, now)
        assertTrue(next > now)
    }

    @Test
    fun pinHashingIsDeterministicAndSalted() {
        val h1 = SettingsRepository.hashPin("1234", "saltA")
        val h2 = SettingsRepository.hashPin("1234", "saltA")
        val h3 = SettingsRepository.hashPin("1234", "saltB")
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
        assertNotEquals(h1, SettingsRepository.hashPin("4321", "saltA"))
    }
}
