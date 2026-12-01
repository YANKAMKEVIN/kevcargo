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
import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.presentation.board.BoardGeometry
import dev.kevin.kevcargo.presentation.board.BoardScene
import dev.kevin.kevcargo.presentation.board.ParticleKind
import dev.kevin.kevcargo.presentation.game.DeadlockUiState
import kotlin.math.min
import kotlin.math.sin

private fun Dir.degrees(): Float =
    when (this) {
        Dir.R -> 0f
        Dir.D -> 90f
        Dir.L -> 180f
        Dir.U -> 270f
    }

/** Flèches lumineuses de l'indice : les prochains pas conseillés, de plus en plus discrets. */
internal fun DrawScope.drawHint(
    b: BoardBrushes,
    g: BoardGeometry,
    from: Int,
    dirs: List<Dir>,
    now: Long,
) {
    var x = (from % g.w).toFloat()
    var y = (from / g.w).toFloat()
    dirs.forEachIndexed { i, d ->
        val a = (0.95f - i * 0.22f) * (0.75f + 0.25f * sin(now / 140f - i))
        translate(g.centerX(x + d.dx * 0.55f), g.centerY(y + d.dy * 0.55f)) {
            rotate(d.degrees(), Offset.Zero) {
                drawPath(b.arrow, Color(0xCC1B1408), style = Stroke(b.s * 0.07f))
                drawPath(b.arrow, b.colors.accent, alpha = a.coerceIn(0f, 1f))
            }
        }
        x += d.dx
        y += d.dy
    }
}

/**
 * Impasse : la caisse perdue est barrée d'une croix et cerclée, les murs qui la coincent sont soulignés.
 * La forme dit l'erreur (croix, hachures), la couleur ne fait que la renforcer.
 */
internal fun DrawScope.drawDeadlock(
    g: BoardGeometry,
    d: DeadlockUiState,
    now: Long,
    still: Boolean,
) {
    val s = g.s
    val pulse = if (still) 1f else 0.7f + 0.3f * sin(now / 180f)
    val coral = Color(0xFFFF8A75)
    val dark = Color(0xE61A0A08)
    for (wall in d.walls) {
        val x = g.ox + (wall % g.w) * s
        val y = g.oy + (wall / g.w) * s - g.depth
        drawRoundRect(
            coral,
            Offset(x + s * 0.06f, y + s * 0.06f),
            Size(s * 0.88f, s * 0.88f),
            CornerRadius(s * 0.1f),
            style =
                Stroke(s * 0.06f),
        )
        for (k in 1..3) {
            val o = s * 0.22f * k
            drawLine(coral, Offset(x + o, y + s * 0.12f), Offset(x + s * 0.12f, y + o), s * 0.04f, StrokeCap.Round, alpha = 0.8f)
        }
    }
    val cx = g.ox + (d.crateCell % g.w + 0.5f) * s
    val cy = g.oy + (d.crateCell / g.w + 0.5f) * s - g.depth * 0.5f
    val r = s * 0.24f
    drawCircle(dark, s * 0.4f, Offset(cx, cy))
    drawCircle(coral, s * 0.4f, Offset(cx, cy), alpha = pulse, style = Stroke(s * 0.07f))
    drawLine(Color.White, Offset(cx - r, cy - r), Offset(cx + r, cy + r), s * 0.1f, StrokeCap.Round)
    drawLine(Color.White, Offset(cx + r, cy - r), Offset(cx - r, cy + r), s * 0.1f, StrokeCap.Round)
}

/** Main fantôme du premier quai : un doigt qui glisse depuis Kev dans la direction du geste, en boucle. */
internal fun DrawScope.drawGhostHand(
    g: BoardGeometry,
    from: Int,
    dir: Dir,
    now: Long,
    fingertip: Float,
) {
    val k = (now % GHOST_MS).toFloat() / GHOST_MS
    val travel = min(1f, k / GHOST_MOVE)
    val ease = 1 - (1 - travel) * (1 - travel)
    val fade = if (k < GHOST_MOVE) min(1f, k * 8) else 1 - (k - GHOST_MOVE) / (1 - GHOST_MOVE)
    val sx = g.centerX((from % g.w).toFloat())
    val sy = g.centerY((from / g.w).toFloat()) + g.s * 0.55f
    val x = sx + dir.dx * g.s * GHOST_REACH * ease
    val y = sy + dir.dy * g.s * GHOST_REACH * ease
    drawLine(Color.White, Offset(sx, sy), Offset(x, y), fingertip * 0.5f, StrokeCap.Round, alpha = 0.35f * fade)
    drawCircle(Color(0xB3101833), fingertip * 0.62f, Offset(x, y), alpha = fade.coerceIn(0f, 1f))
    drawCircle(Color.White, fingertip * 0.5f, Offset(x, y), alpha = (0.95f * fade).coerceIn(0f, 1f))
    drawCircle(Color.White, fingertip * 0.85f, Offset(x, y), alpha = (0.5f * fade).coerceIn(0f, 1f), style = Stroke(fingertip * 0.08f))
}

internal fun DrawScope.drawParticles(
    g: BoardGeometry,
    scene: BoardScene,
) {
    for (p in scene.particles) {
        val k = p.life / p.max
        val r = p.size * g.s * if (p.kind == ParticleKind.SPARK) k else 1f
        drawCircle(Color(p.color), r, Offset(g.ox + p.x * g.s, g.oy + p.y * g.s), alpha = min(1f, k * 1.5f))
    }
}

private const val GHOST_MS = 1500L
private const val GHOST_MOVE = 0.6f
private const val GHOST_REACH = 1.25f
