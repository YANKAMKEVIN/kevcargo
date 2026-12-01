package dev.kevin.kevcargo.ui.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Eau ouverte : fond profond et rides animées. */
internal fun DrawScope.drawWater(
    x: Float,
    y: Float,
    b: BoardBrushes,
    t: Float,
    seed: Int,
) {
    val s = b.s
    translate(x, y) {
        drawRect(b.water, Offset.Zero, Size(s, s))
        // ombre du bord de quai et liseré d'écume
        drawRect(Color(0x59000A14), Offset.Zero, Size(s, s * 0.14f))
        drawRect(Color(0x2EE6FAFF), Offset(0f, s * 0.14f), Size(s, max(1f, s * 0.03f)))
        val path = b.scratch
        path.rewind()
        for (k in 0 until 3) {
            val ph = t * (0.8f + hash(seed + k) * 0.6f) + hash(seed * 3 + k) * 6f
            val wy = s * (0.25f + k * 0.25f) + sin(ph) * s * 0.03f
            val wx = s * (0.1f + 0.3f * hash(seed * 5 + k)) + cos(ph * 0.7f) * s * 0.05f
            path.moveTo(wx, wy)
            path.quadraticTo(wx + s * 0.12f, wy - s * 0.05f, wx + s * 0.25f, wy)
        }
        drawPath(path, Color(0x66D2F5FF), style = Stroke(max(1f, s * 0.025f), cap = StrokeCap.Round))
    }
}

/** Ponton : caisse coulée affleurant, bois mouillé ; une onde s'élargit juste après le plongeon. */
internal fun DrawScope.drawPontoon(
    x: Float,
    y: Float,
    b: BoardBrushes,
    t: Float,
    ageS: Float,
    seed: Int,
) {
    val s = b.s
    drawWater(x, y, b, t, seed)
    val m = s * 0.06f
    roundRect(Color(0xFF5A3D24), x + m, y + m, s - 2 * m, s - 2 * m, s * 0.06f)
    drawRoundRect(
        Color(0xFF3C2817),
        Offset(x + m + s * 0.04f, y + m + s * 0.04f),
        Size(s - 2 * m - s * 0.08f, s - 2 * m - s * 0.08f),
        CornerRadius(s * 0.04f),
        style = Stroke(s * 0.05f),
    )
    drawRect(Color(0x1FA0DCF0), Offset(x + m, y + m), Size(s - 2 * m, s * 0.1f))
    if (ageS in 0f..PONTOON_RING_S) {
        val k = ageS / PONTOON_RING_S
        val rx = s * (0.45f + k * 0.4f)
        val ry = s * (0.3f + k * 0.25f)
        drawOval(
            Color(0xFFDCFAFF).copy(alpha = 0.6f * (1 - k)),
            Offset(x + s / 2 - rx, y + s / 2 - ry),
            Size(rx * 2, ry * 2),
            style = Stroke(s * 0.04f),
        )
    }
}

/** Marque au sol : cercle de lanterne en pointillés qui tourne, plus vif quand une caisse est dessus. */
internal fun DrawScope.drawGoal(
    x: Float,
    y: Float,
    b: BoardBrushes,
    t: Float,
    lit: Boolean,
) {
    val s = b.s
    val pulse = (sin(t * 2.4f + x * 0.1f + y * 0.07f) + 1) / 2
    translate(x, y) {
        drawRect(b.goalGlow, Offset.Zero, Size(s, s), alpha = if (lit) 0.55f else 0.28f + pulse * 0.18f)
        val c = Offset(s / 2, s / 2)
        drawCircle(Color(0x59140E1E), s * 0.3f, c, style = Stroke(s * 0.1f))
        rotate(t * DASH_SPIN, c) {
            drawCircle(b.colors.accent, s * 0.3f, c, style = Stroke(s * 0.055f, pathEffect = b.goalDash))
        }
        drawCircle(b.colors.accent, s * 0.1f, c)
    }
}

/** Plaque de pression en laiton (enfoncée quand une caisse ou Kev est dessus). */
internal fun DrawScope.drawPlate(
    x: Float,
    y: Float,
    b: BoardBrushes,
    pressed: Boolean,
) {
    val s = b.s
    translate(x, y) {
        val lift = if (pressed) 0f else s * 0.04f
        drawOval(Color(0x59000000), Offset(s * 0.14f, s * 0.24f), Size(s * 0.72f, s * 0.6f))
        drawOval(if (pressed) b.plateDown else b.plateUp, Offset(s * 0.16f, s * 0.22f - lift), Size(s * 0.68f, s * 0.56f))
        drawOval(Color(0x993C280A), Offset(s * 0.3f, s * 0.34f - lift), Size(s * 0.4f, s * 0.32f), style = Stroke(s * 0.03f))
        if (pressed) drawCircle(b.colors.glow, s * 0.08f, Offset(s / 2, s / 2), alpha = 0.5f)
    }
}

/** Vanne : herse de fer (fermée) ou rainure ouverte. `open` de 0 (fermée) à 1 (ouverte). */
internal fun DrawScope.drawGate(
    x: Float,
    y: Float,
    b: BoardBrushes,
    open: Float,
) {
    val s = b.s
    val depth = b.depth
    translate(x, y) {
        drawRect(Color(0x59000000), Offset(s * 0.05f, s * 0.42f), Size(s * 0.9f, s * 0.16f))
        val post = shade(b.colors.wall, -0.2f)
        drawRect(post, Offset(0f, -depth * 0.2f), Size(s * 0.1f, s + depth * 0.2f))
        drawRect(post, Offset(s * 0.9f, -depth * 0.2f), Size(s * 0.1f, s + depth * 0.2f))
        if (open < GATE_OPEN) {
            val h = (s + depth) * (1 - open)
            val top = s - h
            drawRect(b.gateMetal, Offset(s * 0.1f, top), Size(s * 0.8f, h))
            for (k in 0 until 3) {
                val sy = top + h * (0.2f + k * 0.3f)
                if (sy <= top + h - s * 0.05f) drawRect(b.colors.accent, Offset(s * 0.1f, sy), Size(s * 0.8f, s * 0.06f), alpha = 0.85f)
            }
            drawRect(Color(0x66000000), Offset(s * 0.1f, top), Size(s * 0.8f, h), style = Stroke(s * 0.02f))
        }
    }
}

private const val PONTOON_RING_S = 1.2f
private const val DASH_SPIN = 23f
private const val GATE_OPEN = 0.98f
