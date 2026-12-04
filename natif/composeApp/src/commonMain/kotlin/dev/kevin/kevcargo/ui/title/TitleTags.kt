package dev.kevin.kevcargo.ui.title

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevcargo.presentation.title.PortSummary
import dev.kevin.kevcargo.presentation.title.TitleEvent
import dev.kevin.kevcargo.presentation.title.TitleUiState
import dev.kevin.kevcargo.resources.Res
import dev.kevin.kevcargo.resources.action_settings
import dev.kevin.kevcargo.resources.cargo_all_gone
import dev.kevin.kevcargo.resources.cargo_to_next
import dev.kevin.kevcargo.resources.lantern_light
import dev.kevin.kevcargo.resources.lantern_name
import dev.kevin.kevcargo.resources.lantern_state_lit
import dev.kevin.kevcargo.resources.lantern_state_unlit
import dev.kevin.kevcargo.resources.lantern_streak
import dev.kevin.kevcargo.resources.title_daily
import dev.kevin.kevcargo.resources.title_daily_done
import dev.kevin.kevcargo.resources.title_first_hint
import dev.kevin.kevcargo.resources.title_footnote
import dev.kevin.kevcargo.resources.title_load
import dev.kevin.kevcargo.resources.title_next
import dev.kevin.kevcargo.resources.title_port
import dev.kevin.kevcargo.resources.title_quai
import dev.kevin.kevcargo.resources.title_resume
import dev.kevin.kevcargo.resources.title_stars
import dev.kevin.kevcargo.resources.title_stars_description
import dev.kevin.kevcargo.resources.title_stowed
import dev.kevin.kevcargo.resources.title_stowed_none
import dev.kevin.kevcargo.ui.components.FreightTag
import dev.kevin.kevcargo.ui.components.KevIcons
import dev.kevin.kevcargo.ui.components.LanternBadge
import dev.kevin.kevcargo.ui.components.LocalUiFeedback
import dev.kevin.kevcargo.ui.components.RoundIconButton
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevTheme
import dev.kevin.kevcargo.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

// Ce qui se touche sur la porte du conteneur : les étiquettes de fret, la lanterne du jour, les réglages.
// Tout ce qu'elles disent vient du manifeste (Manifests.of), calculé depuis la sauvegarde.

/** L'étiquette jaune : « Charger » puis « Reprendre », et le quai qu'elle lance. */
@Composable
fun MainTag(
    state: TitleUiState,
    onEvent: (TitleEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val m = state.manifest
    FreightTag(
        stringResource(if (m.started) Res.string.title_resume else Res.string.title_load),
        stringResource(Res.string.title_next, m.quaiNumber, m.quaiName),
        { onEvent(TitleEvent.PlayClicked) },
        modifier.fillMaxWidth().testTag("jouer"),
        main = true,
    )
}

/** « Les quais » (le port et ses mondes) et le quai du jour, côte à côte ; absents au tout premier lancement. */
@Composable
fun SecondaryTags(
    state: TitleUiState,
    onEvent: (TitleEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val m = state.manifest
    val stowed =
        if (m.stowed == 0) {
            stringResource(Res.string.title_stowed_none, m.total)
        } else {
            pluralStringResource(Res.plurals.title_stowed, m.stowed, m.stowed, m.total)
        }
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        FreightTag(
            stringResource(Res.string.title_port),
            stowed,
            { onEvent(TitleEvent.PortClicked) },
            Modifier.weight(1f).testTag("port"),
            barcode = false,
        )
        FreightTag(
            stringResource(if (state.isDailyDone) Res.string.title_daily_done else Res.string.title_daily),
            stringResource(Res.string.title_quai, state.dailyNumber),
            { onEvent(TitleEvent.DailyClicked) },
            Modifier.weight(1f).testTag("quai-du-jour"),
            barcode = false,
        )
    }
}

/**
 * Sous les étiquettes : les étoiles et la prochaine récompense (le départ du cargo), ou, au tout premier
 * soir, le geste à faire. Puis la mention, discrète.
 */
@Composable
fun TitleFooter(
    state: TitleUiState,
    modifier: Modifier = Modifier,
) {
    val m = state.manifest
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        if (state.isFirstLaunch) {
            Text(stringResource(Res.string.title_first_hint).uppercase(), style = KevTheme.type.mono)
        } else {
            val stars = stringResource(Res.string.title_stars_description, m.stars, m.maxStars)
            Text(
                stringResource(Res.string.title_stars, m.stars, m.maxStars),
                style = KevTheme.type.mono,
                modifier = Modifier.testTag("etoiles").clearAndSetSemantics { contentDescription = stars },
            )
            Text(cargoProgressText(state.port).uppercase(), style = KevTheme.type.mono, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Text(
            stringResource(Res.string.title_footnote, state.version),
            style =
                KevTheme.type.caption.copy(
                    color =
                        KevTheme.type.mono.color
                            .copy(alpha = FOOT),
                ),
        )
    }
}

@Composable
fun cargoProgressText(port: PortSummary): String =
    port.destination?.let { pluralStringResource(Res.plurals.cargo_to_next, port.toNext, port.toNext, it) }
        ?: stringResource(Res.string.cargo_all_gone)

/** Les réglages : une petite étiquette carrée, en haut de la porte. */
@Composable
fun SettingsTag(
    onEvent: (TitleEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    RoundIconButton(
        KevIcons.Settings,
        stringResource(Res.string.action_settings),
        { onEvent(TitleEvent.SettingsClicked) },
        modifier.testTag("reglages"),
    )
}

/** Le rituel du jour : toucher la lanterne du port l'allume et prolonge la série. */
@Composable
fun StreakLantern(
    state: TitleUiState,
    onEvent: (TitleEvent) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val feedback = LocalUiFeedback.current
    val label = stringResource(Res.string.lantern_light)
    // Une fois allumée, la lanterne n'invite plus à l'allumer : le lecteur d'écran dit ce qu'elle est.
    val name = if (state.canLight) label else stringResource(Res.string.lantern_name)
    val lit = stringResource(if (state.canLight) Res.string.lantern_state_unlit else Res.string.lantern_state_lit)
    val streak = pluralStringResource(Res.plurals.lantern_streak, state.streak, state.streak)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        modifier =
            modifier
                .defaultMinSize(minWidth = Dimens.touchTarget, minHeight = Dimens.touchTarget)
                .clickable(remember { MutableInteractionSource() }, indication = null, enabled = state.canLight, role = Role.Button) {
                    feedback()
                    onEvent(TitleEvent.LanternClicked)
                }.semantics(mergeDescendants = true) {
                    contentDescription = name
                    stateDescription = "$lit, $streak"
                }.testTag("lanterne"),
    ) {
        LanternBadge(lit = !state.canLight, calling = state.canLight)
        if (!compact) {
            Text(
                (if (state.canLight) label else streak).uppercase(),
                style = KevTheme.type.mono,
                maxLines = 2,
                modifier = Modifier.padding(end = Spacing.xs),
            )
        }
    }
}

private const val FOOT = 0.75f
