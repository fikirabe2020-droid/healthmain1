package app.recoverylab.data

import java.time.Instant

data class Sample(val time: Instant, val value: Double)

enum class SleepStage { AWAKE, LIGHT, DEEP, REM }

data class StageSegment(val start: Instant, val end: Instant, val stage: SleepStage)

data class SleepSession(val start: Instant, val end: Instant, val segments: List<StageSegment>)

/** A value covering a time span (steps, calories). */
data class Bucket(val start: Instant, val end: Instant, val value: Double)

data class Workout(
    val title: String,
    val type: String,
    val start: Instant,
    val end: Instant,
    val origin: String
)

/** One row of the Settings -> Data check screen. */
data class SourceInfo(
    val label: String,
    val granted: Boolean,
    val recentCount: Int,
    val origins: Set<String>
)

data class RawData(
    val loadedAt: Instant,
    val heartRate: List<Sample>,
    val hrv: List<Sample>,
    val spo2: List<Sample>,
    val sleep: List<SleepSession>,
    val steps: List<Bucket>,
    val activeKcal: List<Bucket>,
    val totalKcal: List<Bucket>,
    val workouts: List<Workout>,
    val sources: List<SourceInfo>
)

/** Time-sorted samples with O(log n) range lookup. */
class TimeSeries(private val items: List<Sample>) {
    private fun lowerBound(t: Instant): Int {
        var lo = 0
        var hi = items.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (items[mid].time < t) lo = mid + 1 else hi = mid
        }
        return lo
    }

    /** Samples with from <= time < to. */
    fun between(from: Instant, to: Instant): List<Sample> =
        if (to <= from) emptyList() else items.subList(lowerBound(from), lowerBound(to))
}
