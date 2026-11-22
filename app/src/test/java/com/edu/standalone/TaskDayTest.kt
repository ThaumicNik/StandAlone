package com.edu.standalone

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskDayTest {
    private val today = LocalDate.of(2026, 11, 20)

    @Test
    fun datesAndUnscheduledTimesRemainDistinct() {
        assertEquals("Сегодня", taskDay("2026-11-20 10:00", today))
        assertEquals("Завтра", taskDay("21.11.2026 14:00", today))
        assertEquals("Сегодня", taskDay("Сегодня, 10:00", today))
        assertEquals("Без даты", taskDay("10:00", today))
        assertEquals("Без даты", taskDay("2026-13-40", today))
        assertEquals("Без даты", taskDay("Время не указано", today))
    }
}
