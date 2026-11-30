package app.recoverylab.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.recoverylab.data.SleepStage
import app.recoverylab.data.StageSegment
import java.time.Duration
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.cos
import kotlin.math.sin

// ================================================================ text

@Composable
fun Txt(
    text: String,
    size: TextUnit = 14.sp,
    weight: FontWeight = FontWeight.Normal,
    color: Color = Palette.Text,
    modifier: Modifier = Modifier,
    align: TextAlign? = null,
    spacing: TextUnit = TextUnit.Unspecified,
    lineHeight: TextUnit = TextUnit.Unspecified,
    maxLines: Int = Int.MAX_VALUE
) {
    Text(
        text = text, modifier = modifier, color = color, fontSize = size, fontWeight = weight,
        textAlign = align, letterSpacing = spacing, lineHeight = lineHeight, maxLines = maxLines
    )
}

/** "7h 38m": digits large, unit letters small and muted, like the sleep reference. */
@Composable
fun RichNumber(
    text: String,
    big: TextUnit,
    small: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = Palette.Text,
    smallColor: Color = Palette.Muted
) {
    val styled = buildAnnotatedString {
        text.forEach { ch ->
            val isBig = ch.isDigit() || ch == ':' || ch == '.' || ch == ',' || ch == '-' || ch == '+'
            withStyle(
                SpanStyle(
                    fontSize = if (isBig) big else small,
                    color = if (isBig) color else smallColor,
                    fontWeight = if (isBig) FontWeight.SemiBold else FontWeight.Normal
                )
            ) { append(ch) }
        }
    }
    Text(styled, modifier = modifier, letterSpacing = (-0.5).sp)
}

// ================================================================ surfaces

/** Glass card: vertical gradient fill, light gradient edge, optional tinted corner glow and coloured shadow. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    tint: Color? = null,
    glow: Color? = null,
    corner: Dp = 28.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(corner)
    var m = modifier
    if (glow != null) {
        m = m.shadow(16.dp, shape, clip = false, ambientColor = glow.copy(alpha = 0.35f), spotColor = glow.copy(alpha = 0.5f))
    }
    m = m.clip(shape).background(Brush.verticalGradient(listOf(Palette.CardTop, Palette.CardBottom)))
    if (tint != null) {
        m = m.drawBehind {
            drawRect(
                Brush.radialGradient(
                    listOf(tint.copy(alpha = 0.20f), Color.Transparent),
                    center = Offset(size.width, 0f), radius = size.width * 0.95f
                )
            )
        }
    }
    m = m.border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.03f))), shape)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Box(m.padding(padding), content = content)
}

@Composable
fun IconTile(icon: ImageVector, accent: Color, size: Dp = 38.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.34f))
            .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.10f))))
            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(size * 0.34f)),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = accent, modifier = Modifier.size(size * 0.52f)) }
}

@Composable
fun CircleButton(icon: ImageVector, onClick: () -> Unit, description: String? = null, accent: Color? = null) {
    val c = accent ?: Palette.Text
    Box(
        Modifier.size(46.dp).clip(CircleShape)
            .background(if (accent != null) accent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.08f))
            .border(1.dp, if (accent != null) accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, description, tint = c, modifier = Modifier.size(22.dp)) }
}

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Txt(title, 32.sp, FontWeight.SemiBold, spacing = (-0.8).sp)
            if (subtitle != null) Txt(subtitle, 14.sp, color = Palette.Muted)
        }
        if (trailing != null) trailing()
    }
}

/** Back button on the left, optional buttons on the right, then icon + title in the accent colour. */
@Composable
fun DetailHeader(
    accent: Color,
    icon: ImageVector,
    title: String,
    onBack: () -> Unit,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(Icons.AutoMirrored.Rounded.ArrowBack, onBack, "Back", accent = accent)
            Spacer(Modifier.weight(1f))
            if (trailing != null) trailing()
        }
        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Txt(title, 20.sp, FontWeight.SemiBold, color = accent)
        }
    }
}

// ================================================================ tags and tiles

enum class Tone(val color: Color) { Good(Palette.Green), Neutral(Palette.Muted), Warn(Palette.Amber) }

@Composable
fun TagLabel(text: String, tone: Tone) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(tone.color))
        Spacer(Modifier.width(6.dp))
        Txt(text, 12.sp, FontWeight.Medium, color = tone.color)
    }
}

/** Little coloured check square plus short caption, as in the sleep reference. */
@Composable
fun StatusTag(text: String, tone: Tone, icon: ImageVector = Icons.Rounded.Check) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(16.dp).clip(RoundedCornerShape(5.dp)).background(tone.color),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = Color.Black, modifier = Modifier.size(11.dp)) }
        Spacer(Modifier.width(6.dp))
        Txt(text.uppercase(), 11.sp, FontWeight.SemiBold, color = Palette.Text.copy(alpha = 0.85f), spacing = 0.3.sp)
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    tag: String? = null,
    tone: Tone = Tone.Neutral,
    tagIcon: ImageVector = Icons.Rounded.Check,
    rich: Boolean = true
) {
    Column(modifier) {
        Txt(label, 14.sp, color = Palette.Muted)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            if (rich && value.any { it.isDigit() }) RichNumber(value, 34.sp, 17.sp)
            else Txt(value, 30.sp, FontWeight.SemiBold, spacing = (-0.5).sp)
            if (unit != null) Txt(unit, 14.sp, color = Palette.Muted, modifier = Modifier.padding(start = 4.dp, bottom = 5.dp))
        }
        if (tag != null) {
            Spacer(Modifier.height(6.dp))
            StatusTag(tag, tone, tagIcon)
        }
    }
}

@Composable
fun Segmented(options: List<String>, selected: Int, accent: Color, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Palette.CardTop, Palette.CardBottom)))
            .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape).padding(4.dp)
    ) {
        options.forEachIndexed { i, label ->
            val sel = i == selected
            Box(
                Modifier.weight(1f).clip(CircleShape)
                    .background(if (sel) accent else Color.Transparent)
                    .clickable { onSelect(i) }.padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Txt(label, 14.sp, if (sel) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (sel) Color.Black else Palette.Muted)
            }
        }
    }
}

@Composable
fun DeltaChip(pct: Double?, upIsGood: Boolean?, suffix: String) {
    if (pct == null) return
    val good = when {
        upIsGood == null || kotlin.math.abs(pct) < 1.0 -> null
        else -> (pct > 0) == upIsGood
    }
    val c = when (good) { true -> Palette.Green; false -> Palette.Amber; null -> Palette.Muted }
    Column(horizontalAlignment = Alignment.End) {
        Row(
            Modifier.clip(RoundedCornerShape(10.dp)).background(c.copy(alpha = 0.16f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(if (pct >= 0) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward, null, tint = c, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(2.dp))
            Txt("${kotlin.math.abs(pct).toInt()}%", 13.sp, FontWeight.SemiBold, color = c)
        }
        Txt(suffix, 12.sp, color = Palette.Muted, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
fun ProgressBar(frac: Float, color: Color, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f))) {
        Box(
            Modifier.fillMaxWidth(frac.coerceIn(0.02f, 1f)).height(8.dp).clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.65f), color)))
        )
    }
}

// ================================================================ navigation

enum class Tab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Rounded.MonitorHeart),
    PROGRESS("Progress", Icons.Rounded.BarChart),
    WORKOUTS("Workouts", Icons.Rounded.FitnessCenter),
    SETTINGS("Settings", Icons.Rounded.Tune)
}

@Composable
fun FloatingNav(current: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val accent = Palette.Stress
    val shape = RoundedCornerShape(34.dp)
    Row(
        modifier.navigationBarsPadding().padding(bottom = 12.dp)
            .shadow(24.dp, shape, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape).background(Color(0xF2141418))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.04f))), shape)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Tab.values().forEach { tab ->
            val sel = tab == current
            Column(
                Modifier.clip(RoundedCornerShape(28.dp))
                    .background(if (sel) accent.copy(alpha = 0.18f) else Color.Transparent)
                    .clickable { onSelect(tab) }.padding(horizontal = 16.dp, vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(tab.icon, tab.label, tint = if (sel) accent else Palette.Muted, modifier = Modifier.size(24.dp))
                Txt(tab.label, 11.sp, if (sel) FontWeight.SemiBold else FontWeight.Medium, color = if (sel) accent else Palette.Muted)
            }
        }
    }
}

// ================================================================ metric card + mini charts

@Composable
fun Sparkline(values: List<Double?>, accent: Color, modifier: Modifier = Modifier.size(58.dp, 38.dp)) {
    Canvas(modifier) {
        val pts = values.takeLast(5)
        val nums = pts.filterNotNull()
        if (nums.size < 2) return@Canvas
        val lo = nums.min()
        val hi = nums.max()
        val span = if (hi - lo < 1e-9) 1.0 else hi - lo
        val padX = 6.dp.toPx()
        val padY = 6.dp.toPx()
        fun px(i: Int) = padX + (size.width - 2 * padX) * (if (pts.size == 1) 0.5f else i / (pts.size - 1f))
        fun py(v: Double) = padY + (size.height - 2 * padY) * (1 - ((v - lo) / span)).toFloat()
        val line = Color(0xFF5E5E69)
        var prev: Offset? = null
        var lastIdx = -1
        pts.forEachIndexed { i, v -> if (v != null) lastIdx = i }
        pts.forEachIndexed { i, v ->
            if (v != null) {
                val o = Offset(px(i), py(v))
                prev?.let { drawLine(line, it, o, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round) }
                prev = o
            } else prev = null
        }
        pts.forEachIndexed { i, v ->
            if (v != null) {
                val last = i == lastIdx
                if (last) drawCircle(accent.copy(alpha = 0.3f), 8.dp.toPx(), Offset(px(i), py(v)))
                drawCircle(if (last) accent else line, if (last) 4.5.dp.toPx() else 3.dp.toPx(), Offset(px(i), py(v)))
            }
        }
    }
}

/** Thin tick bars with coloured fill, like the hourly steps card. */
@Composable
fun MiniBars(
    values: List<Double>,
    accent: Color,
    modifier: Modifier = Modifier,
    labels: List<String> = emptyList(),
    barWidth: Dp = 3.dp
) {
    val tm = rememberTextMeasurer()
    val style = TextStyle(color = Palette.Muted, fontSize = 10.sp)
    Canvas(modifier.fillMaxWidth().height(if (labels.isEmpty()) 64.dp else 82.dp)) {
        val n = values.size
        if (n == 0) return@Canvas
        val labelH = if (labels.isEmpty()) 0f else 18.dp.toPx()
        val h = size.height - labelH
        val max = (values.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
        val slot = size.width / n
        val bw = minOf(barWidth.toPx(), slot * 0.7f)
        values.forEachIndexed { i, v ->
            val cx = slot * (i + 0.5f)
            drawRoundRect(Color.White.copy(alpha = 0.09f), Offset(cx - bw / 2, 0f), Size(bw, h), CornerRadius(bw / 2))
            if (v > 0) {
                val bh = (h * (v / max)).toFloat().coerceAtLeast(bw)
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.6f)), startY = h - bh, endY = h),
                    topLeft = Offset(cx - bw / 2, h - bh), size = Size(bw, bh), cornerRadius = CornerRadius(bw / 2)
                )
            }
        }
        labels.forEachIndexed { j, t ->
            val r = tm.measure(t, style)
            val x = when (j) {
                0 -> 0f
                labels.lastIndex -> size.width - r.size.width
                else -> (size.width - r.size.width) / 2f
            }
            drawText(r, topLeft = Offset(x, h + 4.dp.toPx()))
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    unit: String?,
    secondary: String?,
    icon: ImageVector,
    accent: Color,
    spark: List<Double?>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    AppCard(modifier.height(148.dp), onClick = onClick, tint = accent) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Txt(title, 17.sp, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Sparkline(spark, accent)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Txt(value, 27.sp, FontWeight.SemiBold, spacing = (-0.5).sp, maxLines = 1)
                        if (!unit.isNullOrEmpty()) Txt(unit, 13.sp, color = Palette.Muted, modifier = Modifier.padding(start = 3.dp, bottom = 3.dp))
                    }
                    if (secondary != null) Txt(secondary, 13.sp, color = Palette.Muted, maxLines = 1)
                }
                IconTile(icon, accent)
            }
        }
    }
}

/** Value placed between a low and a high, like the trends cards in the summary reference. */
@Composable
fun RangeCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    value: String,
    unit: String?,
    frac: Float,
    lowLabel: String,
    highLabel: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    AppCard(modifier, onClick = onClick, tint = accent) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = Palette.Text, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Txt(title, 16.sp, FontWeight.SemiBold)
            }
            Spacer(Modifier.height(14.dp))
            Txt("Today", 12.sp, color = Palette.Muted)
            Row(verticalAlignment = Alignment.Bottom) {
                Txt(value, 32.sp, FontWeight.SemiBold, color = accent, spacing = (-0.5).sp)
                if (unit != null) Txt(unit, 14.sp, color = accent, modifier = Modifier.padding(start = 4.dp, bottom = 5.dp))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Txt("Low", 11.sp, color = Palette.Muted)
                Txt("High", 11.sp, color = Palette.Muted)
            }
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.07f))) {
                Box(
                    Modifier.fillMaxWidth(frac.coerceIn(0.2f, 1f)).height(40.dp).clip(RoundedCornerShape(12.dp))
                        .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.75f), accent)))
                        .padding(start = 8.dp, top = 22.dp)
                ) { Txt(lowLabel, 11.sp, FontWeight.SemiBold, color = Color.Black.copy(alpha = 0.7f)) }
                Txt(
                    highLabel, 11.sp, color = Palette.Muted,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 3.dp)
                )
            }
        }
    }
}

// ================================================================ hero arc, rings

@Composable
fun RecoveryArc(score: Int?, label: String, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(score) { progress.animateTo((score ?: 0) / 100f, tween(1000, easing = FastOutSlowInEasing)) }
    val color = scoreColor(score)

    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(1.15f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 32.dp.toPx()
            val inset = stroke / 2 + 10.dp.toPx()
            val diameter = size.width - 2 * inset
            val cx = size.width / 2
            val cy = inset + diameter / 2
            val topLeft = Offset(inset, inset)
            val arcSize = Size(diameter, diameter)

            drawCircle(
                brush = Brush.radialGradient(
                    listOf(color.copy(alpha = 0.34f), color.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(cx, cy), radius = size.width * 0.62f
                ),
                radius = size.width * 0.62f, center = Offset(cx, cy)
            )

            val gap = 9f
            val seg = (240f - 3 * gap) / 4f
            val p = progress.value * 100f
            for (i in 0 until 4) {
                val start = 150f + i * (seg + gap)
                drawArc(Color.White.copy(alpha = 0.09f), start, seg, false, topLeft, arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round))
                val f = ((p - i * 25f) / 25f).coerceIn(0f, 1f)
                if (f > 0.01f) {
                    drawArc(color.copy(alpha = 0.25f), start, seg * f, false, topLeft, arcSize,
                        style = Stroke(stroke + 12.dp.toPx(), cap = StrokeCap.Round))
                    drawArc(color, start, seg * f, false, topLeft, arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round))
                }
            }
            if (p > 0.5f) {
                val k = (p / 25f).toInt().coerceAtMost(3)
                val f = if (p >= 100f) 1f else (p - k * 25f) / 25f
                val ang = Math.toRadians((150f + k * (seg + gap) + seg * f).toDouble())
                val r = diameter / 2
                val kn = Offset(cx + (r * cos(ang)).toFloat(), cy + (r * sin(ang)).toFloat())
                drawCircle(Color.White.copy(alpha = 0.35f), 16.dp.toPx(), kn)
                drawCircle(color, 11.dp.toPx(), kn)
            }
        }
        Column(Modifier.offset(y = maxWidth * 0.065f), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.Top) {
                Txt(score?.toString() ?: "--", 76.sp, FontWeight.Medium, spacing = (-2).sp)
                if (score != null) Txt("%", 26.sp, color = Palette.Muted, modifier = Modifier.padding(top = 16.dp, start = 2.dp))
            }
            Txt(label, 16.sp, color = Palette.Muted)
        }
    }
}

@Composable
fun ActivityRings(outer: Float, inner: Float, outerColor: Color, innerColor: Color, size: Dp = 118.dp) {
    Canvas(Modifier.size(size)) {
        val w = 14.dp.toPx()
        fun ring(inset: Float, frac: Float, c: Color) {
            val d = this.size.width - 2 * inset
            val tl = Offset(inset, inset)
            val sz = Size(d, d)
            drawArc(c.copy(alpha = 0.18f), -90f, 360f, false, tl, sz, style = Stroke(w))
            drawArc(c.copy(alpha = 0.25f), -90f, 360f * frac.coerceIn(0f, 1f), false, tl, sz, style = Stroke(w + 6.dp.toPx(), cap = StrokeCap.Round))
            drawArc(c, -90f, 360f * frac.coerceIn(0f, 1f), false, tl, sz, style = Stroke(w, cap = StrokeCap.Round))
        }
        ring(w / 2 + 3.dp.toPx(), outer, outerColor)
        ring(w / 2 + 3.dp.toPx() + w + 6.dp.toPx(), inner, innerColor)
    }
}

/** Double ring from the sleep reference: coloured sweep outside, white arc inside. */
@Composable
fun RestRing(score: Int?, inner: Float, modifier: Modifier = Modifier) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(score, inner) { anim.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    val outerFrac = ((score ?: 0) / 100f) * anim.value
    val innerFrac = inner.coerceIn(0f, 1f) * anim.value
    Box(modifier.size(236.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w1 = 28.dp.toPx()
            val w2 = 20.dp.toPx()
            val d1 = size.width - w1
            val inset2 = w1 + 12.dp.toPx() + w2 / 2
            val d2 = size.width - 2 * inset2
            drawArc(Color.White.copy(alpha = 0.07f), -90f, 360f, false, Offset(w1 / 2, w1 / 2), Size(d1, d1), style = Stroke(w1))
            drawArc(Color.White.copy(alpha = 0.05f), -90f, 360f, false, Offset(inset2, inset2), Size(d2, d2), style = Stroke(w2))
            rotate(-90f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(Palette.Sleep, Color(0xFF3B82F6), Palette.Sleep)),
                    startAngle = 0f, sweepAngle = 360f * outerFrac, useCenter = false,
                    topLeft = Offset(w1 / 2, w1 / 2), size = Size(d1, d1),
                    style = Stroke(w1, cap = StrokeCap.Round)
                )
            }
            drawArc(Color(0xFFEDEDF7), -90f, 360f * innerFrac, false, Offset(inset2, inset2), Size(d2, d2),
                style = Stroke(w2, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Txt("Rest score", 15.sp, color = Palette.Muted)
            Row(verticalAlignment = Alignment.Top) {
                Txt(score?.toString() ?: "--", 52.sp, FontWeight.Medium, spacing = (-1).sp)
                if (score != null) Txt("%", 22.sp, color = Palette.Muted, modifier = Modifier.padding(top = 10.dp))
            }
        }
    }
}

@Composable
fun FlameRing(frac: Float, color: Color = Palette.Amber) {
    Box(Modifier.size(74.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 7.dp.toPx()
            val tl = Offset(w / 2 + 2.dp.toPx(), w / 2 + 2.dp.toPx())
            val sz = Size(size.width - w - 4.dp.toPx(), size.height - w - 4.dp.toPx())
            drawArc(color.copy(alpha = 0.18f), -90f, 360f, false, tl, sz, style = Stroke(w))
            drawArc(color.copy(alpha = 0.25f), -90f, 360f * frac.coerceIn(0f, 1f), false, tl, sz, style = Stroke(w + 6.dp.toPx(), cap = StrokeCap.Round))
            drawArc(color, -90f, 360f * frac.coerceIn(0f, 1f), false, tl, sz, style = Stroke(w, cap = StrokeCap.Round))
        }
        Icon(Icons.Rounded.LocalFireDepartment, null, tint = Palette.Training, modifier = Modifier.size(30.dp))
    }
}

@Composable
fun Donut(parts: List<Pair<Float, Color>>, modifier: Modifier = Modifier.size(84.dp)) {
    Canvas(modifier) {
        val w = 14.dp.toPx()
        val tl = Offset(w / 2, w / 2)
        val sz = Size(size.width - w, size.height - w)
        val total = parts.sumOf { it.first.toDouble() }.toFloat().coerceAtLeast(0.0001f)
        var start = -90f
        parts.forEach { (v, c) ->
            val sweep = 360f * v / total
            if (sweep > 0f) drawArc(c, start + 2f, (sweep - 4f).coerceAtLeast(1f), false, tl, sz, style = Stroke(w, cap = StrokeCap.Round))
            start += sweep
        }
    }
}

// ================================================================ charts

data class PeriodStat(val from: Int, val to: Int, val avg: Double, val changePct: Double?, val tone: Tone)

@Composable
fun TrendChart(
    values: List<Double?>,
    labels: List<String>,
    accent: Color,
    bars: Boolean,
    modifier: Modifier = Modifier,
    band: ClosedFloatingPointRange<Double>? = null,
    average: Double? = null,
    height: Dp = 210.dp,
    valueFormat: (Double) -> String = { "%.0f".format(it) },
    periods: List<PeriodStat> = emptyList(),
    mutedLine: Boolean = false,
    highlightIndex: Int? = null
) {
    val tm = rememberTextMeasurer()
    val labelStyle = TextStyle(color = Palette.Muted, fontSize = 10.sp)
    Canvas(modifier.fillMaxWidth().height(height)) {
        val nums = values.filterNotNull()
        if (nums.isEmpty()) return@Canvas
        val axisW = 40.dp.toPx()
        val bottomH = 22.dp.toPx()
        val topPad = 14.dp.toPx()
        val plotW = size.width - axisW
        val plotH = size.height - bottomH - topPad

        var lo = minOf(nums.min(), band?.start ?: nums.min())
        var hi = maxOf(nums.max(), band?.endInclusive ?: nums.max())
        if (bars) lo = 0.0
        if (hi - lo < 1e-9) hi = lo + 1
        val pad = (hi - lo) * 0.14
        if (!bars) lo -= pad
        hi += pad

        fun y(v: Double) = topPad + plotH * (1 - ((v - lo) / (hi - lo))).toFloat()
        val n = values.size
        val slot = plotW / n
        fun x(i: Int) = slot * (i + 0.5f)

        val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 6.dp.toPx()))
        for (k in 0..3) {
            val v = lo + (hi - lo) * k / 3.0
            val yy = y(v)
            drawLine(Color.White.copy(alpha = 0.10f), Offset(0f, yy), Offset(plotW, yy), strokeWidth = 1.dp.toPx(), pathEffect = dash)
            drawText(tm, valueFormat(v), Offset(plotW + 8.dp.toPx(), yy - 7.dp.toPx()), labelStyle)
        }

        if (band != null) {
            drawRect(
                if (mutedLine) Color.White.copy(alpha = 0.07f) else accent.copy(alpha = 0.12f),
                Offset(0f, y(band.endInclusive)), Size(plotW, y(band.start) - y(band.endInclusive))
            )
        }

        val lastIdx = values.indexOfLast { it != null }
        if (bars) {
            val bw = slot * 0.5f
            val base = y(lo)
            values.forEachIndexed { i, v ->
                if (v != null) {
                    val top = y(v)
                    val c = if (i == highlightIndex) Palette.Amber else accent
                    val barH = (base - top).coerceAtLeast(2.dp.toPx())
                    if (i == highlightIndex) {
                        drawRoundRect(c.copy(alpha = 0.22f), Offset(x(i) - bw / 2 - 4.dp.toPx(), base - barH - 4.dp.toPx()),
                            Size(bw + 8.dp.toPx(), barH + 8.dp.toPx()), CornerRadius(9.dp.toPx()))
                    }
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(c, c.copy(alpha = 0.30f)), startY = base - barH, endY = base),
                        topLeft = Offset(x(i) - bw / 2, base - barH), size = Size(bw, barH), cornerRadius = CornerRadius(6.dp.toPx())
                    )
                }
            }
        } else {
            val path = Path()
            var pen = false
            values.forEachIndexed { i, v ->
                if (v == null) pen = false
                else {
                    if (!pen) { path.moveTo(x(i), y(v)); pen = true } else path.lineTo(x(i), y(v))
                }
            }
            if (mutedLine) {
                drawPath(path, Color(0xFF9A9AA3), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            } else {
                drawPath(path, accent.copy(alpha = 0.18f), style = Stroke(9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(path, accent, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                values.forEachIndexed { i, v ->
                    if (v != null) {
                        if (i == lastIdx) drawCircle(accent.copy(alpha = 0.3f), 9.dp.toPx(), Offset(x(i), y(v)))
                        drawCircle(accent, if (i == lastIdx) 5.dp.toPx() else 3.dp.toPx(), Offset(x(i), y(v)))
                    }
                }
            }
        }

        if (average != null) {
            drawLine(Color.White.copy(alpha = 0.45f), Offset(0f, y(average)), Offset(plotW, y(average)),
                strokeWidth = 1.5.dp.toPx(), pathEffect = dash)
        }

        periods.forEach { p ->
            val x0 = x(p.from) - slot / 2 + 2.dp.toPx()
            val x1 = x(p.to) + slot / 2 - 2.dp.toPx()
            val yy = y(p.avg)
            val c = when (p.tone) {
                Tone.Good -> Palette.Green
                Tone.Warn -> Palette.Training
                Tone.Neutral -> Color(0xFFD0D0D6)
            }
            drawLine(c, Offset(x0, yy), Offset(x1, yy), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            val a = tm.measure(valueFormat(p.avg), TextStyle(color = Palette.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold))
            drawText(a, topLeft = Offset((x0 + x1) / 2 - a.size.width / 2f, yy - a.size.height - 2.dp.toPx()))
            p.changePct?.let { ch ->
                val t = (if (ch >= 0) "+" else "") + "%.0f%%".format(ch)
                val b = tm.measure(t, TextStyle(color = c, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
                drawText(b, topLeft = Offset((x0 + x1) / 2 - b.size.width / 2f, yy + 3.dp.toPx()))
            }
        }

        val idxs = if (n <= 5) (0 until n).toList() else (0..4).map { it * (n - 1) / 4 }
        idxs.forEach { i ->
            drawText(tm, labels.getOrElse(i) { "" }, Offset(x(i) - 14.dp.toPx(), size.height - bottomH + 6.dp.toPx()), labelStyle)
        }
    }
}

@Composable
fun StageTimeline(segments: List<StageSegment>, modifier: Modifier = Modifier) {
    if (segments.isEmpty()) return
    Canvas(modifier.fillMaxWidth().height(170.dp)) {
        val t0 = segments.first().start
        val tEnd = segments.last().end
        val total = Duration.between(t0, tEnd).toMillis().toFloat().coerceAtLeast(1f)
        val laneH = size.height / 4f
        val dash = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 5.dp.toPx()))

        // hourly dotted guides
        var t = t0.atZone(ZoneId.systemDefault()).truncatedTo(ChronoUnit.HOURS).plusHours(1).toInstant()
        while (t < tEnd) {
            val gx = Duration.between(t0, t).toMillis() / total * size.width
            drawLine(Color.White.copy(alpha = 0.14f), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1.dp.toPx(), pathEffect = dash)
            t = t.plusSeconds(3600)
        }

        fun lane(s: SleepStage) = when (s) {
            SleepStage.AWAKE -> 0
            SleepStage.REM -> 1
            SleepStage.LIGHT -> 2
            SleepStage.DEEP -> 3
        }
        fun colorOf(s: SleepStage) = when (s) {
            SleepStage.AWAKE -> Palette.StageAwake
            SleepStage.REM -> Palette.StageRem
            SleepStage.LIGHT -> Palette.StageLight
            SleepStage.DEEP -> Palette.StageDeep
        }
        var prevY = -1f
        segments.forEach { seg ->
            val x0 = Duration.between(t0, seg.start).toMillis() / total * size.width
            val x1 = Duration.between(t0, seg.end).toMillis() / total * size.width
            val top = lane(seg.stage) * laneH + laneH * 0.18f
            val h = laneH * 0.64f
            val c = colorOf(seg.stage)
            if (prevY >= 0f) {
                drawLine(Color.White.copy(alpha = 0.16f), Offset(x0, prevY), Offset(x0, top + h / 2), strokeWidth = 1.dp.toPx())
            }
            drawRoundRect(c.copy(alpha = 0.25f), Offset(x0 - 1.dp.toPx(), top - 2.dp.toPx()),
                Size((x1 - x0).coerceAtLeast(3.dp.toPx()) + 2.dp.toPx(), h + 4.dp.toPx()), CornerRadius(7.dp.toPx()))
            drawRoundRect(c, Offset(x0, top), Size((x1 - x0).coerceAtLeast(3.dp.toPx()), h), CornerRadius(6.dp.toPx()))
            prevY = top + h / 2
        }
    }
}
