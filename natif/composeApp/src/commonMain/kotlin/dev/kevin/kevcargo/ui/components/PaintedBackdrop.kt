package dev.kevin.kevcargo.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import dev.kevin.kevcargo.ui.theme.KevColors
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** Une toile peinte du jeu en lent travelling (effet Ken Burns), fondue dans la nuit vers le bas. */
@Composable
fun PaintedBackdrop(
    image: DrawableResource,
    modifier: Modifier = Modifier,
    still: Boolean = false,
    /** Voile de nuit supplémentaire (0 à 1) : la toile reste en retrait derrière le plateau. */
    dim: Float = 0f,
) {
    // Toile fixe : pas de travelling, donc aucune image redessinée en continu.
    val drift = if (still) null else drift()
    Box(modifier.fillMaxSize()) {
        Image(
            painterResource(image),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val k = drift?.value ?: 0f
                        val s = 1.06f + 0.06f * k
                        scaleX = s
                        scaleY = s
                        translationX = size.width * (0.02f - 0.04f * k)
                    }.drawWithContent {
                        drawContent()
                        drawRect(
                            Brush.verticalGradient(
                                0f to Color(0x59101833),
                                0.4f to Color.Transparent,
                                0.62f to Color(0x99101833),
                                1f to KevColors.Deep,
                            ),
                        )
                        if (dim > 0f) drawRect(KevColors.Deep, alpha = dim)
                    },
        )
    }
}

@Composable
private fun drift(): State<Float> =
    rememberInfiniteTransition(label = "ken-burns")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(DRIFT_MS, easing = LinearEasing), RepeatMode.Reverse), label = "derive")

private const val DRIFT_MS = 26000
