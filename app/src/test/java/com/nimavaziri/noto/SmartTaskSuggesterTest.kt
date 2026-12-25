package com.nimavaziri.noto

import com.nimavaziri.noto.data.local.TaskEntity
import com.nimavaziri.noto.data.preferences.EnergyLevel
import com.nimavaziri.noto.domain.planner.SmartTaskSuggester
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartTaskSuggesterTest {

    @Test
    fun timeWindow_resolvesCorrectlyAcross24Hours() {
        assertEquals(SmartTaskSuggester.TimeWindow.MORNING, SmartTaskSuggester.resolveCurrentTimeWindow(5))
        assertEquals(SmartTaskSuggester.TimeWindow.MORNING, SmartTaskSuggester.resolveCurrentTimeWindow(11))
        assertEquals(SmartTaskSuggester.TimeWindow.AFTERNOON, SmartTaskSuggester.resolveCurrentTimeWindow(12))
        assertEquals(SmartTaskSuggester.TimeWindow.AFTERNOON, SmartTaskSuggester.resolveCurrentTimeWindow(17))
        assertEquals(SmartTaskSuggester.TimeWindow.NIGHT, SmartTaskSuggester.resolveCurrentTimeWindow(18))
        assertEquals(SmartTaskSuggester.TimeWindow.NIGHT, SmartTaskSuggester.resolveCurrentTimeWindow(23))
        assertEquals(SmartTaskSuggester.TimeWindow.NIGHT, SmartTaskSuggester.resolveCurrentTimeWindow(2))
    }

    @Test
    fun lowEnergy_prioritizesEasyTasksOverHardTasks() {
        val easyTask = TaskEntity(
            id = 1,
            title = "پاسخ به پیام",
            normalizedTitle = "پاسخ به پیام",
            difficulty = "EASY",
            priority = "MEDIUM",
            createdAt = 0L,
            updatedAt = 0L
        )
        val hardTask = TaskEntity(
            id = 2,
            title = "حل مسئله پیچیده",
            normalizedTitle = "حل مسئله پیچیده",
            difficulty = "HARD",
            priority = "MEDIUM",
            createdAt = 0L,
            updatedAt = 0L
        )

        val suggestions = SmartTaskSuggester.suggestTasks(
            tasks = listOf(hardTask, easyTask),
            currentEnergy = EnergyLevel.LOW,
            todayIso = "2026-12-11"
        )

        assertEquals(1L, suggestions.first().id)
    }

    @Test
    fun highEnergy_prioritizesHardTasksOverEasyTasks() {
        val easyTask = TaskEntity(
            id = 1,
            title = "مرتب‌سازی میز",
            normalizedTitle = "مرتب‌سازی میز",
            difficulty = "EASY",
            priority = "MEDIUM",
            createdAt = 0L,
            updatedAt = 0L
        )
        val hardTask = TaskEntity(
            id = 2,
            title = "طراحی معماری سیستم",
            normalizedTitle = "طراحی معماری سیستم",
            difficulty = "HARD",
            priority = "MEDIUM",
            createdAt = 0L,
            updatedAt = 0L
        )

        val suggestions = SmartTaskSuggester.suggestTasks(
            tasks = listOf(easyTask, hardTask),
            currentEnergy = EnergyLevel.HIGH,
            todayIso = "2026-12-11"
        )

        assertEquals(2L, suggestions.first().id)
    }

    @Test
    fun completedTasks_areNeverSuggested() {
        val completedTask = TaskEntity(
            id = 1,
            title = "کار تمام‌شده",
            normalizedTitle = "کار تمام‌شده",
            isCompleted = true,
            difficulty = "EASY",
            createdAt = 0L,
            updatedAt = 0L
        )
        val openTask = TaskEntity(
            id = 2,
            title = "کار باز",
            normalizedTitle = "کار باز",
            isCompleted = false,
            difficulty = "EASY",
            createdAt = 0L,
            updatedAt = 0L
        )

        val suggestions = SmartTaskSuggester.suggestTasks(
            tasks = listOf(completedTask, openTask),
            currentEnergy = EnergyLevel.MEDIUM,
            todayIso = "2026-12-11"
        )

        assertEquals(1, suggestions.size)
        assertEquals(2L, suggestions.first().id)
    }
}
