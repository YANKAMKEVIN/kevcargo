package dev.kevin.kevcargo.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.kevin.kevcargo.resources.Res
import dev.kevin.kevcargo.resources.fraunces_extrabold
import dev.kevin.kevcargo.resources.fraunces_semibold
import dev.kevin.kevcargo.resources.nunito_bold
import dev.kevin.kevcargo.resources.nunito_extrabold
import dev.kevin.kevcargo.resources.nunito_regular
import org.jetbrains.compose.resources.Font

/** Typographie : Fraunces (titres) et Nunito (texte, chiffres), embarquées, comme sur le jeu web. */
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
)

@Composable
fun kevTypography(): KevTypography {
    val serif =
        FontFamily(
            Font(Res.font.fraunces_semibold, FontWeight.SemiBold),
            Font(Res.font.fraunces_extrabold, FontWeight.ExtraBold),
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
                fontFamily = serif,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 52.sp,
                lineHeight = 54.sp,
                color = KevColors.LanternLight,
            ),
        title = TextStyle(fontFamily = serif, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, color = KevColors.Foam),
        heading = TextStyle(fontFamily = serif, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, color = KevColors.Foam),
        quote =
            TextStyle(
                fontFamily = serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                lineHeight = 25.sp,
                color = KevColors.Foam,
            ),
        body =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = KevColors.Foam,
            ),
        bodySmall =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                color = KevColors.FoamDim,
            ),
        label =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 0.06.em,
                color = KevColors.LanternLight,
            ),
        button = TextStyle(fontFamily = sans, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = KevColors.Foam),
        hero = TextStyle(fontFamily = sans, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = KevColors.Ink),
        number = TextStyle(fontFamily = sans, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = KevColors.Foam),
        caption = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 12.sp, color = KevColors.FoamFaint),
    )
}

val LocalKevTypography = staticCompositionLocalOf<KevTypography> { error("KevcargoTheme absent") }
