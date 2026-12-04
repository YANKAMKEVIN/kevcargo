package dev.kevin.kevcargo.ui.title

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevcargo.domain.model.Progress
import dev.kevin.kevcargo.domain.progress.Manifests
import dev.kevin.kevcargo.presentation.title.PortSummary
import dev.kevin.kevcargo.presentation.title.TitleEvent
import dev.kevin.kevcargo.presentation.title.TitleUiState
import dev.kevin.kevcargo.presentation.title.TitleViewModel
import dev.kevin.kevcargo.ui.components.HazardStripe
import dev.kevin.kevcargo.ui.components.corrugated
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevcargoTheme
import dev.kevin.kevcargo.ui.theme.Spacing
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TitleScreen(viewModel: TitleViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TitleScreenContent(state, viewModel::onEvent)
}

/**
 * L'accueil : la porte d'un conteneur. Tôle ondulée orange, code du conteneur, KEV / CARGO au pochoir,
 * bande de danger, plaque du port avec son heure, puis une ouverture découpée dans la tôle sur le quai où le
 * jeune docker pousse sa caisse. Les étiquettes de fret se collent dessous ; la jaune (charger, reprendre)
 * tombe aux trois quarts de la hauteur, sous le pouce. Téléphone couché : la porte à gauche, les étiquettes
 * à droite.
 */
@Composable
fun TitleScreenContent(
    state: TitleUiState,
    onEvent: (TitleEvent) -> Unit,
) {
    val rise = remember { Animatable(if (state.reducedMotion) 1f else 0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, tween(RISE_MS)) }
    val title =
        Modifier.graphicsLayer {
            alpha = rise.value
            translationY = (1 - rise.value) * RISE_PX
        }
    BoxWithConstraints(Modifier.fillMaxSize().corrugated().testTag("ecran-titre")) {
        val lying = maxWidth > maxHeight && maxHeight < Dimens.doorLying
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            if (lying) LyingDoor(state, onEvent, title) else StandingDoor(state, onEvent, title)
        }
    }
}

/** Téléphone debout : la porte de haut en bas ; sous l'étiquette jaune, une part fixe de la hauteur. */
@Composable
private fun StandingDoor(
    state: TitleUiState,
    onEvent: (TitleEvent) -> Unit,
    title: Modifier,
) {
    BoxWithConstraints(Modifier.widthIn(max = Dimens.doorMaxWidth).fillMaxSize()) {
        val lower = maxHeight * LOWER_SHARE
        Column(Modifier.fillMaxSize().padding(horizontal = Spacing.l)) {
            Spacer(Modifier.height(Spacing.s))
            DoorTop(state, onEvent)
            Box(Modifier.fillMaxWidth()) {
                StencilTitle(title)
                ContainerCode(Modifier.align(Alignment.TopEnd).padding(top = Spacing.s))
            }
            Spacer(Modifier.height(Spacing.s))
            HazardStripe(Modifier.bleed(Spacing.l).height(Dimens.hazardStripe))
            Spacer(Modifier.height(Spacing.m))
            PortPlate(state.manifest, state.reducedMotion, Modifier.fillMaxWidth())
            Spacer(Modifier.height(Spacing.m))
            Opening(Modifier.weight(1f).fillMaxWidth().testTag("ouverture"))
            Spacer(Modifier.height(Spacing.m))
            MainTag(state, onEvent)
            Column(Modifier.fillMaxWidth().heightIn(min = lower)) {
                Spacer(Modifier.height(Spacing.m))
                if (!state.isFirstLaunch) SecondaryTags(state, onEvent)
                Spacer(Modifier.height(Spacing.s))
                TitleFooter(state)
            }
        }
    }
}

/** Téléphone couché : titre, bande, plaque et ouverture à gauche ; les étiquettes défilent à droite. */
@Composable
private fun LyingDoor(
    state: TitleUiState,
    onEvent: (TitleEvent) -> Unit,
    title: Modifier,
) {
    Row(
        Modifier.widthIn(max = Dimens.doorWideMaxWidth).fillMaxSize().padding(horizontal = Spacing.l, vertical = Spacing.m),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
    ) {
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            ContainerCode(Modifier.align(Alignment.End), inline = true)
            StencilTitle(title, stacked = false, max = LYING_TITLE)
            HazardStripe(Modifier.fillMaxWidth().height(Dimens.hazardBand * 2))
            PortPlate(state.manifest, state.reducedMotion, Modifier.fillMaxWidth())
            Opening(Modifier.weight(1f).fillMaxWidth().testTag("ouverture"))
        }
        Column(
            Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
        ) {
            DoorTop(state, onEvent)
            MainTag(state, onEvent)
            if (!state.isFirstLaunch) SecondaryTags(state, onEvent)
            TitleFooter(state)
        }
    }
}

/** Le haut de la porte : la lanterne du jour (après le premier quai) et les réglages. */
@Composable
private fun DoorTop(
    state: TitleUiState,
    onEvent: (TitleEvent) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        if (state.isFirstLaunch) Spacer(Modifier.weight(1f)) else StreakLantern(state, onEvent, Modifier.weight(1f))
        SettingsTag(onEvent)
    }
}

/** La bande de danger court d'un bord à l'autre de la tôle, par-delà la marge [by] de la porte. */
private fun Modifier.bleed(by: Dp): Modifier =
    layout { measurable, constraints ->
        val extra = by.roundToPx()
        val width = constraints.maxWidth + 2 * extra
        val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
    }

private const val RISE_MS = 500
private const val RISE_PX = 40f

/** Part de la hauteur laissée sous l'étiquette jaune : son centre tombe vers 75 % de l'écran. */
private const val LOWER_SHARE = 0.2f
private val LYING_TITLE = 46.sp

@Preview
@Composable
private fun TitleScreenPreview() {
    KevcargoTheme {
        Box {
            TitleScreenContent(
                TitleUiState(
                    quaiNumber = 14,
                    quaiName = "Cordages",
                    isFirstLaunch = false,
                    port = PortSummary(onDeck = 3, toNext = 7, cargo = "L’Étoile du Wouri", destination = "Dakar", departed = 1),
                    streak = 3,
                    version = "1.2.0",
                    manifest = Manifests.of(Progress()),
                ),
                onEvent = {},
            )
        }
    }
}
