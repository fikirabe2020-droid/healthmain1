package app.recoverylab.domain

import kotlin.math.abs
import kotlin.math.roundToInt

fun fmtDuration(hours: Double): String {
    val total = (hours * 60).roundToInt()
    return "${total / 60}h ${total % 60}m"
}

fun fmtMinutes(min: Int): String = if (min < 60) "${min}m" else "${min / 60}h ${min % 60}m"

fun recoveryLabel(score: Int?): String = when {
    score == null -> "No score yet"
    score >= 80 -> "Well recovered"
    score >= 60 -> "Good recovery"
    score >= 40 -> "Moderate recovery"
    score >= 20 -> "Low recovery"
    else -> "Poor recovery"
}

fun recoveryInsight(day: DayMetrics): String {
    if (day.recovery.score == null) {
        return "Not enough data yet. Sync your watch in Gadgetbridge, then check Settings > Data check."
    }
    val weakest = day.recovery.components.minByOrNull { it.value }
    if (weakest == null || weakest.value >= 75) {
        return "Sleep, heart rate and load all line up. You're ready for a hard session."
    }
    val i = day.input
    return when (weakest.key) {
        Component.SLEEP -> i.sleepHours?.let {
            "Sleep is the main drag: ${fmtDuration(it)} against an ${fmtDuration(app.recoverylab.Config.SLEEP_TARGET_HOURS)} target."
        } ?: "Sleep is holding your recovery back."

        Component.CARDIO -> {
            val d = (i.lowActivityHR ?: 0.0) - (i.baselineLowActivityHR ?: 0.0)
            "Your sleeping heart rate is ${d.roundToInt()} bpm above your baseline. Take it easier today."
        }

        Component.STRESS -> "Stress has been elevated. Build in some downtime today."

        Component.TRAINING -> {
            val pct = day.loadRatio?.let { (it * 100).roundToInt() }
            if (pct != null) "Recent training is $pct% of your 28-day average. Consider a lighter session."
            else "Recent training load is high. Consider a lighter session."
        }

        Component.ACTIVITY -> {
            val pct = if (i.steps != null && i.baselineSteps != null && i.baselineSteps > 0)
                ((i.steps / i.baselineSteps - 1) * 100).roundToInt() else null
            if (pct != null) "You've already moved $pct% more than usual today."
            else "You've moved more than usual today."
        }
    }
}

fun sleepStatus(score: Int?): String = when {
    score == null -> "No data"
    score >= 85 -> "Excellent"
    score >= 70 -> "Good"
    score >= 50 -> "Fair"
    else -> "Poor"
}

fun sleepSentence(n: SleepNight): String {
    val parts = mutableListOf<String>()
    parts += when {
        n.asleepHours >= 7.5 -> "You met your sleep goal."
        n.asleepHours >= 6.5 -> "Your sleep duration was somewhat under your goal."
        else -> "You slept well short of your goal."
    }
    if (n.hasStages) {
        parts += when {
            n.restorativeShare >= 35 -> "Restorative sleep (deep and REM) was healthy."
            n.restorativeShare >= 25 -> "Restorative sleep was a little low."
            else -> "Restorative sleep was low."
        }
        if (n.awakeMin >= 45) parts += "Sleep was broken up by awake stretches."
    }
    return parts.joinToString(" ")
}

fun stressLabel(v: Double?): String = when {
    v == null -> "No data"
    v < 25 -> "Calm"
    v < 50 -> "Balanced"
    v < 70 -> "Elevated"
    else -> "High"
}

fun shiftText(shiftMin: Int?, earlier: String = "Earlier than usual", later: String = "Later than usual"): Pair<String, Int>? {
    if (shiftMin == null) return null
    return when {
        abs(shiftMin) < 20 -> "Usual time" to 0
        shiftMin < 0 -> earlier to -1
        else -> later to 1
    }
}
