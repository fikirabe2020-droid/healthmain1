package app.recoverylab.domain

import app.recoverylab.Config
import app.recoverylab.data.Bucket
import app.recoverylab.data.RawData
import app.recoverylab.data.SleepSession
import app.recoverylab.data.SleepStage
import app.recoverylab.data.TimeSeries
import app.recoverylab.data.Workout
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt

private class Box<V>(val v: V)

private fun <K, V> HashMap<K, Box<V>>.memo(key: K, f: () -> V): V = getOrPut(key) { Box(f()) }.v

/**
 * Turns raw Health Connect data into the inputs of [RecoveryEngine] for any date,
 * plus the per-day numbers shown in the UI. Everything is computed in memory.
 */
class Analytics(private val raw: RawData, private val zone: ZoneId = ZoneId.systemDefault()) {

    private val hr = TimeSeries(raw.heartRate)
    private val hrv = TimeSeries(raw.hrv)
    private val spo2 = TimeSeries(raw.spo2)
    private val now: Instant = raw.loadedAt
    private val today: LocalDate = now.atZone(zone).toLocalDate()

    private fun LocalDate.t0(): Instant = atStartOfDay(zone).toInstant()
    private fun Instant.ld(): LocalDate = atZone(zone).toLocalDate()
    private fun dayEnd(d: LocalDate): Instant = minOf(d.plusDays(1).t0(), now)
    private fun prior(date: LocalDate, days: Int = Config.BASELINE_DAYS): List<LocalDate> =
        (1..days).map { date.minusDays(it.toLong()) }

    private fun sumByDate(b: List<Bucket>): Map<LocalDate, Double> =
        b.groupBy { it.start.ld() }.mapValues { e -> e.value.sumOf { it.value } }

    private val stepsByDate = sumByDate(raw.steps)
    private val activeByDate = sumByDate(raw.activeKcal)
    private val totalByDate = sumByDate(raw.totalKcal)
    private val stepBucketsByDate = raw.steps.groupBy { it.start.ld() }
    private val workoutsByDate: Map<LocalDate, List<Workout>> = raw.workouts.groupBy { it.start.ld() }

    /** First day we have any data for; baselines never reach back before it. */
    private val dataStart: LocalDate = listOfNotNull(
        raw.heartRate.firstOrNull()?.time,
        raw.hrv.firstOrNull()?.time,
        raw.sleep.minOfOrNull { it.start },
        raw.steps.minOfOrNull { it.start },
        raw.workouts.minOfOrNull { it.start }
    ).minOrNull()?.ld() ?: today

    // ------------------------------------------------------------------ sleep

    private fun asleepSeconds(s: SleepSession): Long =
        if (s.segments.isEmpty()) Duration.between(s.start, s.end).seconds
        else s.segments.filter { it.stage != SleepStage.AWAKE }
            .sumOf { Duration.between(it.start, it.end).seconds }

    private val nightRawMemo = HashMap<LocalDate, Box<SleepNight?>>()

    /** The longest sleep session that ends on [date] (so a night belongs to the morning it ends). */
    private fun nightRaw(date: LocalDate): SleepNight? = nightRawMemo.memo(date) {
        val s = raw.sleep.filter { it.end.ld() == date }.maxByOrNull { asleepSeconds(it) }
            ?: return@memo null
        val segs = s.segments
        fun mins(st: SleepStage): Int =
            segs.filter { it.stage == st }.sumOf { Duration.between(it.start, it.end).toMinutes() }.toInt()
        val total = Duration.between(s.start, s.end).toMinutes().toInt()
        val deep = mins(SleepStage.DEEP)
        val rem = mins(SleepStage.REM)
        val awake = mins(SleepStage.AWAKE)
        val light = if (segs.isEmpty()) total else mins(SleepStage.LIGHT)
        SleepNight(
            start = s.start, end = s.end,
            asleepHours = (light + deep + rem) / 60.0,
            deepMin = deep, remMin = rem, lightMin = light, awakeMin = awake,
            segments = segs, bedtimeShiftMin = null, wakeShiftMin = null
        )
    }

    private fun bedMinutes(i: Instant): Double {
        val t = i.atZone(zone).toLocalTime()
        return ((t.hour * 60 + t.minute - 18 * 60 + 1440) % 1440).toDouble() // minutes after 18:00
    }

    private fun wakeMinutes(i: Instant): Double {
        val t = i.atZone(zone).toLocalTime()
        return (t.hour * 60 + t.minute).toDouble()
    }

    private fun night(date: LocalDate): SleepNight? {
        val n = nightRaw(date) ?: return null
        val prev = prior(date).mapNotNull { nightRaw(it) }
        if (prev.size < Config.MIN_BASELINE_POINTS) return n
        val bedUsual = prev.map { bedMinutes(it.start) }.medianOrNull()
        val wakeUsual = prev.map { wakeMinutes(it.end) }.medianOrNull()
        return n.copy(
            bedtimeShiftMin = bedUsual?.let { (bedMinutes(n.start) - it).roundToInt() },
            wakeShiftMin = wakeUsual?.let { (wakeMinutes(n.end) - it).roundToInt() }
        )
    }

    /** |last night - median of the previous nights|, in hours. */
    private fun sleepDeviation(date: LocalDate, hours: Double): Double? {
        val prev = prior(date).mapNotNull { nightRaw(it)?.asleepHours }
        if (prev.size < Config.MIN_BASELINE_POINTS) return null
        return prev.medianOrNull()?.let { abs(hours - it) }
    }

    // ------------------------------------------------------- heart rate (cardio)

    private val lowMemo = HashMap<LocalDate, Box<Double?>>()

    /** lowActivityHR: median HR during the night's sleep; falls back to the quietest 20% of the day. */
    private fun lowHr(date: LocalDate): Double? = lowMemo.memo(date) {
        val n = nightRaw(date)
        if (n != null) {
            val s = hr.between(n.start, n.end).map { it.value }
            if (s.size >= Config.MIN_SLEEP_HR_SAMPLES) return@memo s.medianOrNull()
        }
        val d = hr.between(date.t0(), dayEnd(date)).map { it.value }.sorted()
        if (d.size < Config.MIN_DAY_HR_SAMPLES) return@memo null
        d.take(maxOf(1, (d.size * Config.LOW_HR_FALLBACK_FRACTION).toInt())).medianOrNull()
    }

    private fun baselineHr(date: LocalDate): Double? {
        val v = prior(date).mapNotNull { lowHr(it) }
        return if (v.size >= Config.MIN_BASELINE_POINTS) v.medianOrNull() else null
    }

    // ------------------------------------------------------- stress (from HRV)

    private fun stressOf(v: Double, base: Double): Double =
        clamp(Config.HRV_STRESS_CENTER + (1 - v / base) * Config.HRV_STRESS_SLOPE)

    private val stressMemo = HashMap<LocalDate, Box<StressDay?>>()

    private fun stress(date: LocalDate): StressDay? = stressMemo.memo(date) {
        val baseVals = hrv.between(date.minusDays(Config.BASELINE_DAYS.toLong()).t0(), date.t0()).map { it.value }
        if (baseVals.size < Config.MIN_HRV_BASELINE_SAMPLES) return@memo null
        val base = baseVals.medianOrNull()?.takeIf { it > 0 } ?: return@memo null
        val vals = hrv.between(date.t0(), dayEnd(date)).map { it.value }
        if (vals.size < Config.MIN_STRESS_SAMPLES) return@memo null
        val st = vals.map { stressOf(it, base) }
        StressDay(
            avg = st.average(),
            highPct = st.count { it > Config.HIGH_STRESS_THRESHOLD } * 100.0 / st.size,
            samples = st.size
        )
    }

    // ----------------------------------------------------------- activity

    private fun baselineSteps(date: LocalDate): Double? {
        val v = prior(date).mapNotNull { stepsByDate[it] }.filter { it > 0 }
        return if (v.size >= Config.MIN_BASELINE_POINTS) v.medianOrNull() else null
    }

    // ----------------------------------------------------------- training

    private fun summarize(w: Workout, restHr: Double): WorkoutSummary {
        val minutes = Duration.between(w.start, w.end).seconds / 60.0
        val samples = hr.between(w.start, w.end).map { it.value }
        val avg = if (samples.size >= 3) samples.average() else null
        val intensity = if (avg != null) avg / restHr else Config.FALLBACK_INTENSITY
        return WorkoutSummary(w, minutes, avg, minutes * intensity)
    }

    private fun dailyLoad(d: LocalDate, restHr: Double): Double =
        workoutsByDate[d].orEmpty().sumOf { summarize(it, restHr).load }

    // ----------------------------------------------------------- one day

    private fun day(date: LocalDate): DayMetrics {
        val n = night(date)
        val low = lowHr(date)
        val base = baselineHr(date)
        val st = stress(date)
        val steps = stepsByDate[date]
        val baseSteps = baselineSteps(date)
        val rest = base ?: low ?: Config.DEFAULT_RESTING_HR

        val window = (0 until Config.LOAD_BASELINE_DAYS)
            .map { date.minusDays(it.toLong()) }
            .filter { !it.isBefore(dataStart) } // newest first
        val loads = window.map { dailyLoad(it, rest) }
        val hasWorkouts = window.any { !workoutsByDate[it].isNullOrEmpty() }
        val recent = if (loads.isEmpty()) null else loads.take(Config.LOAD_RECENT_DAYS).average()
        val baselineLoad = if (loads.isEmpty()) null else loads.average()

        val input = RecoveryInput(
            sleepHours = n?.asleepHours,
            sleepDeviationHours = n?.let { sleepDeviation(date, it.asleepHours) },
            lowActivityHR = low,
            baselineLowActivityHR = base,
            averageStress = st?.avg,
            highStressBurden = st?.highPct,
            recentDailyLoad = if (hasWorkouts) recent else null,
            baselineDailyLoad = if (hasWorkouts) baselineLoad else null,
            steps = steps,
            baselineSteps = baseSteps
        )

        val oxWindowStart = n?.start ?: date.t0()
        val oxWindowEnd = n?.end ?: dayEnd(date)
        val ox = spo2.between(oxWindowStart, oxWindowEnd).map { it.value }.filter { it in 50.0..100.0 }

        val dayWorkouts = workoutsByDate[date].orEmpty()
        return DayMetrics(
            date = date,
            input = input,
            recovery = RecoveryEngine.calculate(input),
            sleep = n,
            lowHr = low,
            baselineHr = base,
            spo2Avg = if (ox.isEmpty()) null else ox.average(),
            spo2Min = ox.minOrNull(),
            stress = st,
            steps = steps?.toLong(),
            baselineSteps = baseSteps,
            activeKcal = activeByDate[date],
            totalKcal = totalByDate[date],
            exerciseMin = dayWorkouts.sumOf { Duration.between(it.start, it.end).seconds / 60.0 },
            dayLoad = loads.firstOrNull() ?: 0.0,
            loadRatio = if (hasWorkouts && recent != null && baselineLoad != null)
                recent / maxOf(1.0, baselineLoad) else null,
            workouts = dayWorkouts,
            hourlySteps = hourlySteps(date)
        )
    }

    private fun hourlySteps(date: LocalDate): List<Double> {
        val out = DoubleArray(24)
        stepBucketsByDate[date].orEmpty().forEach { out[it.start.atZone(zone).hour] += it.value }
        return out.toList()
    }

    fun dashboard(): Dashboard {
        val dates = (Config.FETCH_DAYS - 1 downTo 0).map { today.minusDays(it.toLong()) }
        val history = dates.map { day(it) }
        val rest = baselineHr(today) ?: lowHr(today) ?: Config.DEFAULT_RESTING_HR
        val workouts = raw.workouts.sortedByDescending { it.start }.map { summarize(it, rest) }
        return Dashboard(history, workouts, raw.sources, now)
    }
}
