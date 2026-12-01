package dev.kevin.kevcargo.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import dev.kevin.kevcargo.presentation.board.BoardGeometry
import dev.kevin.kevcargo.presentation.board.BoardScene
import dev.kevin.kevcargo.presentation.board.Lighting
import kotlin.math.min
import kotlin.math.sin

/** Une lumière perce le voile : `power` de 0 à 1, sur un rayon `r` ; `warmth` ajoute un halo chaud. */
private fun DrawScope.punch(
    b: BoardBrushes,
    x: Float,
    y: Float,
    r: Float,
    power: Float,
) {
    val k = r / BoardBrushes.LIGHT_UNIT
    translate(x, y) {
        scale(k, k, Offset.Zero) {
            drawCircle(b.light, BoardBrushes.LIGHT_UNIT, Offset.Zero, alpha = power.coerceIn(0f, 1f), blendMode = BlendMode.DstOut)
        }
    }
}

private fun DrawScope.halo(
    b: BoardBrushes,
    x: Float,
    y: Float,
    r: Float,
    warmth: Float,
) {
    if (warmth <= 0.01f) return
    val k = r * HALO_REACH / BoardBrushes.LIGHT_UNIT
    translate(x, y) {
        scale(k, k, Offset.Zero) {
            drawCircle(b.warm, BoardBrushes.LIGHT_UNIT, Offset.Zero, alpha = (HALO_ALPHA * warmth).coerceIn(0f, 1f))
        }
    }
}

/**
 * La nuit sur le quai : un voile bleu nuit couvre la zone de jeu, percé par la lanterne de Kev et celles
 * du quai. Une lanterne couverte s'embrase (éclat, onde, halo chaud). Quand le quai est rangé, le voile
 * se lève comme une aube. Le voile est peint dans un calque, les lumières l'effacent (DstOut) : quelques
 * cercles en dégradé par image, sans rien allouer.
 */
internal fun DrawScope.drawNight(
    b: BoardBrushes,
    g: BoardGeometry,
    scene: BoardScene,
    layer: Paint,
    nightDepth: Float,
    now: Long,
) {
    val s = g.s
    val lift = if (scene.cheerAt != BoardScene.NEVER) Lighting.dawnLift(now - scene.cheerAt) else 1f
    val depth = nightDepth * lift
    val kx = g.centerX(scene.player.x(now))
    val ky = g.centerY(scene.player.y(now)) - s * 0.2f
    val level = scene.level
    if (depth > 0.005f) {
        drawIntoCanvas { it.saveLayer(Rect(0f, 0f, size.width, size.height), layer) }
        scale(1f, b.veilSquash, Offset(size.width / 2, size.height / 2)) {
            drawCircle(b.veil, size.width / 2, Offset(size.width / 2, size.height / 2), alpha = depth.coerceIn(0f, 1f))
        }
        punch(b, kx, ky, s * KEV_REACH, KEV_POWER)
        for (cell in level.goals) {
            val x = g.centerX(level.x(cell).toFloat())
            val y = g.centerY(level.y(cell).toFloat())
            val since = scene.litSince[cell]
            if (since == null) {
                val pulse = if (scene.reducedMotion) 0.5f else (sin(now / 420f + cell) + 1) / 2
                punch(b, x, y, s * 0.95f, 0.5f + pulse * 0.15f)
            } else {
                punch(b, x, y, s * (1.2f + 1.5f * Lighting.bloom(now - since, scene.reducedMotion)), 1f)
            }
        }
        drawIntoCanvas { it.restore() }
    }
    // Halos chauds par-dessus.
    halo(b, kx, ky, s * KEV_REACH, 0.3f)
    for (cell in level.goals) {
        val x = g.centerX(level.x(cell).toFloat())
        val y = g.centerY(level.y(cell).toFloat())
        val since = scene.litSince[cell]
        if (since == null) {
            halo(b, x, y, s * 0.95f, 0.2f)
        } else {
            val bloom = Lighting.bloom(now - since, scene.reducedMotion)
            halo(b, x, y, s * (1.2f + 1.5f * bloom), min(1f, 0.8f * bloom))
        }
    }
    for (ring in scene.rings) {
        val k = (now - ring.at).toFloat() / Lighting.RING_MS
        if (k < 0f || k >= 1f) continue
        val u = 1 - k
        drawCircle(
            b.colors.accent,
            s * (0.35f + 1.4f * (1 - u * u)),
            Offset(g.centerX(level.x(ring.cell).toFloat()), g.centerY(level.y(ring.cell).toFloat())),
            alpha = 0.85f * u,
            style = Stroke(s * 0.08f * u + 1f),
        )
    }
}

private const val KEV_REACH = 1.9f
private const val KEV_POWER = 0.85f
private const val HALO_REACH = 0.8f
private const val HALO_ALPHA = 0.26f
