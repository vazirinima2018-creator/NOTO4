package com.nimavaziri.noto.domain.planner

import com.nimavaziri.noto.data.local.TaskEntity
import com.nimavaziri.noto.data.preferences.EnergyLevel
import java.time.LocalDate
import java.time.LocalTime

object SmartTaskSuggester {

    enum class TimeWindow {
        MORNING,
        AFTERNOON,
        NIGHT
    }

    fun resolveCurrentTimeWindow(hour: Int = LocalTime.now().hour): TimeWindow {
        return when {
            hour in 5..11 -> TimeWindow.MORNING
            hour in 12..17 -> TimeWindow.AFTERNOON
            else -> TimeWindow.NIGHT
        }
    }

    fun resolveCurrentEnergy(
        morning: EnergyLevel,
        afternoon: EnergyLevel,
        night: EnergyLevel,
        hour: Int = LocalTime.now().hour
    ): EnergyLevel {
        return when (resolveCurrentTimeWindow(hour)) {
            TimeWindow.MORNING -> morning
            TimeWindow.AFTERNOON -> afternoon
            TimeWindow.NIGHT -> night
        }
    }

    fun suggestTasks(
        tasks: List<TaskEntity>,
        currentEnergy: EnergyLevel,
        todayIso: String = LocalDate.now().toString(),
        limit: Int = 3
    ): List<TaskEntity> {
        val openTasks = tasks.filter { !it.isCompleted }
        if (openTasks.isEmpty()) return emptyList()

        return openTasks
            .map { task -> task to computeScore(task, currentEnergy, todayIso) }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    private fun computeScore(task: TaskEntity, energy: EnergyLevel, todayIso: String): Int {
        var score = 0

        // 1. تطابق سطح انرژی با سختی تسک
        val difficulty = task.difficulty.uppercase()
        score += when (energy) {
            EnergyLevel.HIGH -> when (difficulty) {
                "HARD" -> 40
                "MEDIUM" -> 25
                "EASY" -> 10
                else -> 20
            }
            EnergyLevel.MEDIUM -> when (difficulty) {
                "MEDIUM" -> 40
                "EASY" -> 25
                "HARD" -> 15
                else -> 20
            }
            EnergyLevel.LOW -> when (difficulty) {
                "EASY" -> 40
                "MEDIUM" -> 20
                "HARD" -> 5
                else -> 15
            }
        }

        // 2. فوریت موعد انجام
        val dueIso = task.dueDateIso
        if (!dueIso.isNullOrBlank()) {
            when {
                dueIso < todayIso -> score += 40 // کارهای معوقه
                dueIso == todayIso -> score += 35 // کارهای امروز
                else -> score += 10 // کارهای آینده
            }
        } else {
            score += 15 // بدون موعد
        }

        // 3. اولویت تسک
        score += when (task.priority.uppercase()) {
            "HIGH" -> 20
            "MEDIUM" -> 10
            "LOW" -> 0
            else -> 10
        }

        return score
    }
}
