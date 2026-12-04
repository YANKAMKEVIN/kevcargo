package dev.kevin.kevcargo.ui.quais

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevcargo.presentation.quais.QuaiTileUiState
import dev.kevin.kevcargo.presentation.quais.QuaisEvent
import dev.kevin.kevcargo.presentation.quais.QuaisUiState
import dev.kevin.kevcargo.presentation.quais.QuaisViewModel
import dev.kevin.kevcargo.resources.Res
import dev.kevin.kevcargo.resources.quai_description
import dev.kevin.kevcargo.resources.quai_state_in_progress
import dev.kevin.kevcargo.resources.quai_state_locked
import dev.kevin.kevcargo.resources.quai_state_next
import dev.kevin.kevcargo.resources.quai_state_stars
import dev.kevin.kevcargo.resources.quais_subtitle
import dev.kevin.kevcargo.resources.stars_description
import dev.kevin.kevcargo.ui.components.GameCard
import dev.kevin.kevcargo.ui.components.KevIcons
import dev.kevin.kevcargo.ui.components.MenuScaffold
import dev.kevin.kevcargo.ui.components.StarRow
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevColors
import dev.kevin.kevcargo.ui.theme.KevTheme
import dev.kevin.kevcargo.ui.theme.KevcargoTheme
import dev.kevin.kevcargo.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun QuaisScreen(
    world: Int,
    viewModel: QuaisViewModel = koinViewModel { parametersOf(world) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    QuaisScreenContent(state, viewModel::onEvent)
}

/** Les quais d'un monde : une tuile par quai, avec son numéro, ses étoiles ou son cadenas. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuaisScreenContent(
    state: QuaisUiState,
    onEvent: (QuaisEvent) -> Unit,
) {
    MenuScaffold(
        title = state.name,
        onBack = { onEvent(QuaisEvent.BackClicked) },
        tag = "ecran-quais",
        subtitle = stringResource(Res.string.quais_subtitle, state.hour, state.done, state.tiles.size),
    ) {
        Text(state.tagline, style = KevTheme.type.quote, modifier = Modifier.fillMaxWidth())
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            state.tiles.forEach { tile -> QuaiTile(tile) { onEvent(QuaisEvent.QuaiClicked(tile.id)) } }
        }
    }
}

@Composable
private fun QuaiTile(
    tile: QuaiTileUiState,
    onClick: () -> Unit,
) {
    val description = stringResource(Res.string.quai_description, tile.number, tile.name)
    val status =
        when {
            !tile.isUnlocked -> stringResource(Res.string.quai_state_locked)
            tile.isInProgress -> stringResource(Res.string.quai_state_in_progress)
            tile.isDone -> pluralStringResource(Res.plurals.quai_state_stars, tile.stars, tile.stars)
            tile.isNext -> stringResource(Res.string.quai_state_next)
            else -> ""
        }
    GameCard(
        onClick = onClick,
        band =
            when {
                tile.isDone -> KevColors.Hazard
                tile.isNext || tile.isInProgress -> KevColors.Sheet
                else -> KevColors.Tar
            },
        enabled = tile.isUnlocked,
        modifier =
            Modifier
                .width(Dimens.quaiTile + Spacing.xl)
                .alpha(if (tile.isUnlocked) 1f else LOCKED_ALPHA)
                .testTag("quai-${tile.id}")
                .clearAndSetSemantics {
                    contentDescription = description
                    stateDescription = status
                    role = Role.Button
                    // Le nettoyage efface aussi l'action et l'état de la carte : on les redonne au lecteur d'écran.
                    if (!tile.isUnlocked) disabled()
                    if (tile.isUnlocked) {
                        onClick {
                            onClick()
                            true
                        }
                    }
                },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(top = Dimens.tileTop + Spacing.s, bottom = Spacing.s, start = Spacing.xs, end = Spacing.xs),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(tile.number.toString(), style = KevTheme.type.title.copy(fontSize = KevTheme.type.title.fontSize * NUMBER_SCALE))
            if (tile.isUnlocked) {
                StarRow(tile.stars, pluralStringResource(Res.plurals.stars_description, tile.stars, tile.stars), size = Dimens.star)
            } else {
                Box(Modifier.size(Dimens.star), contentAlignment = Alignment.Center) {
                    Icon(KevIcons.Lock, contentDescription = null, tint = KevColors.LabelMuted, modifier = Modifier.size(Dimens.star))
                }
            }
            Text(
                tile.name,
                style = KevTheme.type.caption,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private const val LOCKED_ALPHA = 0.5f
private const val NUMBER_SCALE = 1.2f

@Preview
@Composable
private fun QuaisScreenPreview() {
    KevcargoTheme {
        QuaisScreenContent(
            QuaisUiState(
                world = 1,
                name = "Le Quai des Lanternes",
                hour = "18 h 40",
                tagline = "Le dernier cargo part à l’aube.",
                tiles =
                    List(12) {
                        QuaiTileUiState("1-${it + 1}", it + 11, "Cordages", if (it < 3) 3 - it else 0, it < 3, it < 6, it == 3, false)
                    },
                done = 3,
            ),
            onEvent = {},
        )
    }
}
