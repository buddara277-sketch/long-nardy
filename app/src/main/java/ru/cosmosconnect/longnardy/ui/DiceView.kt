package ru.cosmosconnect.longnardy.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun DieFace(
    value: Int,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    used: Boolean = false,
    spin: Float = 0f
) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension
        val r = s * 0.18f
        rotate(degrees = spin, pivot = Offset(this.size.width / 2, this.size.height / 2)) {
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.35f),
                topLeft = Offset(s * 0.06f, s * 0.08f),
                size = Size(s * 0.92f, s * 0.92f),
                cornerRadius = CornerRadius(r)
            )
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(
                        if (used) Color(0xFFBFAE93) else Color(0xFFFFFDF7),
                        if (used) Color(0xFF9C8B72) else Color(0xFFE6D8BF)
                    )
                ),
                topLeft = Offset.Zero,
                size = Size(s * 0.92f, s * 0.92f),
                cornerRadius = CornerRadius(r)
            )
            drawPips(value, s * 0.92f, if (used) Color(0xFF5A4A33) else Ebony)
        }
    }
}

private fun DrawScope.drawPips(value: Int, side: Float, color: Color) {
    val pr = side * 0.085f
    val a = side * 0.24f
    val b = side * 0.46f
    val c = side * 0.68f
    fun dot(x: Float, y: Float) = drawCircle(color, pr, Offset(x, y))
    when (value) {
        1 -> dot(b, b)
        2 -> { dot(a, a); dot(c, c) }
        3 -> { dot(a, a); dot(b, b); dot(c, c) }
        4 -> { dot(a, a); dot(c, a); dot(a, c); dot(c, c) }
        5 -> { dot(a, a); dot(c, a); dot(b, b); dot(a, c); dot(c, c) }
        6 -> { dot(a, a); dot(c, a); dot(a, b); dot(c, b); dot(a, c); dot(c, c) }
    }
}

@Composable
fun DicePair(
    a: Int?,
    b: Int?,
    rolling: Boolean,
    usedMask: List<Boolean> = emptyList(),
    dieSize: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val spin = remember { Animatable(0f) }
    LaunchedEffect(rolling, a, b) {
        if (rolling) {
            spin.snapTo(0f)
            spin.animateTo(360f, animationSpec = tween(420, easing = LinearEasing))
            spin.snapTo(0f)
        }
    }
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DieFace(a ?: 1, size = dieSize, used = usedMask.getOrElse(0) { false }, spin = if (rolling) spin.value else 0f)
        DieFace(b ?: 1, size = dieSize, used = usedMask.getOrElse(1) { false }, spin = if (rolling) -spin.value else 0f)
    }
}