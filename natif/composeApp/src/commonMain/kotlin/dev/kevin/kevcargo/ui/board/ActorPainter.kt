package dev.kevin.kevcargo.ui.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import dev.kevin.kevcargo.domain.model.Dir
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Coche blanche sur une caisse rangée : « c'est bon » se lit par la forme, pas seulement par la lueur. */
private fun DrawScope.drawCheck(
    cx: Float,
    cy: Float,
    s: Float,
) {
    val w = s * 0.07f
    val dark = Color(0xB3201408)
    val a = Offset(cx - s * 0.15f, cy)
    val m = Offset(cx - s * 0.04f, cy + s * 0.11f)
    val e = Offset(cx + s * 0.17f, cy - s * 0.13f)
    drawLine(dark, a, m, w * 1.9f, StrokeCap.Round)
    drawLine(dark, m, e, w * 1.9f, StrokeCap.Round)
    drawLine(Color.White, a, m, w, StrokeCap.Round)
    drawLine(Color.White, m, e, w, StrokeCap.Round)
}

/** Caisse de bois (lit = posée sur une lanterne). */
internal fun DrawScope.drawWoodCrate(
    x: Float,
    y: Float,
    b: BoardBrushes,
    lit: Boolean,
) {
    val s = b.s
    val depth = b.depth
    val m = s * 0.08f
    val w = s - 2 * m
    val top = -depth + m
    translate(x, y) {
        drawOval(Color(0x590A0814), Offset(s * 0.04f, s * 0.66f), Size(s * 0.92f, s * 0.34f))
        roundRect(b.woodFront, m, top + w - s * 0.05f, w, depth + s * 0.05f, s * 0.06f)
        roundRect(b.woodTop, m, top, w, w, s * 0.07f)
        drawRoundRect(
            Color(0xFF6E4423),
            Offset(m + s * 0.03f, top + s * 0.03f),
            Size(w - s * 0.06f, w - s * 0.06f),
            CornerRadius(s * 0.05f),
            style = Stroke(s * 0.06f),
        )
        drawLine(Color(0xFF8C5A2E), Offset(m + s * 0.1f, top + s * 0.1f), Offset(m + w - s * 0.1f, top + w - s * 0.1f), s * 0.07f)
        drawLine(Color(0x2EFFFFFF), Offset(m + s * 0.12f, top + s * 0.08f), Offset(m + w - s * 0.08f, top + w - s * 0.12f), s * 0.02f)
        if (lit) {
            drawRoundRect(
                b.colors.glow,
                Offset(m - s * 0.02f, top - s * 0.02f),
                Size(w + s * 0.04f, w + depth + s * 0.04f),
                CornerRadius(s * 0.09f),
                alpha = 0.75f,
                style = Stroke(s * 0.05f),
                blendMode = BlendMode.Plus,
            )
            drawCheck(s / 2, top + w / 2, s)
        }
    }
}

/** Caisse de glace translucide, au reflet qui scintille. */
internal fun DrawScope.drawIceCrate(
    x: Float,
    y: Float,
    b: BoardBrushes,
    lit: Boolean,
    t: Float,
) {
    val s = b.s
    val depth = b.depth
    val m = s * 0.08f
    val w = s - 2 * m
    val top = -depth + m
    translate(x, y) {
        drawOval(Color(0x400A0814), Offset(s * 0.04f, s * 0.66f), Size(s * 0.92f, s * 0.32f))
        roundRect(Color(0xBF468CBE), m, top + w - s * 0.05f, w, depth + s * 0.05f, s * 0.08f)
        roundRect(b.iceTop, m, top, w, w, s * 0.1f)
        drawRoundRect(
            Color(0xCCFFFFFF),
            Offset(m + s * 0.05f, top + s * 0.05f),
            Size(w - s * 0.1f, w - s * 0.1f),
            CornerRadius(s * 0.07f),
            style = Stroke(s * 0.03f),
        )
        val crack = Color(0x8CFFFFFF)
        val cw = s * 0.015f
        drawLine(crack, Offset(s * 0.3f, top + s * 0.25f), Offset(s * 0.45f, top + s * 0.42f), cw)
        drawLine(crack, Offset(s * 0.45f, top + s * 0.42f), Offset(s * 0.4f, top + s * 0.58f), cw)
        drawLine(crack, Offset(s * 0.45f, top + s * 0.42f), Offset(s * 0.62f, top + s * 0.46f), cw)
        val shine = (sin(t * 1.7f + x * 0.05f) + 1) / 2
        rotate(-28f, Offset(s * 0.32f, top + s * 0.2f)) {
            drawOval(Color.White, Offset(s * 0.2f, top + s * 0.16f), Size(s * 0.24f, s * 0.08f), alpha = 0.25f + shine * 0.45f)
        }
        if (lit) {
            drawRoundRect(
                b.colors.glow,
                Offset(m - s * 0.02f, top - s * 0.02f),
                Size(w + s * 0.04f, w + depth + s * 0.04f),
                CornerRadius(s * 0.11f),
                alpha = 0.8f,
                style = Stroke(s * 0.05f),
                blendMode = BlendMode.Plus,
            )
            drawCheck(s / 2, top + w / 2, s)
        }
    }
}

/**
 * Kev le docker : ciré jaune, bonnet bleu, regard dans la direction du pas. Il se penche en poussant
 * (`pushT` de 1 à 0) et saute de joie quand le quai est rangé (`cheer` de 0 à 1).
 */
internal fun DrawScope.drawDocker(
    x: Float,
    y: Float,
    b: BoardBrushes,
    face: Dir,
    t: Float,
    pushT: Float,
    cheer: Float,
) {
    val s = b.s
    val cx = x + s / 2
    val bob = sin(t * 3f) * s * 0.015f
    val jump = if (cheer > 0f) abs(sin(cheer * PI.toFloat() * 3)) * s * 0.18f else 0f
    val base = y + s * 0.78f
    drawOval(Color(0x800A0814), Offset(cx - s * 0.32f, base - s * 0.12f), Size(s * 0.64f, s * 0.24f))
    val squash = 1 + pushT * 0.08f
    val lean = face.dx * pushT * s * 0.06f
    translate(cx + lean, base - jump + bob) {
        scale(squash, 1 / squash, Offset.Zero) {
            // bottes
            val boot = Color(0xFF263046)
            drawOval(boot, Offset(-s * 0.21f, -s * 0.07f), Size(s * 0.18f, s * 0.1f))
            drawOval(boot, Offset(s * 0.03f, -s * 0.07f), Size(s * 0.18f, s * 0.1f))
            // ciré
            drawPath(b.dockerCoat, b.dockerBody)
            drawPath(b.dockerCoat, Color(0x8078460A), style = Stroke(s * 0.02f))
            // tête
            val hy = -s * 0.66f
            drawCircle(Color(0xFFF1C9A0), s * 0.19f, Offset(0f, hy))
            // bonnet et pompon
            drawArc(
                Color(0xFF3A6FB0),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(-s * 0.2f, hy - s * 0.23f),
                size = Size(s * 0.4f, s * 0.4f),
            )
            drawRect(Color(0xFF2B5288), Offset(-s * 0.21f, hy - s * 0.05f), Size(s * 0.42f, s * 0.07f))
            drawCircle(Color(0xFFE8EEF8), s * 0.06f, Offset(0f, hy - s * 0.24f))
            if (face != Dir.U) {
                val ex = face.dx * s * 0.06f
                val blink = if (sin(t * 0.9f) > 0.985f) 0.2f else 1f
                val eye = Color(0xFF2A2230)
                val eh = s * 0.07f * blink
                drawOval(eye, Offset(ex - s * 0.09f, hy + s * 0.05f - eh / 2), Size(s * 0.05f, eh))
                drawOval(eye, Offset(ex + s * 0.04f, hy + s * 0.05f - eh / 2), Size(s * 0.05f, eh))
                val cheek = Color(0x73E66E6E)
                drawCircle(cheek, s * 0.03f, Offset(ex - s * 0.11f, hy + s * 0.11f))
                drawCircle(cheek, s * 0.03f, Offset(ex + s * 0.11f, hy + s * 0.11f))
            }
        }
    }
}
