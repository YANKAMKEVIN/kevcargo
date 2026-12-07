package dev.kevin.kevcargo.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Palette de la direction artistique « la porte du conteneur » : tôle ondulée orange, jaune de danger,
 * étiquettes de fret blanc cassé et plaques marine, posées sur la nuit du port (bleus profonds, écume,
 * lumière des lanternes). Une seule couleur d'action : le jaune de danger.
 */
object KevColors {
    val Deep = Color(0xFF0A1024)
    val Night = Color(0xFF101833)
    val Night2 = Color(0xFF1B2340)
    val Panel = Color(0xFF232D52)
    val PanelLight = Color(0xFF34406E)
    val Sea = Color(0xFF2E4A6B)
    val Lantern = Color(0xFFFFC63A)
    val LanternLight = Color(0xFFFFE08A)
    val LanternDeep = Color(0xFFE09A22)
    val Foam = Color(0xFFF4EFE3)
    val FoamDim = Color(0xC7F4EFE3)
    val FoamFaint = Color(0x8CF4EFE3)
    val Teal = Color(0xFF7FF0D0)
    val Coral = Color(0xFFFF8A75)
    val Ink = Color(0xFF2A1D08)
    val Scrim = Color(0xC7070B1C)
    val Transparent = Color.Transparent

    /** La tôle ondulée du conteneur et l'ombre de ses ondes. */
    val Sheet = Color(0xFFC4472D)
    val SheetShade = Color(0xFF7E2A18)
    val Rust = Color(0xFF461C0A)

    /** Le jaune de la bande de danger, de l'étiquette principale et de l'heure du port. */
    val Hazard = Color(0xFFF4C20D)
    val Tar = Color(0xFF111111)

    /** La plaque du port, les compteurs, le message flottant. */
    val Navy = Color(0xFF0E1A2B)

    /** Le papier des étiquettes et des bordereaux, et son encre. */
    val Label = Color(0xFFF7F5EE)
    val LabelInk = Color(0xFF111111)
    val LabelMuted = Color(0xFF55524A)

    /** L'ombre dure, décalée, que jette une étiquette collée. */
    val HardShadow = Color(0x6B000000)
}
