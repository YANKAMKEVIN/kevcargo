package dev.kevin.kevcargo.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevColors
import dev.kevin.kevcargo.ui.theme.Spacing
import kotlinx.coroutines.delay

/** Couleurs des conteneurs (les mêmes que les obstacles du quai). */
val CONTAINER_COLORS = listOf(Color(0xFFB8433A), Color(0xFF2F7F8F), Color(0xFFD08A2E), Color(0xFF3F5FA8), Color(0xFF5D8A4A))

/** Un conteneur nervuré, vu de face. */
fun DrawScope.drawContainerFace(
    color: Color,
    topLeft: Offset,
    size: Size,
) {
    val r = CornerRadius(size.minDimension * 0.12f)
    drawRoundRect(color, topLeft, size, r)
    val ribs = 4
    for (k in 1 until ribs) {
        val x = topLeft.x + size.width * k / ribs
        drawLine(Color.Black.copy(alpha = 0.22f), Offset(x, topLeft.y + 2f), Offset(x, topLeft.y + size.height - 2f), size.width * 0.04f)
    }
    drawRoundRect(Color.White.copy(alpha = 0.16f), topLeft, Size(size.width, size.height * 0.18f), r)
}

/**
 * Le pont du cargo à quai : une case par conteneur attendu. Les conteneurs chargés sont pleins et nervurés,
 * les places libres sont en pointillés (forme différente, pas seulement couleur). Avec `arriving`, le
 * dernier conteneur chargé tombe en place avec un rebond.
 */
@Composable
fun CargoDeck(
    onDeck: Int,
    size: Int,
    description: String,
    modifier: Modifier = Modifier,
    slot: Dp = Dimens.container,
    arriving: Boolean = false,
    arriveDelayMs: Long = 0,
) {
    val drop = remember { Animatable(if (arriving) 0f else 1f) }
    if (arriving) {
        LaunchedEffect(Unit) {
            delay(arriveDelayMs)
            drop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        }
    }
    Row(
        modifier.semantics(mergeDescendants = true) { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        repeat(size) { i ->
            val loaded = i < onDeck
            val last = arriving && i == onDeck - 1
            Canvas(
                Modifier.size(slot).graphicsLayer {
                    if (last) {
                        val k = drop.value
                        translationY = -(1 - k) * this.size.height * DROP_HEIGHT
                        alpha = k.coerceIn(0f, 1f)
                    }
                },
            ) {
                val pad = this.size.minDimension * 0.08f
                val inner = Size(this.size.width - 2 * pad, this.size.height - 2 * pad)
                if (loaded) {
                    drawContainerFace(CONTAINER_COLORS[i % CONTAINER_COLORS.size], Offset(pad, pad), inner)
                } else {
                    drawRoundRect(
                        KevColors.Foam.copy(alpha = 0.4f),
                        Offset(pad, pad),
                        inner,
                        CornerRadius(inner.minDimension * 0.12f),
                        style = Stroke(pad, pathEffect = PathEffect.dashPathEffect(floatArrayOf(pad * 2.5f, pad * 2f))),
                    )
                }
            }
        }
    }
}

private const val DROP_HEIGHT = 2.2f
