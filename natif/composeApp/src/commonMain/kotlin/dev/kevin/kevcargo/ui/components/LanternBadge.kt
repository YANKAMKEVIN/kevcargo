package dev.kevin.kevcargo.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevColors

/**
 * La lanterne du port. Éteinte, son verre est sombre et elle se balance doucement pour appeler le geste ;
 * allumée, la flamme brille dans un halo chaud. Quand elle vient d'être allumée, elle s'embrase d'un coup.
 */
@Composable
fun LanternBadge(
    lit: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = Dimens.lanternBadge,
    calling: Boolean = false,
) {
    val glow = remember { Animatable(if (lit) 1f else 0f) }
    LaunchedEffect(lit) {
        if (lit) {
            glow.animateTo(1f, spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessLow))
        } else {
            glow.snapTo(0f)
        }
    }
    // Le balancement n'existe que pendant l'appel : une lanterne immobile ne redessine rien.
    val sway = if (calling && !lit) sway() else null
    Canvas(modifier.size(size)) { drawLantern(glow.value, sway?.value ?: 0f) }
}

@Composable
private fun sway(): State<Float> =
    rememberInfiniteTransition(label = "lanterne")
        .animateFloat(-1f, 1f, infiniteRepeatable(tween(SWAY_MS), RepeatMode.Reverse), label = "balancement")

/** Dessine la lanterne dans la zone ; `glow` de 0 (éteinte) à 1 (allumée, peut dépasser pendant l'embrasement). */
fun DrawScope.drawLantern(
    glow: Float,
    sway: Float = 0f,
) {
    val w = size.minDimension
    val cx = size.width / 2 + sway * w * 0.03f
    val top = size.height * 0.16f
    val bodyW = w * 0.42f
    val bodyH = w * 0.48f
    val bodyTop = top + w * 0.16f
    if (glow > 0.01f) {
        drawCircle(
            Brush.radialGradient(
                listOf(KevColors.Lantern.copy(alpha = (0.55f * glow).coerceIn(0f, 1f)), Color.Transparent),
                center = Offset(cx, bodyTop + bodyH / 2),
                radius = w * 0.62f * glow.coerceAtLeast(0.2f),
            ),
            radius = w * 0.62f * glow.coerceAtLeast(0.2f),
            center = Offset(cx, bodyTop + bodyH / 2),
        )
    }
    val metal = Color(0xFF3B4466)
    // anse
    drawArc(
        metal,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(cx - w * 0.14f, top - w * 0.02f),
        size = Size(w * 0.28f, w * 0.3f),
        style = Stroke(w * 0.05f, cap = StrokeCap.Round),
    )
    // chapeau et socle
    drawRoundRect(metal, Offset(cx - bodyW * 0.62f, bodyTop - w * 0.07f), Size(bodyW * 1.24f, w * 0.09f), CornerRadius(w * 0.03f))
    drawRoundRect(metal, Offset(cx - bodyW * 0.62f, bodyTop + bodyH - w * 0.01f), Size(bodyW * 1.24f, w * 0.09f), CornerRadius(w * 0.03f))
    // verre
    val glass = if (glow > 0.01f) lerpColor(Color(0xFF26304F), KevColors.LanternLight, glow.coerceIn(0f, 1f)) else Color(0xFF26304F)
    drawRoundRect(glass, Offset(cx - bodyW / 2, bodyTop), Size(bodyW, bodyH), CornerRadius(w * 0.05f))
    drawRoundRect(
        KevColors.Foam.copy(alpha = 0.55f),
        Offset(cx - bodyW / 2, bodyTop),
        Size(bodyW, bodyH),
        CornerRadius(w * 0.05f),
        style = Stroke(w * 0.025f),
    )
    drawLine(metal, Offset(cx, bodyTop), Offset(cx, bodyTop + bodyH), w * 0.02f)
    // flamme (forme présente seulement allumée : l'état ne tient pas qu'à la couleur)
    if (glow > 0.01f) {
        val fy = bodyTop + bodyH * 0.58f
        drawOval(KevColors.LanternDeep, Offset(cx - w * 0.07f, fy - w * 0.14f), Size(w * 0.14f, w * 0.24f))
        drawOval(Color.White.copy(alpha = 0.9f), Offset(cx - w * 0.035f, fy - w * 0.05f), Size(w * 0.07f, w * 0.13f))
    }
}

private fun lerpColor(
    a: Color,
    b: Color,
    k: Float,
): Color = Color(a.red + (b.red - a.red) * k, a.green + (b.green - a.green) * k, a.blue + (b.blue - a.blue) * k, 1f)

private const val SWAY_MS = 900
