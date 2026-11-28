package com.edu.standalone

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TaskScheduleTest {
    private val today = LocalDate.of(2026, 11, 25)

    @Test
    fun legacyAndIsoDatesResolveToTheSameDay() {
        assertEquals(today, scheduledDate("2026-11-25T10:30", today))
        assertEquals(today, scheduledDate("25.11.2026 10:30–12:00", today))
        assertEquals(today, scheduledDate("Сегодня, 10:30", today))
        assertEquals(today, scheduledDate("Сегодня", today))
        assertEquals(today.plusDays(1), scheduledDate("Завтра 10:30", today))
        assertEquals(today.plusDays(1), scheduledDate("Завтра, 10:30", today))
    }

    @Test
    fun invalidDatesAndTimeOnlyStayUnscheduled() {
        assertNull(scheduledDate("29.02.2026 10:00", today))
        assertNull(scheduledDate("2026-02-30", today))
        assertNull(scheduledDate("10:30", today))
        assertNull(scheduledDate("Сегодняшняя задача", today))
    }

    @Test
    fun timeRangesSortByTheirStart() {
        assertEquals(LocalTime.of(9, 5), scheduledTime("Сегодня, 9:05–12:00"))
        assertEquals(LocalTime.of(14, 30), scheduledTime("2026-11-25T14:30"))
        assertNull(scheduledTime("25:80"))
    }

    @Test
    fun pickerValuesRoundTripWithoutInventingMissingFields() {
        val value = scheduleValue(today, LocalTime.of(9, 5))
        assertEquals("2026-11-25 09:05", value)
        assertEquals(today, scheduledDate(value, today))
        assertEquals(LocalTime.of(9, 5), scheduledTime(value))
        assertEquals("09:05", scheduleValue(null, LocalTime.of(9, 5)))
        assertEquals("2026-11-25", scheduleValue(today, null))
        assertEquals("", scheduleValue(null, null))
    }
}
