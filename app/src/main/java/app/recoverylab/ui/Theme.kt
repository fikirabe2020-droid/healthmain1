package app.recoverylab.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

object Palette {
    val Bg = Color(0xFF050507)
    val Card = Color(0xFF141418)
    val CardTop = Color(0xFF1C1C21)
    val CardBottom = Color(0xFF111115)
    val CardEdge = Color(0xFF24242B)
    val Text = Color(0xFFF4F4F6)
    val Muted = Color(0xFF8D8D97)
    val Track = Color(0xFF2B2B33)

    val Sleep = Color(0xFF8B7CFF)
    val Heart = Color(0xFF35D6A4)
    val Spo2 = Color(0xFF4CC2FF)
    val Stress = Color(0xFFFF6B9A)
    val Training = Color(0xFFFF8A3D)
    val Steps = Color(0xFFC8F169)
    val Calories = Color(0xFFFF5A5F)

    val Red = Color(0xFFE5484D)
    val Amber = Color(0xFFF5A524)
    val Green = Color(0xFF3DDC97)

    val StageAwake = Color(0xFFFF9F43)
    val StageRem = Color(0xFF5EEAD4)
    val StageLight = Color(0xFF4D9DFF)
    val StageDeep = Color(0xFFA855F7)
}

/** Red -> amber -> green as the score climbs. */
fun scoreColor(score: Int?): Color {
    if (score == null) return Palette.Muted
    val s = score.coerceIn(0, 100)
    return if (s <= 50) lerp(Palette.Red, Palette.Amber, s / 50f)
    else lerp(Palette.Amber, Palette.Green, (s - 50) / 50f)
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.Green,
            background = Palette.Bg,
            surface = Palette.Card,
            onBackground = Palette.Text,
            onSurface = Palette.Text
        ),
        content = content
    )
}
