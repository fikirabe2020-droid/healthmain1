package app.recoverylab.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import app.recoverylab.domain.DayMetrics
import app.recoverylab.domain.fmtDuration
import app.recoverylab.domain.recoveryInsight
import app.recoverylab.domain.sleepSentence
import app.recoverylab.domain.stressLabel
import kotlin.math.abs
import kotlin.math.roundToInt

/** Everything a metric screen needs to know about one metric. */
enum class Metric(
    val title: String,
    val unit: String,
    val accent: Color,
    val icon: ImageVector,
    val bars: Boolean = false,
    val higherIsBetter: Boolean? = true
) {
    RECOVERY("Recovery", "%", Palette.Green, Icons.Rounded.Bolt),
    SLEEP("Sleep", "", Palette.Sleep, Icons.Rounded.Bedtime),
    HEART_RATE("Heart rate", "bpm", Palette.Heart, Icons.Rounded.Favorite, higherIsBetter = false),
    SPO2("Blood oxygen", "%", Palette.Spo2, Icons.Rounded.Air),
    STRESS("Stress", "/100", Palette.Stress, Icons.Rounded.Psychology, higherIsBetter = false),
    TRAINING("Training load", "x avg", Palette.Training, Icons.Rounded.FitnessCenter, higherIsBetter = null),
    STEPS("Steps", "", Palette.Steps, Icons.Rounded.DirectionsWalk, bars = true),
    CALORIES("Calories burned", "kcal", Palette.Calories, Icons.Rounded.LocalFireDepartment, bars = true, higherIsBetter = null);

    fun value(d: DayMetrics): Double? = when (this) {
        RECOVERY -> d.recovery.score?.toDouble()
        SLEEP -> d.sleep?.asleepHours
        HEART_RATE -> d.lowHr
        SPO2 -> d.spo2Avg
        STRESS -> d.stress?.avg
        TRAINING -> d.loadRatio
        STEPS -> d.steps?.toDouble()
        CALORIES -> d.totalKcal ?: d.activeKcal
    }

    fun format(v: Double): String = when (this) {
        RECOVERY, HEART_RATE, STRESS, SPO2 -> "%.0f".format(v)
        SLEEP -> fmtDuration(v)
        TRAINING -> "%.2f".format(v)
        STEPS, CALORIES -> "%,.0f".format(v)
    }

    /** Axis label format for charts. */
    fun axis(v: Double): String = when (this) {
        SLEEP -> "%.1fh".format(v)
        TRAINING -> "%.1f".format(v)
        STEPS, CALORIES -> if (v >= 1000) "%.1fk".format(v / 1000) else "%.0f".format(v)
        else -> "%.0f".format(v)
    }

    /** What the hero sentence under the big number says. */
    fun insight(d: DayMetrics): String = when (this) {
        RECOVERY -> recoveryInsight(d)
        SLEEP -> d.sleep?.let { sleepSentence(it) } ?: "No sleep recorded for this day."
        HEART_RATE -> {
            val low = d.lowHr
            val base = d.baselineHr
            when {
                low == null -> "No heart rate samples were found for the last sleep."
                base == null -> "Median heart rate while asleep. A 14-day baseline appears after a few nights of data."
                abs(low - base) < 1 -> "Sleeping heart rate is in line with your 14-day baseline of ${base.roundToInt()} bpm."
                low < base -> "Sleeping heart rate was ${(base - low).roundToInt()} bpm below your baseline, a sign of solid recovery."
                else -> "Sleeping heart rate was ${(low - base).roundToInt()} bpm above your baseline. Your body may still be recovering."
            }
        }
        SPO2 -> d.spo2Avg?.let {
            "Overnight blood oxygen averaged ${it.roundToInt()}%, lowest ${d.spo2Min?.roundToInt() ?: it.roundToInt()}%. Readings from a watch are estimates, so look at trends rather than single values."
        } ?: "No blood oxygen readings for this day."
        STRESS -> d.stress?.let {
            "${stressLabel(it.avg)}. Estimated from heart rate variability against your 14-day norm; ${it.highPct.roundToInt()}% of readings were high."
        } ?: "No heart rate variability data, so stress can't be estimated yet."
        TRAINING -> d.loadRatio?.let {
            "Your last 3 days of training are ${(it * 100).roundToInt()}% of your 28-day average load."
        } ?: "No workouts in the last 28 days."
        STEPS -> {
            val s = d.steps
            val b = d.baselineSteps
            if (s == null) "No step data for this day."
            else if (b == null) "Steps counted so far."
            else "${(s / b * 100).roundToInt()}% of your usual daily steps (14-day median ${"%,.0f".format(b)})."
        }
        CALORIES -> {
            val total = d.totalKcal
            val active = d.activeKcal
            when {
                total != null && active != null -> "${"%,.0f".format(active)} kcal active out of ${"%,.0f".format(total)} kcal total."
                total != null -> "Total energy burned, including resting metabolism."
                active != null -> "Active calories burned. Your watch isn't reporting total calories."
                else -> "No calorie data for this day."
            }
        }
    }
}
