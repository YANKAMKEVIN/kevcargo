package dev.kevin.kevcargo.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevColors
import dev.kevin.kevcargo.ui.theme.LocalOnPaper
import dev.kevin.kevcargo.ui.theme.Spacing
import kotlinx.coroutines.delay

/**
 * Rangée d'étoiles (pleines ou en creux : la différence ne tient pas qu'à la couleur, les étoiles
 * manquantes sont plus petites). Avec `animate`, les étoiles gagnées éclosent l'une après l'autre.
 */
@Composable
fun StarRow(
    stars: Int,
    description: String,
    modifier: Modifier = Modifier,
    max: Int = 3,
    size: Dp = Dimens.star,
    animate: Boolean = false,
    startDelayMs: Long = 0,
    onStar: (Int) -> Unit = {},
) {
    Row(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        repeat(max) { i ->
            val on = i < stars
            val scale = remember { Animatable(if (animate && on) 0f else 1f) }
            if (animate && on) {
                LaunchedEffect(Unit) {
                    delay(startDelayMs + i * STAR_STEP_MS)
                    onStar(i)
                    scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessLow))
                }
            }
            Icon(
                KevIcons.Star,
                contentDescription = null,
                tint = starTint(on, LocalOnPaper.current),
                modifier =
                    Modifier.size(size).graphicsLayer {
                        val k = if (on) scale.value else OFF_SCALE
                        scaleX = k
                        scaleY = k
                    },
            )
        }
    }
}

/** Étoile gagnée : jaune de danger sur la nuit, orange de la tôle sur le papier, où le jaune ne se lit pas. */
private fun starTint(
    on: Boolean,
    paper: Boolean,
) = when {
    on && paper -> KevColors.Sheet
    on -> KevColors.Hazard
    paper -> KevColors.LabelInk.copy(alpha = OFF_PAPER)
    else -> KevColors.Foam.copy(alpha = OFF_NIGHT)
}

const val STAR_STEP_MS = 300L
private const val OFF_PAPER = 0.18f
private const val OFF_NIGHT = 0.22f
private const val OFF_SCALE = 0.72f
