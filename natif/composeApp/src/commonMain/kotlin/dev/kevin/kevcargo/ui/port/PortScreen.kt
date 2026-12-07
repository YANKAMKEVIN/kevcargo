package dev.kevin.kevcargo.ui.port

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevcargo.presentation.port.PortEvent
import dev.kevin.kevcargo.presentation.port.PortUiState
import dev.kevin.kevcargo.presentation.port.PortViewModel
import dev.kevin.kevcargo.presentation.port.StampUiState
import dev.kevin.kevcargo.presentation.port.WorldCardUiState
import dev.kevin.kevcargo.presentation.title.PortSummary
import dev.kevin.kevcargo.resources.Res
import dev.kevin.kevcargo.resources.cargo_deck_description
import dev.kevin.kevcargo.resources.port_cargo
import dev.kevin.kevcargo.resources.port_stamps
import dev.kevin.kevcargo.resources.port_stars
import dev.kevin.kevcargo.resources.port_title
import dev.kevin.kevcargo.resources.port_worlds
import dev.kevin.kevcargo.resources.stamp_earned
import dev.kevin.kevcargo.resources.stamp_missing
import dev.kevin.kevcargo.resources.world_locked
import dev.kevin.kevcargo.resources.world_locked_after
import dev.kevin.kevcargo.resources.world_locked_state
import dev.kevin.kevcargo.resources.world_progress
import dev.kevin.kevcargo.ui.components.CargoShip
import dev.kevin.kevcargo.ui.components.GameCard
import dev.kevin.kevcargo.ui.components.KevIcons
import dev.kevin.kevcargo.ui.components.MenuScaffold
import dev.kevin.kevcargo.ui.components.Panel
import dev.kevin.kevcargo.ui.components.worldArt
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevColors
import dev.kevin.kevcargo.ui.theme.KevTheme
import dev.kevin.kevcargo.ui.theme.KevcargoTheme
import dev.kevin.kevcargo.ui.theme.Spacing
import dev.kevin.kevcargo.ui.title.cargoProgressText
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PortScreen(viewModel: PortViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PortScreenContent(state, viewModel::onEvent)
}

/** Le port : le cargo qu'on charge quai après quai, les tampons des destinations, puis les mondes de la nuit. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PortScreenContent(
    state: PortUiState,
    onEvent: (PortEvent) -> Unit,
) {
    MenuScaffold(
        title = stringResource(Res.string.port_title),
        onBack = { onEvent(PortEvent.BackClicked) },
        tag = "ecran-port",
        subtitle = stringResource(Res.string.port_stars, state.stars, state.maxStars),
    ) {
        Dock(state.port)
        SectionLabel(stringResource(Res.string.port_stamps))
        // Les tampons passent à la ligne : aucun nom de destination n'est coupé au bord de l'écran.
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            state.stamps.forEach { Stamp(it) }
        }
        SectionLabel(stringResource(Res.string.port_worlds))
        state.worlds.forEach { w -> WorldCard(w) { onEvent(PortEvent.WorldClicked(w.id)) } }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = KevTheme.type.label, modifier = Modifier.fillMaxWidth().padding(top = Spacing.s))
}

@Composable
private fun Dock(port: PortSummary) {
    Panel(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            port.cargo?.let { Text(stringResource(Res.string.port_cargo, it, port.destination.orEmpty()), style = KevTheme.type.heading) }
            CargoShip(
                port.onDeck,
                pluralStringResource(Res.plurals.cargo_deck_description, port.onDeck, port.onDeck, port.size),
                Modifier.fillMaxWidth().height(Dimens.portHeight).testTag("cargo"),
            )
            Text(cargoProgressText(port), style = KevTheme.type.body)
        }
    }
}

/** Tampon de destination : plein avec une ancre quand le cargo est parti, en pointillés sinon. */
@Composable
private fun Stamp(stamp: StampUiState) {
    val state = stringResource(if (stamp.isEarned) Res.string.stamp_earned else Res.string.stamp_missing)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        modifier =
            Modifier
                .width(Dimens.stamp + Spacing.xl)
                .testTag("tampon-${stamp.rank}")
                .clearAndSetSemantics {
                    contentDescription = stamp.destination
                    stateDescription = state
                },
    ) {
        Box(
            Modifier
                .size(Dimens.stamp)
                .clip(CircleShape)
                .background(if (stamp.isEarned) KevColors.Lantern else Color.Transparent)
                .border(
                    Dimens.borderThick,
                    if (stamp.isEarned) KevColors.LanternLight else KevColors.Foam.copy(alpha = 0.35f),
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (stamp.isEarned) KevIcons.Anchor else KevIcons.Lock,
                contentDescription = null,
                tint = if (stamp.isEarned) KevColors.Ink else KevColors.FoamFaint,
                modifier = Modifier.size(Dimens.icon),
            )
        }
        Text(
            stamp.destination,
            style = KevTheme.type.caption.copy(color = if (stamp.isEarned) KevColors.Foam else KevColors.FoamFaint),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun WorldCard(
    world: WorldCardUiState,
    onClick: () -> Unit,
) {
    // Un chapitre dont le précédent est encore fermé ne compte pas de quais : il attend son tour.
    val locked =
        world.afterWorld?.let { stringResource(Res.string.world_locked_after, it) }
            ?: pluralStringResource(Res.plurals.world_locked, world.toUnlock, world.toUnlock)
    val lockedState = stringResource(Res.string.world_locked_state)
    GameCard(
        onClick = onClick,
        band = if (world.isUnlocked) Color(world.accent) else KevColors.Tar,
        enabled = world.isUnlocked,
        modifier =
            Modifier
                .fillMaxWidth()
                .height(Dimens.worldCardHeight)
                .testTag("monde-${world.id}")
                .semantics { if (!world.isUnlocked) stateDescription = lockedState },
    ) {
        Row(Modifier.fillMaxHeight()) {
            Image(
                painterResource(worldArt(world.id)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .padding(
                            top = Dimens.tileTop,
                        ).width(Dimens.worldThumb)
                        .fillMaxHeight()
                        .alpha(if (world.isUnlocked) 1f else LOCKED_ALPHA),
            )
            Column(
                Modifier
                    .weight(
                        1f,
                    ).fillMaxHeight()
                    .padding(start = Spacing.m, end = Spacing.m, top = Dimens.tileTop + Spacing.xs, bottom = Spacing.s),
                verticalArrangement = Arrangement.spacedBy(Spacing.xxs, Alignment.CenterVertically),
            ) {
                Text(world.hour, style = KevTheme.type.label)
                Text(world.name, style = KevTheme.type.heading)
                if (world.isUnlocked) {
                    Text(
                        stringResource(Res.string.world_progress, world.done, world.total, world.stars, world.maxStars),
                        style = KevTheme.type.bodySmall,
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Icon(KevIcons.Lock, contentDescription = null, tint = KevColors.LabelMuted, modifier = Modifier.size(Dimens.star))
                        Text(locked, style = KevTheme.type.bodySmall)
                    }
                }
            }
        }
    }
}

private const val LOCKED_ALPHA = 0.35f

@Preview
@Composable
private fun PortScreenPreview() {
    KevcargoTheme {
        PortScreenContent(
            PortUiState(
                port = PortSummary(onDeck = 4, toNext = 6, cargo = "La Mouette", destination = "Douala"),
                stamps = listOf(StampUiState(1, "La Mouette", "Douala", true), StampUiState(2, "L’Étoile du Wouri", "Dakar", false)),
                worlds =
                    listOf(
                        WorldCardUiState(0, "L’embauche", "17 h 55", "", 10, 10, 28, 30, true, 0, 0xFFFFE08A),
                        WorldCardUiState(1, "Le Quai des Lanternes", "18 h 40", "", 0, 12, 0, 36, false, 3, 0xFFFFCF6B),
                    ),
                stars = 28,
                maxStars = 210,
            ),
            onEvent = {},
        )
    }
}
