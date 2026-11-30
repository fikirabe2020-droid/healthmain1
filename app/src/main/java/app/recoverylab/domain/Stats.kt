package app.recoverylab.domain

fun clamp(value: Double, min: Double = 0.0, max: Double = 100.0): Double =
    maxOf(min, minOf(max, value))

/** Same behaviour as the JS `median` helper (null when there is nothing finite). */
fun List<Double>.medianOrNull(): Double? {
    val s = filter { it.isFinite() }.sorted()
    if (s.isEmpty()) return null
    val mid = s.size / 2
    return if (s.size % 2 == 1) s[mid] else (s[mid - 1] + s[mid]) / 2
}

/** Linear-interpolated percentile, p in 0..1. */
fun List<Double>.percentile(p: Double): Double? {
    val s = filter { it.isFinite() }.sorted()
    if (s.isEmpty()) return null
    val pos = p * (s.size - 1)
    val lo = pos.toInt()
    val hi = minOf(lo + 1, s.size - 1)
    return s[lo] + (s[hi] - s[lo]) * (pos - lo)
}
