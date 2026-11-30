package app.recoverylab.domain

import app.recoverylab.Config
import kotlin.math.roundToInt

/** Declaration order matters: it is the iteration order of the weighted sum, same as the JS. */
enum class Component(val label: String, val weight: Double) {
    SLEEP("Sleep", Config.W_SLEEP),
    CARDIO("Heart rate", Config.W_CARDIO),
    STRESS("Stress", Config.W_STRESS),
    TRAINING("Training", Config.W_TRAINING),
    ACTIVITY("Activity", Config.W_ACTIVITY)
}

enum class Confidence(val label: String) {
    HIGH("High confidence"),
    MODERATE("Moderate confidence"),
    LOW("Low confidence"),
    INSUFFICIENT("Not enough data")
}

data class RecoveryInput(
    val sleepHours: Double? = null,
    val sleepDeviationHours: Double? = null,
    val lowActivityHR: Double? = null,
    val baselineLowActivityHR: Double? = null,
    val averageStress: Double? = null,
    val highStressBurden: Double? = null,
    val recentDailyLoad: Double? = null,
    val baselineDailyLoad: Double? = null,
    val steps: Double? = null,
    val baselineSteps: Double? = null
)

data class RecoveryResult(
    val score: Int?,
    val components: Map<Component, Double>,
    val confidence: Confidence,
    val availableWeight: Double
)

/** Line-for-line port of calculateRecovery(data). */
object RecoveryEngine {

    private fun Double?.finite(): Double? = if (this != null && this.isFinite()) this else null

    fun calculate(data: RecoveryInput): RecoveryResult {
        val scores = LinkedHashMap<Component, Double>()

        // 1. SLEEP
        data.sleepHours.finite()?.let { hours ->
            val duration = clamp(hours / Config.SLEEP_TARGET_HOURS * 100)
            val consistency = data.sleepDeviationHours.finite()?.let { clamp(100 - 5 * it) }
            scores[Component.SLEEP] =
                if (consistency == null) duration else 0.8 * duration + 0.2 * consistency
        }

        // 2. CARDIOVASCULAR
        val low = data.lowActivityHR.finite()
        val baseHr = data.baselineLowActivityHR.finite()
        if (low != null && baseHr != null) {
            val delta = low - baseHr
            scores[Component.CARDIO] = clamp(100 - 5 * delta)
        }

        // 3. STRESS (values normalised to 0-100)
        val avgStress = data.averageStress.finite()
        val burden = data.highStressBurden.finite()
        if (avgStress != null && burden != null) {
            val stress = 0.7 * avgStress + 0.3 * burden
            scores[Component.STRESS] = clamp(100 - stress)
        }

        // 4. TRAINING
        val recent = data.recentDailyLoad.finite()
        val baseLoad = data.baselineDailyLoad.finite()
        if (recent != null && baseLoad != null) {
            val ratio = recent / maxOf(1.0, baseLoad)
            val fatigue = clamp(50 + 25 * (ratio - 1))
            scores[Component.TRAINING] = 100 - fatigue
        }

        // 5. ACTIVITY
        val steps = data.steps.finite()
        val baseSteps = data.baselineSteps.finite()
        if (steps != null && baseSteps != null && baseSteps > 0) {
            val ratio = steps / baseSteps
            val excess = maxOf(0.0, ratio - 1)
            scores[Component.ACTIVITY] = clamp(100 - excess * 50)
        }

        // 6. WEIGHTED SCORE WITH MISSING-DATA HANDLING
        var weightedScore = 0.0
        var availableWeight = 0.0
        for (component in Component.values()) {
            val s = scores[component]
            if (s != null && s.isFinite()) {
                weightedScore += s * component.weight
                availableWeight += component.weight
            }
        }

        if (availableWeight == 0.0) {
            return RecoveryResult(null, scores, Confidence.INSUFFICIENT, 0.0)
        }

        val recoveryScore = (weightedScore / availableWeight).roundToInt()

        // 7. DATA CONFIDENCE
        val confidence = when {
            availableWeight >= Config.CONF_HIGH -> Confidence.HIGH
            availableWeight >= Config.CONF_MODERATE -> Confidence.MODERATE
            else -> Confidence.LOW
        }

        return RecoveryResult(recoveryScore, scores, confidence, availableWeight)
    }
}
