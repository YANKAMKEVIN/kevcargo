package dev.kevin.kevcargo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.kevin.kevcargo.ui.theme.KevColors

/**
 * Fond commun : le ciel de nuit du port, un halo de lanterne au loin et quelques étoiles,
 * calculés une fois par taille. Les couleurs du ciel suivent le monde en cours.
 */
@Composable
fun ScreenBackground(
    modifier: Modifier = Modifier,
    top: Color = KevColors.Night2,
    bottom: Color = KevColors.Deep,
    glow: Color = KevColors.Lantern,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(KevColors.Night)
                .drawWithCache {
                    val sky = Brush.verticalGradient(listOf(top, KevColors.Night, bottom))
                    val halo =
                        Brush.radialGradient(
                            listOf(glow.copy(alpha = GLOW_ALPHA), Color.Transparent),
                            center = Offset(size.width / 2, size.height * GLOW_Y),
                            radius = size.maxDimension * GLOW_RADIUS,
                        )
                    val stars =
                        List(STARS) { i ->
                            Triple(
                                Offset(size.width * noise(i * 3 + 1), size.height * STAR_BAND * noise(i * 3 + 2)),
                                (0.6f + noise(i * 3 + 3)) * 1.dp.toPx(),
                                0.25f + 0.5f * noise(i * 7 + 5),
                            )
                        }
                    onDrawBehind {
                        drawRect(sky)
                        drawRect(halo)
                        stars.forEach { (at, r, a) -> drawCircle(KevColors.Foam.copy(alpha = a), r, at) }
                    }
                },
        content = content,
    )
}

/** Bruit déterministe 0..1 (mêmes étoiles à chaque lancement). */
private fun noise(n: Int): Float {
    var x = n * 374_761_393 + 668_265_263
    x = (x xor (x ushr 13)) * 1_274_126_177
    return ((x xor (x ushr 16)) and 0xFFFF) / 65_535f
}

private const val GLOW_Y = 0.3f
private const val GLOW_RADIUS = 0.6f
private const val GLOW_ALPHA = 0.1f
private const val STARS = 46
private const val STAR_BAND = 0.55f
