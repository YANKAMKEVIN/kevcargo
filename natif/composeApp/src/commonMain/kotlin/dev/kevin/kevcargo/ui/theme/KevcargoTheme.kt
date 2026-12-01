package dev.kevin.kevcargo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : la nuit du port, la lumière des lanternes, typographie embarquée. */
@Composable
fun KevcargoTheme(content: @Composable () -> Unit) {
    val scheme =
        darkColorScheme(
            primary = KevColors.Lantern,
            onPrimary = KevColors.Ink,
            secondary = KevColors.Teal,
            onSecondary = KevColors.Ink,
            tertiary = KevColors.Sea,
            background = KevColors.Night,
            onBackground = KevColors.Foam,
            surface = KevColors.Night2,
            onSurface = KevColors.Foam,
            surfaceVariant = KevColors.Panel,
            onSurfaceVariant = KevColors.FoamDim,
            outline = KevColors.LanternDeep,
            error = KevColors.Coral,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalKevTypography provides kevTypography(), content = content)
    }
}

/** Accès court aux styles du jeu : `KevTheme.type.title`. */
object KevTheme {
    val type: KevTypography
        @Composable @ReadOnlyComposable
        get() = LocalKevTypography.current
}
