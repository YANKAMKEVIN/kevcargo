package dev.kevin.kevcargo.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.kevin.kevcargo.ui.theme.KevColors

/**
 * Le cargo à quai, de profil, avec ses conteneurs sur le pont (deux rangées de cinq). `sail` de 0 (à quai)
 * à 1 (parti vers la droite, hors de l'image) anime le départ.
 */
@Composable
fun CargoShip(
    onDeck: Int,
    description: String,
    modifier: Modifier = Modifier,
    sail: Float = 0f,
) {
    Canvas(modifier.semantics { contentDescription = description }) { drawCargoShip(onDeck, sail) }
}

fun DrawScope.drawCargoShip(
    onDeck: Int,
    sail: Float,
) {
    val w = size.width
    val h = size.height
    val water = h * 0.78f
    // mer et reflets
    drawRect(
        Brush.verticalGradient(listOf(Color(0xFF1D3552), KevColors.Deep), startY = water, endY = h),
        Offset(0f, water),
        Size(
            w,
            h - water,
        ),
    )
    for (k in 0 until 5) {
        val y = water + (h - water) * (0.2f + 0.16f * k)
        val x = w * (0.08f + 0.19f * k)
        drawLine(KevColors.Foam.copy(alpha = 0.14f), Offset(x, y), Offset(x + w * 0.12f, y), h * 0.012f)
    }
    val shipW = w * 0.78f
    val x0 = (w - shipW) / 2 + sail * w * 1.1f
    val deck = water - h * 0.2f
    // coque
    val hull =
        Path().apply {
            moveTo(x0, deck)
            lineTo(x0 + shipW, deck)
            lineTo(x0 + shipW * 0.93f, water + h * 0.05f)
            lineTo(x0 + shipW * 0.05f, water + h * 0.05f)
            close()
        }
    drawPath(hull, Brush.verticalGradient(listOf(Color(0xFF28324F), Color(0xFF151B33)), startY = deck, endY = water))
    drawRect(Color(0xFFB8433A), Offset(x0 + shipW * 0.035f, water - h * 0.03f), Size(shipW * 0.915f, h * 0.045f))
    drawLine(KevColors.Foam.copy(alpha = 0.35f), Offset(x0, deck), Offset(x0 + shipW, deck), h * 0.012f)
    // château arrière : fenêtres allumées
    val bridgeW = shipW * 0.16f
    val bridgeH = h * 0.34f
    drawRoundRect(KevColors.Foam, Offset(x0 + shipW * 0.04f, deck - bridgeH), Size(bridgeW, bridgeH), CornerRadius(h * 0.02f))
    for (k in 0 until 3) {
        drawRect(
            KevColors.Lantern,
            Offset(x0 + shipW * 0.04f + bridgeW * (0.14f + 0.29f * k), deck - bridgeH * 0.8f),
            Size(bridgeW * 0.18f, bridgeH * 0.16f),
        )
    }
    drawRect(Color(0xFFB8433A), Offset(x0 + shipW * 0.085f, deck - bridgeH - h * 0.12f), Size(bridgeW * 0.42f, h * 0.12f))
    // conteneurs : cinq colonnes, deux rangées, remplies de bas en haut
    val cw = shipW * 0.13f
    val ch = h * 0.15f
    val left = x0 + shipW * 0.25f
    for (i in 0 until onDeck.coerceIn(0, COLUMNS * ROWS)) {
        val col = i % COLUMNS
        val row = i / COLUMNS
        drawContainerFace(
            CONTAINER_COLORS[(i * 2 + row) % CONTAINER_COLORS.size],
            Offset(left + col * (cw + shipW * 0.008f), deck - (row + 1) * (ch + h * 0.008f)),
            Size(cw, ch),
        )
    }
    // sillage au départ
    if (sail > 0.02f) {
        drawLine(
            KevColors.Foam.copy(alpha = 0.5f * (1 - sail)),
            Offset(x0 - shipW * 0.3f * sail, water + h * 0.03f),
            Offset(x0 + shipW * 0.05f, water + h * 0.03f),
            h * 0.02f,
        )
    }
}

private const val COLUMNS = 5
private const val ROWS = 2
