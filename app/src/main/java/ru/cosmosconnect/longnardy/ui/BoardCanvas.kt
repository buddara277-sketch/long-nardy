package ru.cosmosconnect.longnardy.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import ru.cosmosconnect.longnardy.engine.BLACK
import ru.cosmosconnect.longnardy.engine.WHITE
import ru.cosmosconnect.longnardy.engine.ownNumber
import kotlin.math.abs
import kotlin.math.min

object BoardLayout {
    val topRow = intArrayOf(12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23)
    val bottomRow = intArrayOf(11, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0)

    fun slotOf(index: Int): Pair<Boolean, Int> {
        val t = topRow.indexOf(index)
        if (t >= 0) return true to t
        return false to bottomRow.indexOf(index)
    }
}

data class BoardGeometry(
    val width: Float, val height: Float, val frame: Float,
    val barWidth: Float, val trayWidth: Float,
    val pointWidth: Float, val pointHeight: Float, val checkerRadius: Float,
    val fieldLeft: Float, val fieldRight: Float
) {
    fun pointCenterX(slot: Int): Float {
        val rightBlock = fieldLeft + 6 * pointWidth + barWidth
        return if (slot < 6) fieldLeft + (slot + 0.5f) * pointWidth
        else rightBlock + (slot - 6 + 0.5f) * pointWidth
    }

    fun checkerCenter(index: Int, k: Int, stackSize: Int): Offset {
        val s = BoardLayout.slotOf(index)
        val x = pointCenterX(s.second)
        val spacingBase = checkerRadius * 2f * 0.92f
        val available = pointHeight - checkerRadius * 2f
        val spacing = if (stackSize <= 5) spacingBase
        else min(spacingBase, available / (stackSize - 1).coerceAtLeast(1))
        val y = if (s.first) frame + checkerRadius + k * spacing
        else height - frame - checkerRadius - k * spacing
        return Offset(x, y)
    }

    fun pointRect(index: Int): Rect {
        val s = BoardLayout.slotOf(index)
        val cx = pointCenterX(s.second)
        val y0 = if (s.first) frame else height - frame - pointHeight
        return Rect(cx - pointWidth / 2, y0, cx + pointWidth / 2, y0 + pointHeight)
    }

    fun trayRect(player: Int): Rect {
        val x0 = fieldRight + frame * 0.6f
        val h = (height - frame * 3) / 2
        return if (player == WHITE) Rect(x0, frame, x0 + trayWidth, frame + h)
        else Rect(x0, height - frame - h, x0 + trayWidth, height - frame)
    }

    companion object {
        fun compute(w: Float, h: Float): BoardGeometry {
            val frame = min(w, h) * 0.035f
            val trayWidth = w * 0.075f
            val barWidth = w * 0.045f
            val inner = w - frame * 2 - trayWidth - frame * 0.6f
            val pointWidth = (inner - barWidth) / 12f
            val pointHeight = (h - frame * 2) * 0.42f
            return BoardGeometry(
                w, h, frame, barWidth, trayWidth, pointWidth, pointHeight,
                pointWidth * 0.46f, frame, frame + inner
            )
        }
    }
}

@Composable
fun BoardCanvas(
    board: IntArray,
    offWhite: Int,
    offBlack: Int,
    selected: Int?,
    movable: Set<Int>,
    targets: Map<Int, Int>,
    bearOffTarget: Int?,
    lastMove: Pair<Int, Int>?,
    hintMove: Pair<Int, Int>?,
    showNumbers: Boolean,
    modifier: Modifier = Modifier,
    onTapPoint: (Int) -> Unit,
    onTapTray: (Int) -> Unit
) {
    val measurer = rememberTextMeasurer()
    val geo = remember { arrayOfNulls<BoardGeometry>(1) }

    Canvas(modifier = modifier.pointerInput(Unit) {
        detectTapGestures { offset ->
            val g = geo[0] ?: return@detectTapGestures
            if (g.trayRect(WHITE).contains(offset)) { onTapTray(WHITE); return@detectTapGestures }
            if (g.trayRect(BLACK).contains(offset)) { onTapTray(BLACK); return@detectTapGestures }
            for (i in 0 until 24) {
                val r = g.pointRect(i)
                if (Rect(r.left, r.top - g.frame, r.right, r.bottom + g.frame).contains(offset)) {
                    onTapPoint(i); return@detectTapGestures
                }
            }
        }
    }) {
        val g = BoardGeometry.compute(size.width, size.height)
        geo[0] = g
        drawWood(g)
        drawPoints(g, measurer, showNumbers)
        drawHighlights(g, selected, movable, targets, lastMove, hintMove)
        drawCheckers(g, board, selected, measurer)
        drawTrays(g, offWhite, offBlack, bearOffTarget, measurer)
    }
}

private fun DrawScope.drawWood(g: BoardGeometry) {
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(WoodFrameLight, WoodFrame, Color(0xFF40260F))),
        topLeft = Offset.Zero, size = Size(g.width, g.height),
        cornerRadius = CornerRadius(g.frame * 0.9f)
    )
    val f = Rect(g.fieldLeft, g.frame, g.fieldRight, g.height - g.frame)
    drawRect(
        brush = Brush.horizontalGradient(listOf(WoodFieldDark, WoodField, WoodFieldDark)),
        topLeft = Offset(f.left, f.top), size = Size(f.width, f.height)
    )
    var y = g.frame
    var i = 0
    while (y < g.height - g.frame) {
        drawLine(
            color = Color(0xFF6B4522).copy(alpha = if (i % 3 == 0) 0.10f else 0.05f),
            start = Offset(f.left, y),
            end = Offset(f.right, y + (if (i % 2 == 0) 2f else -2f)),
            strokeWidth = 1.2f
        )
        y += g.height / 46f; i++
    }
    drawRect(
        brush = Brush.horizontalGradient(listOf(WoodFrame, WoodFrameLight, WoodFrame)),
        topLeft = Offset(g.fieldLeft + 6 * g.pointWidth, g.frame),
        size = Size(g.barWidth, g.height - g.frame * 2)
    )
    drawRect(
        color = BrassDim, topLeft = Offset(f.left, f.top), size = Size(f.width, f.height),
        style = Stroke(width = g.frame * 0.18f)
    )
}

private fun DrawScope.drawPoints(g: BoardGeometry, m: TextMeasurer, numbers: Boolean) {
    for (idx in 0 until 24) {
        val s = BoardLayout.slotOf(idx)
        val top = s.first
        val slot = s.second
        val cx = g.pointCenterX(slot)
        val half = g.pointWidth / 2 * 0.94f
        val baseY = if (top) g.frame else g.height - g.frame
        val tipY = if (top) g.frame + g.pointHeight else g.height - g.frame - g.pointHeight
        val path = Path().apply {
            moveTo(cx - half, baseY); lineTo(cx + half, baseY); lineTo(cx, tipY); close()
        }
        val dark = slot % 2 == 0
        drawPath(
            path,
            if (dark) Brush.verticalGradient(listOf(PointDark, Color(0xFF54301A)))
            else Brush.verticalGradient(listOf(PointLight, Color(0xFFD8BC8C)))
        )
        drawPath(path, Color(0xFF3A2211).copy(alpha = 0.35f), style = Stroke(width = 1f))
        if (numbers) {
            val l = m.measure(
                ownNumber(WHITE, idx).toString(),
                style = TextStyle(
                    fontSize = with(density) { (g.pointWidth * 0.30f).coerceAtLeast(9f).toSp() },
                    color = if (dark) Ivory.copy(alpha = 0.75f) else Ebony.copy(alpha = 0.65f),
                    fontWeight = FontWeight.Medium
                )
            )
            val ty = if (top) g.frame + 2f else g.height - g.frame - l.size.height - 2f
            drawText(l, topLeft = Offset(cx - l.size.width / 2f, ty))
        }
    }
}

private fun DrawScope.drawHighlights(
    g: BoardGeometry, selected: Int?, movable: Set<Int>,
    targets: Map<Int, Int>, lastMove: Pair<Int, Int>?, hintMove: Pair<Int, Int>?
) {
    if (lastMove != null) {
        for (idx in listOf(lastMove.first, lastMove.second)) {
            if (idx < 0) continue
            val r = g.pointRect(idx)
            drawRoundRect(
                Brass.copy(alpha = 0.22f), Offset(r.left, r.top), Size(r.width, r.height),
                CornerRadius(g.pointWidth * 0.2f)
            )
        }
    }
    for (idx in movable) {
        val r = g.pointRect(idx)
        drawRoundRect(
            Highlight.copy(alpha = 0.16f), Offset(r.left, r.top), Size(r.width, r.height),
            CornerRadius(g.pointWidth * 0.2f)
        )
    }
    if (selected != null) {
        val r = g.pointRect(selected)
        drawRoundRect(
            Brass.copy(alpha = 0.35f), Offset(r.left, r.top), Size(r.width, r.height),
            CornerRadius(g.pointWidth * 0.2f), style = Stroke(width = g.pointWidth * 0.07f)
        )
    }
    for (entry in targets) {
        val idx = entry.key
        if (idx < 0) continue
        val c = g.checkerRadius
        val s = BoardLayout.slotOf(idx)
        val cy = if (s.first) g.frame + c else g.height - g.frame - c
        val center = Offset(g.pointCenterX(s.second), cy)
        drawCircle(Highlight.copy(alpha = 0.30f), c * 0.95f, center)
        drawCircle(Highlight, c * 0.95f, center, style = Stroke(width = c * 0.14f))
    }
    if (hintMove != null) {
        val from = hintMove.first
        val to = hintMove.second
        if (from >= 0 && to >= 0) {
            val a = g.checkerCenter(from, 0, 1)
            val b = g.checkerCenter(to, 0, 1)
            drawLine(Brass, a, b, strokeWidth = g.checkerRadius * 0.22f)
            drawCircle(Brass, g.checkerRadius * 0.28f, b)
        }
    }
}

private fun DrawScope.drawCheckers(g: BoardGeometry, board: IntArray, selected: Int?, m: TextMeasurer) {
    for (idx in 0 until 24) {
        val v = board[idx]
        if (v == 0) continue
        val count = abs(v)
        val isWhite = v > 0
        for (k in 0 until count) {
            drawChecker(g.checkerCenter(idx, k, count), g.checkerRadius, isWhite, selected == idx && k == 0)
        }
        if (count > 5) {
            val c = g.checkerCenter(idx, count - 1, count)
            val l = m.measure(
                count.toString(),
                style = TextStyle(
                    fontSize = with(density) { (g.checkerRadius * 0.95f).toSp() },
                    color = if (isWhite) Ebony else Ivory, fontWeight = FontWeight.Bold
                )
            )
            drawText(l, topLeft = Offset(c.x - l.size.width / 2f, c.y - l.size.height / 2f))
        }
    }
}

private fun DrawScope.drawChecker(center: Offset, r: Float, white: Boolean, raised: Boolean) {
    val rr = if (raised) r * 1.06f else r
    drawCircle(Color.Black.copy(alpha = 0.30f), rr, center + Offset(r * 0.10f, r * 0.14f))
    val base = if (white) Ivory else Ebony
    val edge = if (white) IvoryShade else EbonyLight
    drawCircle(
        Brush.radialGradient(
            if (white) listOf(Color.White, base, edge) else listOf(EbonyLight, base, Color(0xFF140B05)),
            center - Offset(rr * 0.3f, rr * 0.3f), rr * 1.5f
        ),
        rr, center
    )
    drawCircle(edge, rr * 0.99f, center, style = Stroke(width = rr * 0.09f))
    drawCircle(edge.copy(alpha = 0.6f), rr * 0.62f, center, style = Stroke(width = rr * 0.06f))
    if (raised) drawCircle(Brass, rr * 1.02f, center, style = Stroke(width = rr * 0.12f))
}

private fun DrawScope.drawTrays(
    g: BoardGeometry, offWhite: Int, offBlack: Int, bearOff: Int?, m: TextMeasurer
) {
    for (player in intArrayOf(WHITE, BLACK)) {
        val r = g.trayRect(player)
        drawRoundRect(
            Brush.verticalGradient(listOf(Color(0xFF4A2E17), Color(0xFF33200F))),
            Offset(r.left, r.top), Size(r.width, r.height), CornerRadius(g.frame * 0.5f)
        )
        val active = player == WHITE && bearOff != null
        drawRoundRect(
            if (active) Highlight else BrassDim,
            Offset(r.left, r.top), Size(r.width, r.height), CornerRadius(g.frame * 0.5f),
            style = Stroke(width = if (active) g.frame * 0.25f else g.frame * 0.12f)
        )
        val off = if (player == WHITE) offWhite else offBlack
        val rr = r.width * 0.36f
        val spacing = min(rr * 0.55f, (r.height - rr * 2) / 15)
        for (k in 0 until off) {
            val cy = r.top + rr + k * spacing
            drawRoundRect(
                if (player == WHITE) Ivory else Ebony,
                Offset(r.center.x - rr, cy - rr * 0.22f), Size(rr * 2, rr * 0.44f),
                CornerRadius(rr * 0.2f)
            )
        }
        val l = m.measure(
            off.toString(),
            style = TextStyle(
                fontSize = with(density) { (r.width * 0.42f).toSp() },
                color = Brass, fontWeight = FontWeight.Bold
            )
        )
        drawText(l, topLeft = Offset(r.center.x - l.size.width / 2f, r.bottom - l.size.height - 2f))
    }
}