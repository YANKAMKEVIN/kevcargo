package dev.kevin.kevcargo.ui.components

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Les icônes à arcs sont dessinées en entier (la QA sur téléphone avait trouvé Rejouer, Indice et le cadenas tronqués). */
class KevIconsTest {
    private fun paths(node: VectorNode): List<VectorPath> =
        when (node) {
            is VectorPath -> listOf(node)
            is VectorGroup -> node.flatMap { paths(it) }
        }

    private fun arcs(icon: ImageVector): List<PathNode> =
        paths(icon.root).flatMap { it.pathData }.filter { it is PathNode.ArcTo || it is PathNode.RelativeArcTo }

    private fun circular(node: PathNode): Boolean =
        when (node) {
            is PathNode.ArcTo -> node.horizontalEllipseRadius == node.verticalEllipseRadius && node.theta == 0f
            is PathNode.RelativeArcTo -> node.horizontalEllipseRadius == node.verticalEllipseRadius && node.theta == 0f
            else -> false
        }

    @Test
    fun `chaque arc des icones est lu en entier`() {
        val expected =
            mapOf(
                KevIcons.Undo to 1,
                KevIcons.Restart to 1,
                KevIcons.Hint to 2,
                KevIcons.Lock to 5,
                KevIcons.Anchor to 3,
            )
        for ((icon, count) in expected) {
            val found = arcs(icon)
            assertEquals(count, found.size, "arcs de ${icon.name}")
            assertTrue(found.all(::circular), "arc déformé dans ${icon.name}")
        }
    }

    @Test
    fun `le grand arc de Rejouer fait plus d'un demi-tour`() {
        val arc = arcs(KevIcons.Restart).single() as PathNode.RelativeArcTo
        assertTrue(arc.isMoreThanHalf)
        assertEquals(1.9f, arc.arcStartDx)
        assertEquals(-7.6f, arc.arcStartDy)
    }
}
