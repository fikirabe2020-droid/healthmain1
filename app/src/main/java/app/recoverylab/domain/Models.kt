package app.recoverylab.domain

import app.recoverylab.data.SourceInfo
import app.recoverylab.data.StageSegment
import app.recoverylab.data.Workout
import java.time.Instant
import java.time.LocalDate
import kotlin.math.roundToInt

data class SleepNight(
    val start: Instant,
    val end: Instant,
    val asleepHours: Double,
    val deepMin: Int,
    val remMin: Int,
    val lightMin: Int,
    val awakeMin: Int,
    val segments: List<StageSegment>,
    /** Minutes later (+) or earlier (-) than the 14-night median bedtime. */
    val bedtimeShiftMin: Int?,
    val wakeShiftMin: Int?
) {
    val restorativeMin: Int get() = deepMin + remMin
    val asleepMin: Int get() = deepMin + remMin + lightMin
    val restorativeShare: Double get() = if (asleepMin == 0) 0.0 else restorativeMin * 100.0 / asleepMin
    val hasStages: Boolean get() = deepMin + remMin + awakeMin > 0
}

data class StressDay(val avg: Double, val highPct: Double, val samples: Int)

data class WorkoutSummary(
    val workout: Workout,
    val minutes: Double,
    val avgHr: Double?,
    val load: Double
)

data class DayMetrics(
    val date: LocalDate,
    val input: RecoveryInput,
    val recovery: RecoveryResult,
    val sleep: SleepNight?,
    val lowHr: Double?,
    val baselineHr: Double?,
    val spo2Avg: Double?,
    val spo2Min: Double?,
    val stress: StressDay?,
    val steps: Long?,
    val baselineSteps: Double?,
    val activeKcal: Double?,
    val totalKcal: Double?,
    val exerciseMin: Double,
    val dayLoad: Double,
    val loadRatio: Double?,
    val workouts: List<Workout>,
    val hourlySteps: List<Double> = List(24) { 0.0 }
) {
    val sleepScore: Int? get() = recovery.components[Component.SLEEP]?.roundToInt()
}

data class Dashboard(
    val history: List<DayMetrics>,
    val workouts: List<WorkoutSummary>,
    val sources: List<SourceInfo>,
    val loadedAt: Instant
) {
    fun day(date: LocalDate): DayMetrics = history.firstOrNull { it.date == date } ?: history.last()
    fun upTo(date: LocalDate): List<DayMetrics> = history.filter { !it.date.isAfter(date) }
}
