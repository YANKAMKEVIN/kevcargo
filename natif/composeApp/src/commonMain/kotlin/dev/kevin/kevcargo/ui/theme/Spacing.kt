package dev.kevin.kevcargo.ui.theme

import androidx.compose.ui.unit.dp

/** Espacements (tokens) : jamais de valeur en dur dans les écrans. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
}

/** Tailles des éléments récurrents. Toute cible tactile fait au moins [touchTarget]. */
object Dimens {
    val touchTarget = 48.dp
    val buttonHeight = 52.dp
    val buttonHeightSmall = 48.dp

    /** Le gros bouton de l'accueil et de la victoire : au moins 240 × 60 dp. */
    val heroButtonHeight = 64.dp
    val heroButtonMinWidth = 240.dp
    val iconButton = 52.dp
    val icon = 24.dp
    val star = 18.dp
    val starBig = 44.dp
    val border = 1.dp
    val borderThick = 2.dp
    val contentMaxWidth = 560.dp
    val menuMaxWidth = 360.dp
    val cardRadius = 18.dp
    val dialogRadius = 26.dp
    val worldCardHeight = 132.dp
    val quaiTile = 72.dp
    val lanternBadge = 56.dp
    val container = 22.dp
    val stamp = 64.dp
    val boardMaxWidth = 640.dp
    val dpadKey = 56.dp
    val ghostHand = 44.dp
    val portHeight = 150.dp

    /** Place réservée au-dessus du gros bouton pour la prochaine récompense. */
    val rewardGap = 64.dp
    val worldThumb = 96.dp
    val boardMinCell = 18.dp
    val boardMaxCell = 84.dp

    /** Distance de glissé qui déclenche le premier pas : assez courte pour répondre tout de suite. */
    val swipeStart = 14.dp
    val introArt = 120.dp
    val toastMaxWidth = 420.dp
}
