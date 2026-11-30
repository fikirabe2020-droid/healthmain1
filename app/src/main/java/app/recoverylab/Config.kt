package app.recoverylab

/**
 * Every tunable number in the app lives here.
 * The first block is the recovery algorithm exactly as you wrote it;
 * the second block controls how its inputs are derived from Health Connect.
 */
object Config {
    // ---- Recovery algorithm weights (calculateRecovery) ----
    const val W_SLEEP = 0.35
    const val W_CARDIO = 0.25
    const val W_STRESS = 0.20
    const val W_TRAINING = 0.15
    const val W_ACTIVITY = 0.05

    const val SLEEP_TARGET_HOURS = 8.0
    const val CONF_HIGH = 0.95
    const val CONF_MODERATE = 0.70

    // ---- Windows ----
    const val BASELINE_DAYS = 14          // sleep / HR / steps / HRV baselines
    const val LOAD_RECENT_DAYS = 3        // training load: recent average
    const val LOAD_BASELINE_DAYS = 28     // training load: baseline average
    const val FETCH_DAYS = 30             // Health Connect allows 30 days back by default
    const val MIN_BASELINE_POINTS = 3     // minimum days before a baseline is trusted

    // ---- lowActivityHR (median HR while asleep) ----
    const val MIN_SLEEP_HR_SAMPLES = 5
    const val MIN_DAY_HR_SAMPLES = 30
    const val LOW_HR_FALLBACK_FRACTION = 0.20  // no sleep session: median of lowest 20% of the day
    const val DEFAULT_RESTING_HR = 60.0

    // ---- Training load = minutes x (avg session HR / resting HR) ----
    const val FALLBACK_INTENSITY = 1.6    // used when a session has no heart rate data

    // ---- Stress derived from HRV (RMSSD): stress = center + (1 - hrv/baseline) * slope ----
    const val MIN_HRV_BASELINE_SAMPLES = 10
    const val MIN_STRESS_SAMPLES = 3
    const val HRV_STRESS_CENTER = 35.0
    const val HRV_STRESS_SLOPE = 100.0
    const val HIGH_STRESS_THRESHOLD = 60.0

    // ---- UI goals ----
    const val ACTIVE_KCAL_GOAL = 500.0
    const val EXERCISE_MIN_GOAL = 45.0
}
