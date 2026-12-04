package dev.kevin.kevcargo.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.kevin.kevcargo.resources.Res
import dev.kevin.kevcargo.resources.ibm_plex_mono_bold
import dev.kevin.kevcargo.resources.ibm_plex_mono_medium
import dev.kevin.kevcargo.resources.nunito_bold
import dev.kevin.kevcargo.resources.nunito_extrabold
import dev.kevin.kevcargo.resources.nunito_regular
import dev.kevin.kevcargo.resources.saira_stencil_one
import org.jetbrains.compose.resources.Font

/**
 * Typographie de la porte du conteneur, embarquée comme sur le jeu web : Saira Stencil One pour ce qui est
 * peint au pochoir (titre, noms, heure, chiffres), IBM Plex Mono pour ce qui est imprimé (étiquettes,
 * codes, compteurs), Nunito pour les phrases à lire.
 */
@Immutable
data class KevTypography(
    val display: TextStyle,
    val title: TextStyle,
    val heading: TextStyle,
    val quote: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
    val label: TextStyle,
    val button: TextStyle,
    val hero: TextStyle,
    val number: TextStyle,
    val caption: TextStyle,
    /** Texte imprimé en capitales : code du conteneur, plaque, ligne des étoiles. */
    val mono: TextStyle,
    /** Nom d'une étiquette de fret et sa ligne de manifeste. */
    val tag: TextStyle,
    val tagLine: TextStyle,
    /** L'heure du port, en afficheur jaune. */
    val clock: TextStyle,
)

@Composable
fun kevTypography(): KevTypography {
    val stencil = FontFamily(Font(Res.font.saira_stencil_one, FontWeight.Normal))
    val mono =
        FontFamily(
            Font(Res.font.ibm_plex_mono_medium, FontWeight.Medium),
            Font(Res.font.ibm_plex_mono_bold, FontWeight.Bold),
        )
    val sans =
        FontFamily(
            Font(Res.font.nunito_regular, FontWeight.Normal),
            Font(Res.font.nunito_bold, FontWeight.Bold),
            Font(Res.font.nunito_extrabold, FontWeight.ExtraBold),
        )
    return KevTypography(
        display =
            TextStyle(
                fontFamily = stencil,
                fontSize = 72.sp,
                letterSpacing = 0.01.em,
                color = Color.White,
            ),
        title = TextStyle(fontFamily = stencil, fontSize = 27.sp, lineHeight = 29.sp, color = KevColors.Foam),
        heading = TextStyle(fontFamily = stencil, fontSize = 21.sp, lineHeight = 23.sp, color = KevColors.Foam),
        quote = sansStyle(sans, FontWeight.Bold, 17, 24, KevColors.Foam),
        body = sansStyle(sans, FontWeight.Normal, 16, 22, KevColors.Foam),
        bodySmall = sansStyle(sans, FontWeight.Normal, 14, 19, KevColors.FoamDim),
        label = monoStyle(mono, FontWeight.Bold, 12, KevColors.Hazard),
        button = monoStyle(mono, FontWeight.Bold, 15, KevColors.LabelInk),
        hero = TextStyle(fontFamily = stencil, fontSize = 27.sp, lineHeight = 27.sp, color = KevColors.LabelInk),
        number = TextStyle(fontFamily = stencil, fontSize = 20.sp, color = KevColors.Foam),
        caption = monoStyle(mono, FontWeight.Medium, 11, KevColors.FoamFaint),
        mono = monoStyle(mono, FontWeight.Bold, 12, Color.White),
        tag = monoStyle(mono, FontWeight.Bold, 16, KevColors.LabelInk),
        tagLine = monoStyle(mono, FontWeight.Medium, 11, KevColors.LabelInk),
        clock = TextStyle(fontFamily = stencil, fontSize = 27.sp, lineHeight = 27.sp, color = KevColors.Hazard),
    )
}

private fun sansStyle(
    family: FontFamily,
    weight: FontWeight,
    size: Int,
    line: Int,
    color: Color,
) = TextStyle(fontFamily = family, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, color = color)

private fun monoStyle(
    family: FontFamily,
    weight: FontWeight,
    size: Int,
    color: Color,
) = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = (size * MONO_LINE).sp,
    letterSpacing = 0.04.em,
    color = color,
)

/** Les mêmes styles imprimés sur le papier d'un bordereau : encre noire, notes en gris. */
fun KevTypography.onPaper(): KevTypography =
    copy(
        display = display.copy(color = KevColors.LabelInk),
        title = title.copy(color = KevColors.LabelInk),
        heading = heading.copy(color = KevColors.LabelInk),
        quote = quote.copy(color = KevColors.LabelInk),
        body = body.copy(color = KevColors.LabelInk),
        bodySmall = bodySmall.copy(color = KevColors.LabelMuted),
        label = label.copy(color = KevColors.SheetShade),
        number = number.copy(color = KevColors.LabelInk),
        caption = caption.copy(color = KevColors.LabelMuted),
        mono = mono.copy(color = KevColors.LabelInk),
    )

/** Le contenu posé sur du papier (bordereau, tuile) : ses textes passent à l'encre. */
@Composable
fun OnPaper(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalKevTypography provides LocalKevTypography.current.onPaper(),
        LocalOnPaper provides true,
        content = content,
    )
}

val LocalKevTypography = staticCompositionLocalOf<KevTypography> { error("KevcargoTheme absent") }

/** Vrai quand le contenu est imprimé sur papier : les icônes et étoiles passent à l'encre. */
val LocalOnPaper = staticCompositionLocalOf { false }

private const val MONO_LINE = 1.3f
