package app.recoverylab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.recoverylab.Config
import app.recoverylab.domain.Component
import app.recoverylab.domain.Dashboard
import app.recoverylab.domain.DayMetrics
import app.recoverylab.domain.fmtDuration
import app.recoverylab.domain.fmtMinutes
import app.recoverylab.domain.percentile
import app.recoverylab.domain.recoveryInsight
import app.recoverylab.domain.recoveryLabel
import app.recoverylab.domain.shiftText
import app.recoverylab.domain.sleepSentence
import app.recoverylab.domain.sleepStatus
import app.recoverylab.domain.stressLabel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

private val DATE_LONG = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault())
private val DATE_SHORT = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
private val WEEKDAY = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
private val CLOCK = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
private val CLOCK_12 = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())

/** Scrolling screen with a tinted gradient backdrop that scrolls away with the content. */
@Composable
private fun ScreenColumn(backdrop: Color, strength: Float = 1f, content: @Composable ColumnScope.() -> Unit) {
    val top = lerp(backdrop, Color.Black, 0.42f)
    Column(
        Modifier.fillMaxSize().background(Palette.Bg).verticalScroll(rememberScrollState())
            .drawBehind {
                val h = 600.dp.toPx()
                drawRect(
                    Brush.verticalGradient(
                        listOf(top.copy(alpha = 0.95f * strength), top.copy(alpha = 0.40f * strength), Color.Transparent),
                        startY = 0f, endY = h
                    ),
                    size = Size(size.width, h)
                )
            }
            .statusBarsPadding().padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 140.dp),
        content = content
    )
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Txt(text, 20.sp, FontWeight.SemiBold, modifier = modifier.padding(top = 26.dp, bottom = 12.dp))
}

@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))
}

// ===================================================================== TODAY

@Composable
fun TodayScreen(
    dash: Dashboard,
    date: LocalDate,
    onCalendar: () -> Unit,
    onMetric: (Metric) -> Unit,
    onSleep: () -> Unit
) {
    val day = dash.day(date)
    val hist = dash.upTo(date)
    val score = day.recovery.score
    val isToday = date == LocalDate.now()
    fun spark(m: Metric) = hist.map { m.value(it) }

    ScreenColumn(scoreColor(score), strength = if (score == null) 0.25f else 0.55f) {
        ScreenHeader(
            title = if (isToday) "Today" else date.format(WEEKDAY),
            subtitle = if (isToday) date.format(DATE_LONG) else date.format(DATE_SHORT),
            trailing = { CircleButton(Icons.Rounded.CalendarMonth, onCalendar, "Pick a date") }
        )
        Spacer(Modifier.height(4.dp))
        RecoveryArc(score, recoveryLabel(score), Modifier.clickable { onMetric(Metric.RECOVERY) })
        Spacer(Modifier.height(4.dp))
        ComponentFlags(day)
        Spacer(Modifier.height(14.dp))
        Txt(
            recoveryInsight(day), 15.sp, color = Palette.Muted, align = TextAlign.Center, lineHeight = 21.sp,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        )
        Spacer(Modifier.height(10.dp))
        ConfidenceRow(day)

        SectionTitle("Today's metrics")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard(
                "Sleep", day.sleep?.let { fmtDuration(it.asleepHours) } ?: "--", null,
                day.sleepScore?.let { "$it pts" } ?: "No data",
                Metric.SLEEP.icon, Metric.SLEEP.accent, spark(Metric.SLEEP), Modifier.weight(1f), onSleep
            )
            MetricCard(
                "Heart rate", day.lowHr?.let { "%.0f".format(it) } ?: "--", "bpm", "while sleeping",
                Metric.HEART_RATE.icon, Metric.HEART_RATE.accent, spark(Metric.HEART_RATE), Modifier.weight(1f)
            ) { onMetric(Metric.HEART_RATE) }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard(
                "Stress", day.stress?.let { stressLabel(it.avg) } ?: "--", null,
                day.stress?.let { "${it.avg.roundToInt()} of 100" } ?: "No HRV data",
                Metric.STRESS.icon, Metric.STRESS.accent, spark(Metric.STRESS), Modifier.weight(1f)
            ) { onMetric(Metric.STRESS) }
            MetricCard(
                "Training load", day.loadRatio?.let { "%.2f".format(it) } ?: "--", null,
                if (day.loadRatio != null) "3-day vs 28-day" else "No workouts",
                Metric.TRAINING.icon, Metric.TRAINING.accent, spark(Metric.TRAINING), Modifier.weight(1f)
            ) { onMetric(Metric.TRAINING) }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard(
                "Blood oxygen", day.spo2Avg?.let { "%.0f".format(it) } ?: "--", "%",
                day.spo2Min?.let { "low ${it.roundToInt()}%" } ?: "No data",
                Metric.SPO2.icon, Metric.SPO2.accent, spark(Metric.SPO2), Modifier.weight(1f)
            ) { onMetric(Metric.SPO2) }
            MetricCard(
                "Active energy", (day.activeKcal ?: day.totalKcal)?.let { "%,.0f".format(it) } ?: "--", "kcal",
                if (day.activeKcal != null && day.totalKcal != null) "${"%,.0f".format(day.totalKcal)} total" else null,
                Metric.CALORIES.icon, Metric.CALORIES.accent, spark(Metric.CALORIES), Modifier.weight(1f)
            ) { onMetric(Metric.CALORIES) }
        }

        // ---- Activity overview (summary reference)
        SectionTitle("Activity")
        val active = day.activeKcal ?: 0.0
        AppCard(Modifier.fillMaxWidth(), onClick = { onMetric(Metric.CALORIES) }, tint = Palette.Calories) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.MonitorHeart, null, tint = Palette.Text, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Txt("Activity overview", 17.sp, FontWeight.SemiBold)
                }
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ActivityRings(
                        outer = (day.exerciseMin / Config.EXERCISE_MIN_GOAL).toFloat(),
                        inner = (active / Config.ACTIVE_KCAL_GOAL).toFloat(),
                        outerColor = Palette.Spo2, innerColor = Palette.Calories
                    )
                    Spacer(Modifier.width(26.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(width = 3.dp, height = 12.dp).background(Palette.Calories, CircleShape))
                                Spacer(Modifier.width(6.dp))
                                Txt("Calories burned", 12.sp, color = Palette.Muted)
                            }
                            RichNumber(
                                (day.totalKcal ?: day.activeKcal)?.let { "%,.0f kcal".format(it) } ?: "--",
                                26.sp, 15.sp, color = Palette.Calories, smallColor = Palette.Calories
                            )
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(width = 3.dp, height = 12.dp).background(Palette.Spo2, CircleShape))
                                Spacer(Modifier.width(6.dp))
                                Txt("Active minutes", 12.sp, color = Palette.Muted)
                            }
                            RichNumber("${day.exerciseMin.roundToInt()} min", 26.sp, 15.sp, color = Palette.Spo2, smallColor = Palette.Spo2)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppCard(Modifier.weight(1f), onClick = { onMetric(Metric.STEPS) }, tint = Palette.Steps, padding = 14.dp) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.DirectionsWalk, null, tint = Palette.Text, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Txt("Steps", 16.sp, FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(12.dp))
                    Txt("Today", 12.sp, color = Palette.Muted)
                    Txt(day.steps?.let { "%,d".format(it) } ?: "--", 28.sp, FontWeight.SemiBold, color = Palette.Steps, spacing = (-0.5).sp)
                    Spacer(Modifier.height(8.dp))
                    MiniBars(day.hourlySteps, Palette.Steps, labels = listOf("12 AM", "12 PM", "11 PM"), barWidth = 2.dp)
                }
            }
            AppCard(Modifier.weight(1f), onClick = { onMetric(Metric.TRAINING) }, tint = Palette.Training, padding = 14.dp) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.FitnessCenter, null, tint = Palette.Text, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Txt("Exercise", 16.sp, FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(12.dp))
                    Txt("Today", 12.sp, color = Palette.Muted)
                    Txt("${day.exerciseMin.roundToInt()} min", 28.sp, FontWeight.SemiBold, color = Palette.Training, spacing = (-0.5).sp)
                    Spacer(Modifier.height(8.dp))
                    val last7 = hist.takeLast(7)
                    MiniBars(
                        last7.map { it.exerciseMin }, Palette.Training,
                        labels = listOf(last7.first().date.format(WEEKDAY), last7.last().date.format(WEEKDAY)),
                        barWidth = 7.dp
                    )
                }
            }
        }

        // ---- Trends with low/high bars (summary reference)
        SectionTitle("Trends")
        val hrVals = hist.mapNotNull { it.lowHr }
        val hrLo = hrVals.minOrNull() ?: 40.0
        val hrHi = (hrVals.maxOrNull() ?: 100.0).coerceAtLeast(hrLo + 10)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RangeCard(
                "Heart rate", Icons.Rounded.Favorite, Palette.Heart,
                day.lowHr?.let { "%.0f".format(it) } ?: "--", "bpm",
                day.lowHr?.let { ((it - hrLo) / (hrHi - hrLo)).toFloat() } ?: 0.2f,
                "%.0f".format(hrLo), "%.0f".format(hrHi), Modifier.weight(1f)
            ) { onMetric(Metric.HEART_RATE) }
            RangeCard(
                "Recovery", Icons.Rounded.MonitorHeart, Palette.Green,
                score?.toString() ?: "--", "%", (score ?: 0) / 100f,
                "0", "100", Modifier.weight(1f)
            ) { onMetric(Metric.RECOVERY) }
        }
    }
}

/** Four-flag row under the arc: one chip per recovery component, coloured by its score. */
@Composable
private fun ComponentFlags(day: DayMetrics) {
    fun iconOf(c: Component): ImageVector = when (c) {
        Component.SLEEP -> Icons.Rounded.Bedtime
        Component.CARDIO -> Icons.Rounded.Favorite
        Component.STRESS -> Icons.Rounded.Psychology
        Component.TRAINING -> Icons.Rounded.FitnessCenter
        Component.ACTIVITY -> Icons.Rounded.DirectionsWalk
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
        Component.values().forEach { c ->
            val s = day.recovery.components[c]
            val color = when {
                s == null -> Palette.Muted
                s >= 70 -> Palette.Green
                s >= 40 -> Palette.Amber
                else -> Palette.Red
            }
            val shape = RoundedCornerShape(12.dp)
            Box(
                Modifier.size(38.dp).clip(shape).background(color.copy(alpha = 0.16f)).border(1.dp, color.copy(alpha = 0.5f), shape),
                contentAlignment = Alignment.Center
            ) { Icon(iconOf(c), c.label, tint = color, modifier = Modifier.size(19.dp)) }
        }
    }
}

@Composable
private fun ConfidenceRow(day: DayMetrics) {
    val missing = Component.values().filter { it !in day.recovery.components }
    val text = buildString {
        append(day.recovery.confidence.label)
        if (missing.isNotEmpty() && day.recovery.score != null) {
            append(" - no ")
            append(missing.joinToString(", ") { it.label.lowercase() })
            append(" data")
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(scoreColor(day.recovery.score), CircleShape))
        Spacer(Modifier.width(8.dp))
        Txt(text, 13.sp, color = Palette.Muted)
    }
}

// ===================================================================== SLEEP

@Composable
fun SleepScreen(dash: Dashboard, date: LocalDate, onBack: () -> Unit) {
    val day = dash.day(date)
    val n = day.sleep
    val accent = Palette.Sleep
    val zone = ZoneId.systemDefault()

    ScreenColumn(accent) {
        DetailHeader(accent, Icons.Rounded.Bedtime, "Sleep", onBack)
        Spacer(Modifier.height(18.dp))

        if (n == null) {
            Txt("No sleep recorded", 40.sp, FontWeight.Bold, spacing = (-1).sp)
            Txt(date.format(DATE_LONG), 14.sp, color = Palette.Muted)
            Spacer(Modifier.height(12.dp))
            Txt(
                "Nothing ended on this date. Sync the watch in Gadgetbridge, then open Settings > Data check to confirm sleep is arriving in Health Connect.",
                16.sp, lineHeight = 22.sp
            )
        } else {
            Txt(sleepStatus(day.sleepScore), 56.sp, FontWeight.Bold, spacing = (-1.5).sp)
            Txt(date.format(DATE_LONG), 14.sp, color = Palette.Muted)
            Spacer(Modifier.height(12.dp))
            Txt(sleepSentence(n), 16.sp, lineHeight = 23.sp)

            Spacer(Modifier.height(24.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                RestRing(day.sleepScore, (n.restorativeShare / 100.0).toFloat())
            }

            Spacer(Modifier.height(24.dp))
            Txt("Quick recap", 18.sp, FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RecapItem(Icons.Rounded.Bedtime, "Time asleep", fmtDuration(n.asleepHours), Modifier.weight(1f))
                Box(Modifier.size(width = 1.dp, height = 40.dp).background(Color.White.copy(alpha = 0.12f)))
                Spacer(Modifier.width(16.dp))
                RecapItem(
                    Icons.Rounded.PieChart, "Sleep core",
                    if (n.hasStages) "${n.restorativeShare.roundToInt()}%" else "--", Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(24.dp))
            Divider()
            Spacer(Modifier.height(20.dp))

            val goal = Config.SLEEP_TARGET_HOURS
            val (durTag, durTone) = when {
                n.asleepHours >= goal - 0.5 -> "On target" to Tone.Good
                n.asleepHours >= goal - 1.5 -> "Near normal" to Tone.Good
                else -> "Well under" to Tone.Warn
            }
            val (restTag, restTone) = when {
                !n.hasStages -> null to Tone.Neutral
                n.restorativeShare >= 35 -> "Normal" to Tone.Good
                n.restorativeShare >= 25 -> "Slightly low" to Tone.Warn
                else -> "Low" to Tone.Warn
            }
            val bed = shiftText(n.bedtimeShiftMin)
            val wake = shiftText(n.wakeShiftMin)

            Row(Modifier.fillMaxWidth()) {
                StatTile("Sleep duration", fmtDuration(n.asleepHours), Modifier.weight(1f), tag = durTag, tone = durTone)
                StatTile(
                    "Restorative sleep", if (n.hasStages) fmtMinutes(n.restorativeMin) else "--",
                    Modifier.weight(1f), tag = restTag, tone = restTone
                )
            }
            Spacer(Modifier.height(22.dp))
            Row(Modifier.fillMaxWidth()) {
                StatTile(
                    "Fell asleep at", n.start.atZone(zone).format(CLOCK), Modifier.weight(1f),
                    tag = bed?.first, tone = if (bed?.second == 0) Tone.Good else Tone.Neutral,
                    tagIcon = if (bed?.second == 1) Icons.Rounded.ArrowUpward else Icons.Rounded.Check
                )
                StatTile(
                    "Woke up at", n.end.atZone(zone).format(CLOCK), Modifier.weight(1f),
                    tag = wake?.first, tone = if (wake?.second == 0) Tone.Good else Tone.Neutral,
                    tagIcon = if (wake?.second == 1) Icons.Rounded.ArrowUpward else Icons.Rounded.Check
                )
            }

            Spacer(Modifier.height(20.dp))
            Divider()
            SectionTitle("Sleep stages")
            if (n.hasStages && n.segments.isNotEmpty()) {
                StageTimeline(n.segments)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Txt(n.start.atZone(zone).format(CLOCK), 12.sp, color = Palette.Muted)
                    Txt(n.end.atZone(zone).format(CLOCK), 12.sp, color = Palette.Muted)
                }
                Spacer(Modifier.height(16.dp))
                AppCard(Modifier.fillMaxWidth(), padding = 16.dp) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StageLegend("Awake", n.awakeMin, Palette.StageAwake)
                        StageLegend("REM", n.remMin, Palette.StageRem)
                        StageLegend("Light", n.lightMin, Palette.StageLight)
                        StageLegend("Deep", n.deepMin, Palette.StageDeep)
                    }
                }
            } else {
                Txt("Your watch sent total sleep time but no stage detail.", 14.sp, color = Palette.Muted)
            }
        }

        SectionTitle("Sleep log")
        val nights = dash.upTo(date).filter { it.sleep != null }.takeLast(7).reversed()
        if (nights.isEmpty()) Txt("No nights recorded yet.", 14.sp, color = Palette.Muted)
        nights.forEachIndexed { i, d ->
            val s = d.sleep!!
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Txt("Last sleep (${d.date.format(WEEKDAY)})", 16.sp, FontWeight.SemiBold)
                    Txt(
                        "${s.start.atZone(zone).format(CLOCK_12).lowercase()} - ${s.end.atZone(zone).format(CLOCK_12).lowercase()}",
                        13.sp, color = Palette.Muted
                    )
                }
                Txt(
                    "${fmtDuration(s.asleepHours)}  •  ${if (s.hasStages) "${s.restorativeShare.roundToInt()}%" else "${d.sleepScore ?: "--"} pts"}",
                    15.sp, color = Palette.Muted
                )
            }
            if (i < nights.lastIndex) Divider()
        }
    }
}

@Composable
private fun RecapItem(icon: ImageVector, label: String, value: String, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(46.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = Palette.Text, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.width(12.dp))
        Column {
            Txt(label, 13.sp, color = Palette.Muted)
            Txt(value, 20.sp, FontWeight.SemiBold)
        }
    }
}

@Composable
private fun StageLegend(label: String, minutes: Int, color: Color) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(color, CircleShape))
            Spacer(Modifier.width(6.dp))
            Txt(label, 12.sp, color = Palette.Muted)
        }
        Txt(fmtMinutes(minutes), 16.sp, FontWeight.SemiBold)
    }
}

// ===================================================================== METRIC DETAIL

@Composable
private fun RoundNav(icon: ImageVector, enabled: Boolean, onClick: () -> Unit, accent: Color) {
    Box(
        Modifier.size(42.dp).clip(CircleShape)
            .background(accent.copy(alpha = if (enabled) 0.22f else 0.07f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = Palette.Text.copy(alpha = if (enabled) 1f else 0.3f), modifier = Modifier.size(24.dp)) }
}

@Composable
fun MetricDetailScreen(metric: Metric, dash: Dashboard, date: LocalDate, onBack: () -> Unit) {
    val ranges = listOf(7, 14, 30)
    var rangeIdx by rememberSaveable { mutableStateOf(0) }
    var offset by rememberSaveable { mutableStateOf(0) }
    val range = ranges[rangeIdx]
    val accent = metric.accent

    val all = dash.upTo(date)
    val end = (all.size - offset * range).coerceAtLeast(1)
    val start = (end - range).coerceAtLeast(0)
    val window = all.subList(start, end)
    val prevWindow = all.subList((start - range).coerceAtLeast(0), start)
    val values = window.map { metric.value(it) }
    val labels = window.map { it.date.format(DATE_SHORT) }
    val nums = values.filterNotNull()
    val day = window.last()
    val heroValue = metric.value(day)
    val canBack = start >= 1

    fun toneFor(ch: Double?): Tone {
        if (ch == null || metric.higherIsBetter == null || abs(ch) < 1.5) return Tone.Neutral
        return if ((ch > 0) == metric.higherIsBetter) Tone.Good else Tone.Warn
    }

    // Period averages (the coloured bars over the line, like the heart-rate reference)
    val k = when (range) { 7 -> 3; 14 -> 4; else -> 6 }
    val per = ceil(window.size / k.toDouble()).toInt().coerceAtLeast(1)
    val rawPeriods = if (metric.bars || nums.size < 3) emptyList() else
        (0 until window.size step per).mapNotNull { s ->
            val e = minOf(s + per, window.size) - 1
            val vs = values.subList(s, e + 1).filterNotNull()
            if (vs.isEmpty()) null else Triple(s, e, vs.average())
        }
    val periods = rawPeriods.mapIndexed { idx, (a, b, avg) ->
        val prev = rawPeriods.getOrNull(idx - 1)?.third
        val ch = if (prev != null && prev != 0.0) (avg / prev - 1) * 100 else null
        PeriodStat(a, b, avg, ch, toneFor(ch))
    }

    ScreenColumn(accent) {
        DetailHeader(accent, metric.icon, metric.title, onBack)
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Txt(heroValue?.let { metric.format(it) } ?: "--", 68.sp, FontWeight.SemiBold, spacing = (-2).sp)
            if (metric.unit.isNotEmpty() && heroValue != null) {
                Txt(metric.unit, 22.sp, color = Palette.Muted, modifier = Modifier.padding(start = 6.dp, bottom = 12.dp))
            }
        }
        Txt(day.date.format(DATE_LONG), 14.sp, color = Palette.Muted)
        Spacer(Modifier.height(12.dp))
        Txt(metric.insight(day), 16.sp, lineHeight = 23.sp)
        Spacer(Modifier.height(18.dp))
        Divider()
        Spacer(Modifier.height(16.dp))

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            RoundNav(Icons.Rounded.ChevronLeft, canBack, { offset++ }, accent)
            Txt(
                "${window.first().date.format(DATE_SHORT)} - ${window.last().date.format(DATE_SHORT)}",
                16.sp, FontWeight.Medium
            )
            RoundNav(Icons.Rounded.ChevronRight, offset > 0, { offset-- }, accent)
            Row(
                Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.10f))
                    .clickable { rangeIdx = (rangeIdx + 1) % ranges.size; offset = 0 }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Txt("${range}D", 15.sp, FontWeight.SemiBold)
                Icon(Icons.Rounded.UnfoldMore, null, tint = Palette.Text, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(14.dp))

        if (nums.isEmpty()) {
            Txt("No data in this period.", 14.sp, color = Palette.Muted, modifier = Modifier.padding(vertical = 40.dp))
        } else {
            val band = if (!metric.bars && nums.size >= 5) {
                val lo = nums.percentile(0.25)
                val hi = nums.percentile(0.75)
                if (lo != null && hi != null && hi > lo) lo..hi else null
            } else null
            TrendChart(
                values = values, labels = labels, accent = accent, bars = metric.bars,
                band = band, average = if (metric.bars) nums.average() else null,
                valueFormat = { metric.axis(it) }, periods = periods, mutedLine = periods.isNotEmpty()
            )
        }

        if (nums.isNotEmpty()) {
            SectionTitle("$range-day overview")
            val avg = nums.average()
            val prev = prevWindow.mapNotNull { metric.value(it) }
            val change = if (prev.size >= 3 && prev.average() != 0.0) (avg / prev.average() - 1) * 100 else null
            val hiDay = window.filter { metric.value(it) != null }.maxByOrNull { metric.value(it)!! }
            val loDay = window.filter { metric.value(it) != null }.minByOrNull { metric.value(it)!! }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OverviewTile(
                    "Average", metric.format(avg), metric.unit, Modifier.weight(1f), accent,
                    change?.let { "${if (it >= 0) "+" else ""}${it.roundToInt()}% vs before" }
                )
                OverviewTile("Highest", metric.format(nums.max()), metric.unit, Modifier.weight(1f), accent, hiDay?.date?.format(DATE_SHORT))
                OverviewTile("Lowest", metric.format(nums.min()), metric.unit, Modifier.weight(1f), accent, loDay?.date?.format(DATE_SHORT))
            }
        }

        if (metric == Metric.RECOVERY) {
            SectionTitle("What drives your score")
            AppCard(Modifier.fillMaxWidth(), tint = accent) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Component.values().forEach { c ->
                        val s = day.recovery.components[c]
                        Column {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Txt("${c.label}  -  ${(c.weight * 100).roundToInt()}% weight", 14.sp)
                                Txt(
                                    s?.roundToInt()?.toString() ?: "No data", 14.sp, FontWeight.SemiBold,
                                    color = if (s == null) Palette.Muted else scoreColor(s.roundToInt())
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            ProgressBar(((s ?: 0.0) / 100).toFloat(), if (s == null) Palette.Muted else scoreColor(s.roundToInt()))
                        }
                    }
                    Txt(
                        "Missing components are skipped and the remaining weights are rescaled. ${day.recovery.confidence.label}.",
                        12.sp, color = Palette.Muted
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewTile(label: String, value: String, unit: String, modifier: Modifier, accent: Color, note: String? = null) {
    AppCard(modifier.height(118.dp), padding = 12.dp, tint = accent, corner = 22.dp) {
        Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
            Txt(label, 13.sp, color = Palette.Muted)
            Column {
                Txt(value, 20.sp, FontWeight.SemiBold, maxLines = 1)
                if (unit.isNotEmpty()) Txt(unit, 12.sp, color = Palette.Muted, maxLines = 1)
                if (note != null) Txt(note, 11.sp, color = Palette.Muted, maxLines = 1)
            }
        }
    }
}

// ===================================================================== PROGRESS

@Composable
fun ProgressScreen(dash: Dashboard, date: LocalDate) {
    var sel by rememberSaveable { mutableStateOf(0) }
    val spans = listOf(7, 14, 30)
    val span = spans[sel]
    val all = dash.upTo(date)
    val window = all.takeLast(span)
    val prevWindow = all.dropLast(window.size).takeLast(span)
    val labels = window.map { if (span > 7) it.date.format(DATE_SHORT) else it.date.format(WEEKDAY) }
    val rec = window.map { it.recovery.score?.toDouble() }
    val sleep = window.map { it.sleep?.asleepHours }
    val recNums = rec.filterNotNull()
    val sleepNums = sleep.filterNotNull()
    val lime = Palette.Steps

    fun delta(cur: List<Double>, prev: List<Double>): Double? =
        if (cur.isNotEmpty() && prev.size >= 3 && prev.average() != 0.0) (cur.average() / prev.average() - 1) * 100 else null

    var streak = 0
    for (d in all.reversed()) { if ((d.recovery.score ?: -1) >= 60) streak++ else break }
    val bestIdx = rec.withIndex().filter { it.value != null }.maxByOrNull { it.value!! }?.index
    val best = bestIdx?.let { window[it] }
    val vs = if (span == 7) "vs last week" else "vs before"

    ScreenColumn(lime, strength = 0.28f) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Txt("Your progress", 32.sp, FontWeight.SemiBold, spacing = (-0.8).sp)
                Txt("Small steps, big changes.", 14.sp, color = Palette.Muted)
            }
            Row(
                Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.LocalFireDepartment, null, tint = Palette.Training, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Txt("$streak", 15.sp, FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(18.dp))
        Segmented(listOf("Week", "2 weeks", "Month"), sel, lime, { sel = it })
        Spacer(Modifier.height(14.dp))

        AppCard(Modifier.fillMaxWidth(), padding = 16.dp, tint = lime) {
            Column {
                Row(Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Txt("Recovery score", 15.sp, color = Palette.Muted)
                        Row(verticalAlignment = Alignment.Bottom) {
                            Txt(if (recNums.isEmpty()) "--" else "%.0f".format(recNums.average()), 34.sp, FontWeight.SemiBold)
                            Txt("avg", 14.sp, color = Palette.Muted, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
                        }
                    }
                    DeltaChip(delta(recNums, prevWindow.mapNotNull { it.recovery.score?.toDouble() }), true, vs)
                }
                Spacer(Modifier.height(8.dp))
                TrendChart(rec, labels, lime, bars = true, average = recNums.takeIf { it.isNotEmpty() }?.average(), highlightIndex = bestIdx)
            }
        }
        Spacer(Modifier.height(12.dp))
        AppCard(Modifier.fillMaxWidth(), padding = 16.dp, tint = Palette.Sleep) {
            Column {
                Row(Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Txt("Sleep trend", 15.sp, color = Palette.Muted)
                        if (sleepNums.isEmpty()) Txt("--", 34.sp, FontWeight.SemiBold)
                        else RichNumber(fmtDuration(sleepNums.average()), 34.sp, 17.sp)
                    }
                    DeltaChip(delta(sleepNums, prevWindow.mapNotNull { it.sleep?.asleepHours }), true, vs)
                }
                Spacer(Modifier.height(8.dp))
                TrendChart(sleep, labels, Palette.Sleep, bars = false, valueFormat = { "%.1fh".format(it) })
            }
        }
        Spacer(Modifier.height(12.dp))

        val goalFrac = ((all.last().sleep?.asleepHours ?: 0.0) / Config.SLEEP_TARGET_HOURS).toFloat()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppCard(Modifier.weight(1f).height(128.dp), glow = Palette.Training, padding = 14.dp) {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Txt("Streak", 15.sp, color = Palette.Muted)
                        Row(verticalAlignment = Alignment.Bottom) {
                            Txt("$streak", 36.sp, FontWeight.SemiBold)
                            Txt(if (streak == 1) "day" else "days", 14.sp, color = Palette.Muted, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
                        }
                        Txt("Recovery 60+", 12.sp, color = Palette.Muted)
                    }
                    FlameRing((streak / 7f).coerceAtMost(1f))
                }
            }
            AppCard(Modifier.weight(1f).height(128.dp), padding = 14.dp) {
                Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                    Txt("Sleep goal", 15.sp, color = Palette.Muted)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Txt("${(goalFrac * 100).roundToInt()}", 32.sp, FontWeight.SemiBold)
                        Txt("% of ${Config.SLEEP_TARGET_HOURS.roundToInt()}h", 13.sp, color = Palette.Muted, modifier = Modifier.padding(start = 3.dp, bottom = 5.dp))
                    }
                    ProgressBar(goalFrac, lime)
                    Txt(if (goalFrac >= 0.9f) "On track!" else "Catch up tonight", 12.sp, color = lime)
                }
            }
        }

        SectionTitle("Insights")
        val stageTotals = window.mapNotNull { it.sleep }.filter { it.hasStages }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppCard(Modifier.weight(1f).height(138.dp), padding = 12.dp, corner = 22.dp) {
                Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                    Txt("Avg. recovery", 13.sp, color = Palette.Muted)
                    Txt(if (recNums.isEmpty()) "--" else "%.0f%%".format(recNums.average()), 24.sp, FontWeight.SemiBold)
                    val d = delta(recNums, prevWindow.mapNotNull { it.recovery.score?.toDouble() })
                    Txt(d?.let { "${if (it >= 0) "+" else ""}${it.roundToInt()}% $vs" } ?: "Not enough history", 11.sp, color = lime)
                }
            }
            AppCard(Modifier.weight(1.25f).height(138.dp), padding = 12.dp, corner = 22.dp) {
                Column(Modifier.fillMaxSize()) {
                    Txt("Sleep balance", 13.sp, color = Palette.Muted)
                    Spacer(Modifier.height(8.dp))
                    if (stageTotals.isEmpty()) {
                        Txt("No stage data", 12.sp, color = Palette.Muted)
                    } else {
                        val deep = stageTotals.sumOf { it.deepMin }.toFloat()
                        val rem = stageTotals.sumOf { it.remMin }.toFloat()
                        val light = stageTotals.sumOf { it.lightMin }.toFloat()
                        val awake = stageTotals.sumOf { it.awakeMin }.toFloat()
                        val tot = (deep + rem + light + awake).coerceAtLeast(1f)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Donut(
                                listOf(deep to Palette.StageDeep, rem to Palette.StageRem, light to Palette.StageLight, awake to Palette.StageAwake),
                                Modifier.size(70.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Txt("${(deep / tot * 100).roundToInt()}% deep", 11.sp, color = Palette.StageDeep)
                                Txt("${(rem / tot * 100).roundToInt()}% REM", 11.sp, color = Palette.StageRem)
                                Txt("${(light / tot * 100).roundToInt()}% light", 11.sp, color = Palette.StageLight)
                            }
                        }
                    }
                }
            }
            AppCard(Modifier.weight(1f).height(138.dp), padding = 12.dp, corner = 22.dp) {
                Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Txt("Best day", 13.sp, color = Palette.Muted)
                        Icon(Icons.Rounded.Star, null, tint = Palette.Amber, modifier = Modifier.size(16.dp))
                    }
                    Txt(best?.date?.format(WEEKDAY) ?: "--", 24.sp, FontWeight.SemiBold, color = lime)
                    Txt(best?.recovery?.score?.let { "Recovery $it%" } ?: "No scores yet", 11.sp, color = Palette.Muted)
                }
            }
        }
    }
}

// ===================================================================== WORKOUTS

@Composable
fun WorkoutsScreen(dash: Dashboard) {
    val workouts = dash.workouts
    val last7 = workouts.filter { it.workout.start.isAfter(Instant.now().minusSeconds(7 * 86400L)) }
    val latest = dash.history.last()
    val accent = Palette.Training
    val zone = ZoneId.systemDefault()

    ScreenColumn(accent, strength = 0.5f) {
        ScreenHeader("Workouts", "From Hevy and your watch")
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OverviewTile("Sessions, 7d", "${last7.size}", "", Modifier.weight(1f), accent)
            OverviewTile("Minutes, 7d", "${last7.sumOf { it.minutes }.roundToInt()}", "min", Modifier.weight(1f), accent)
            OverviewTile("Load vs usual", latest.loadRatio?.let { "%.2f".format(it) } ?: "--", "x avg", Modifier.weight(1f), accent)
        }
        SectionTitle("Recent sessions")
        if (workouts.isEmpty()) {
            Txt(
                "No workouts found. Log one in Hevy, make sure Hevy is set to write to Health Connect, and check Settings > Data check.",
                14.sp, color = Palette.Muted, lineHeight = 20.sp
            )
        }
        workouts.take(30).forEach { w ->
            AppCard(Modifier.fillMaxWidth().padding(bottom = 12.dp), tint = accent) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Rounded.FitnessCenter, accent, 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Txt(w.workout.title, 17.sp, FontWeight.SemiBold, maxLines = 1)
                            Txt(
                                "${w.workout.start.atZone(zone).format(DATE_SHORT)}  •  ${w.workout.start.atZone(zone).format(CLOCK)} - ${w.workout.end.atZone(zone).format(CLOCK)}",
                                13.sp, color = Palette.Muted
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        StatTile("Duration", fmtMinutes(w.minutes.roundToInt()))
                        StatTile("Avg heart rate", w.avgHr?.let { "%.0f".format(it) } ?: "--", unit = if (w.avgHr != null) "bpm" else null)
                        StatTile("Load", "%.0f".format(w.load))
                    }
                }
            }
        }
    }
}

// ===================================================================== SETTINGS

@Composable
fun SettingsScreen(dash: Dashboard, onGrant: () -> Unit, onRefresh: () -> Unit, onOpenHealthConnect: () -> Unit) {
    ScreenColumn(Palette.Muted, strength = 0.35f) {
        ScreenHeader("Settings", "Data check and algorithm")
        SectionTitle("Data check")
        Txt("What Health Connect is sending this app, from the last 7 days.", 14.sp, color = Palette.Muted)
        Spacer(Modifier.height(12.dp))
        AppCard(Modifier.fillMaxWidth(), padding = 4.dp) {
            Column {
                dash.sources.forEachIndexed { i, s ->
                    val (status, tone) = when {
                        !s.granted -> "Permission missing" to Tone.Warn
                        s.recentCount == 0 -> "No data in 7 days" to Tone.Warn
                        else -> "${s.recentCount} records" to Tone.Good
                    }
                    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Txt(s.label, 15.sp, FontWeight.Medium)
                            TagLabel(status, tone)
                        }
                        if (s.origins.isNotEmpty()) {
                            Txt("Written by ${s.origins.joinToString(", ")}", 12.sp, color = Palette.Muted)
                        }
                    }
                    if (i < dash.sources.lastIndex) Divider()
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        val hrv = dash.sources.firstOrNull { it.label.startsWith("Heart rate variability") }
        AppCard(Modifier.fillMaxWidth(), tint = Palette.Stress) {
            Column {
                Txt("About stress", 15.sp, FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Txt(
                    if (hrv != null && hrv.recentCount > 0)
                        "Health Connect has no stress record, so stress is estimated from heart rate variability. HRV is arriving, so the stress score is active."
                    else
                        "Health Connect has no stress record, so stress is estimated from heart rate variability. No HRV is arriving yet, so the stress part of your recovery score is skipped and the other parts are rescaled.",
                    13.sp, color = Palette.Muted, lineHeight = 19.sp
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton("Grant access", onGrant)
            PillButton("Refresh", onRefresh)
        }
        Spacer(Modifier.height(10.dp))
        PillButton("Open Health Connect", onOpenHealthConnect, filled = false)

        SectionTitle("Recovery algorithm")
        AppCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Component.values().forEach {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Txt(it.label, 14.sp)
                        Txt("${(it.weight * 100).roundToInt()}%", 14.sp, FontWeight.SemiBold)
                    }
                    ProgressBar(it.weight.toFloat() / 0.35f, Palette.Green)
                }
                Txt("Weights and windows live in Config.kt.", 12.sp, color = Palette.Muted)
            }
        }
        Spacer(Modifier.height(8.dp))
        Txt(
            "Last read ${dash.loadedAt.atZone(ZoneId.systemDefault()).format(CLOCK)}. Data refreshes whenever you open the app.",
            12.sp, color = Palette.Muted
        )
    }
}

@Composable
private fun PillButton(text: String, onClick: () -> Unit, filled: Boolean = true) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (filled) Palette.Green else Color.White.copy(alpha = 0.08f),
            contentColor = if (filled) Color.Black else Palette.Text
        ),
        modifier = Modifier.border(if (filled) 0.dp else 1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
    ) { Text(text, fontWeight = FontWeight.SemiBold) }
}

// ===================================================================== SETUP / EMPTY STATES

@Composable
fun SetupScreen(title: String, body: String, button: String, onClick: () -> Unit, secondaryButton: String? = null, onSecondary: () -> Unit = {}) {
    Box(Modifier.fillMaxSize().background(Palette.Bg).drawBehind {
        drawRect(
            Brush.radialGradient(
                listOf(Palette.Green.copy(alpha = 0.28f), Color.Transparent),
                center = androidx.compose.ui.geometry.Offset(size.width / 2, size.height * 0.28f), radius = size.width
            )
        )
    }) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Txt(title, 28.sp, FontWeight.SemiBold, align = TextAlign.Center, spacing = (-0.5).sp)
            Spacer(Modifier.height(12.dp))
            Txt(body, 15.sp, color = Palette.Muted, align = TextAlign.Center, lineHeight = 22.sp)
            Spacer(Modifier.height(28.dp))
            PillButton(button, onClick)
            if (secondaryButton != null) {
                Spacer(Modifier.height(10.dp))
                PillButton(secondaryButton, onSecondary, filled = false)
            }
        }
    }
}
