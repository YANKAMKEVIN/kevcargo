package dev.kevin.kevcargo.ui.components

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import dev.kevin.kevcargo.ui.theme.KevColors

/**
 * Icônes vectorielles au trait, sans dépendance. Les drapeaux des arcs (`a rx ry rot grand sens x y`) sont toujours
 * séparés par des espaces : l'analyseur de Compose lit « 101.9 » comme un seul nombre et tronque le dessin.
 */
object KevIcons {
    val Menu: ImageVector by lazy { stroke("menu", "M4 7h16M4 12h16M4 17h16") }
    val Undo: ImageVector by lazy { stroke("undo", "M9 14L4 9l5-5", "M4 9h10a6 6 0 0 1 0 12h-3") }
    val Restart: ImageVector by lazy { stroke("restart", "M4 4v6h6", "M4.5 14a8 8 0 1 0 1.9-7.6L4 10") }
    val Hint: ImageVector by lazy {
        stroke("hint", "M9 18h6M10 21h4", "M12 3a6 6 0 0 0-3.5 10.9c.6.5 1 1.2 1 2.1h5c0-.9.4-1.6 1-2.1A6 6 0 0 0 12 3z")
    }
    val Back: ImageVector by lazy { stroke("back", "M15 18l-6-6 6-6") }
    val Lock: ImageVector by lazy {
        stroke("lock", "M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-6a2 2 0 0 1 2-2z", "M8 11V7a4 4 0 0 1 8 0v4")
    }
    val Settings: ImageVector by lazy {
        stroke("settings", "M4 6h10M18 6h2M4 12h4M12 12h8M4 18h12M20 18h0", "M14 4v4M8 10v4M16 16v4")
    }
    val Check: ImageVector by lazy { stroke("check", "M5 12.5l4.5 4.5L19 7.5") }
    val Cross: ImageVector by lazy { stroke("cross", "M6 6l12 12M18 6L6 18") }
    val Anchor: ImageVector by lazy {
        stroke("anchor", "M12 8v13", "M12 8a2.5 2.5 0 1 0 0-5 2.5 2.5 0 0 0 0 5z", "M5 13a7 7 0 0 0 14 0", "M8.5 11h7")
    }
    val Up: ImageVector by lazy { stroke("up", "M6 15l6-6 6 6") }
    val Down: ImageVector by lazy { stroke("down", "M6 9l6 6 6-6") }
    val Left: ImageVector by lazy { stroke("left", "M15 18l-6-6 6-6") }
    val Right: ImageVector by lazy { stroke("right", "M9 6l6 6-6 6") }
    val Star: ImageVector by lazy {
        ImageVector
            .Builder("star", 24.dp, 24.dp, 24f, 24f)
            .addPath(
                pathData = addPathNodes("M12 2.5l2.9 6.1 6.6.8-4.9 4.6 1.3 6.6L12 17.3l-5.9 3.3 1.3-6.6-4.9-4.6 6.6-.8z"),
                fill = SolidColor(KevColors.LanternLight),
            ).build()
    }

    private fun stroke(
        name: String,
        vararg paths: String,
    ): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        paths.forEach {
            b.addPath(
                pathData = addPathNodes(it),
                stroke = SolidColor(KevColors.Foam),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return b.build()
    }
}
