package dev.kevin.kevcargo.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import dev.kevin.kevcargo.presentation.game.GameUiState
import dev.kevin.kevcargo.resources.Res
import dev.kevin.kevcargo.resources.action_menu
import dev.kevin.kevcargo.resources.hud_best
import dev.kevin.kevcargo.resources.hud_lanterns
import dev.kevin.kevcargo.resources.hud_lanterns_description
import dev.kevin.kevcargo.resources.hud_moves
import dev.kevin.kevcargo.resources.title_quai
import dev.kevin.kevcargo.ui.components.KevIcons
import dev.kevin.kevcargo.ui.components.LanternBadge
import dev.kevin.kevcargo.ui.components.Panel
import dev.kevin.kevcargo.ui.components.RoundIconButton
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevTheme
import dev.kevin.kevcargo.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * En-tête de partie : menu, numéro et nom du quai au pochoir, puis les compteurs sur leur plaque marine au
 * filet jaune : lanternes allumées (icône et chiffres) et pas joués.
 */
@Composable
fun GameHud(
    state: GameUiState,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        RoundIconButton(KevIcons.Menu, stringResource(Res.string.action_menu), onMenu, Modifier.testTag("menu"))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(Res.string.title_quai, state.def.number).uppercase(),
                style = KevTheme.type.label,
                modifier = Modifier.semantics { heading() },
            )
            // Deux lignes au besoin : « Premier geste » ou « Chassé-croisé » ne sont plus coupés sur un petit téléphone.
            Text(
                state.def.name,
                style = KevTheme.type.heading.copy(fontSize = HUD_NAME),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val lanterns = pluralStringResource(Res.plurals.hud_lanterns_description, state.covered, state.covered, state.goals)
        Panel(Modifier.testTag("lanternes").clearAndSetSemantics { contentDescription = lanterns }) {
            Row(
                Modifier.padding(start = Spacing.m + Dimens.plateEdge, end = Spacing.m, top = Spacing.xs, bottom = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                LanternBadge(
                    lit = state.covered == state.goals && state.goals > 0,
                    modifier = Modifier.size(Dimens.icon),
                    size = Dimens.icon,
                )
                Text(stringResource(Res.string.hud_lanterns, state.covered, state.goals), style = KevTheme.type.number)
            }
        }
        Panel(Modifier.testTag("pas")) {
            Column(
                Modifier.padding(start = Spacing.s + Dimens.plateEdge, end = Spacing.s, top = Spacing.xxs, bottom = Spacing.xxs),
                horizontalAlignment = Alignment.End,
            ) {
                Text(pluralStringResource(Res.plurals.hud_moves, state.moves, state.moves), style = KevTheme.type.number)
                state.best?.let { Text(stringResource(Res.string.hud_best, it).uppercase(), style = KevTheme.type.caption) }
            }
        }
    }
}

/** Le nom du quai au pochoir, assez petit pour tenir sur deux lignes à côté des compteurs. */
private val HUD_NAME = 17.sp
