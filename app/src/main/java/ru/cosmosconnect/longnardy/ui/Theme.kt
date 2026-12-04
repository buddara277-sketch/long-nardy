package ru.cosmosconnect.longnardy.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val WoodDark = Color(0xFF2A1A10)
val WoodFrame = Color(0xFF5C3A1E)
val WoodFrameLight = Color(0xFF8A5A2B)
val WoodField = Color(0xFFC89B62)
val WoodFieldDark = Color(0xFFB07F4C)
val PointDark = Color(0xFF6B3F1D)
val PointLight = Color(0xFFEBD3A8)
val Ivory = Color(0xFFFFF6E6)
val IvoryShade = Color(0xFFD9C4A2)
val Ebony = Color(0xFF2E1B10)
val EbonyLight = Color(0xFF5A3A24)
val Brass = Color(0xFFD9A441)
val BrassDim = Color(0xFF8C6A2F)
val Highlight = Color(0xFF7BD389)
val Danger = Color(0xFFE07A5F)

private val NardyColors = darkColorScheme(
    primary = Brass, onPrimary = WoodDark,
    secondary = IvoryShade, onSecondary = WoodDark,
    background = WoodDark, onBackground = Ivory,
    surface = Color(0xFF3B2415), onSurface = Ivory,
    surfaceVariant = WoodFrame, onSurfaceVariant = IvoryShade,
    outline = BrassDim, error = Danger
)

private val NardyTypography = Typography(
    titleLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 22.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 11.sp)
)

@Composable
fun LongNardyTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = NardyColors, typography = NardyTypography, content = content)
}