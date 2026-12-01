package dev.kevin.kevcargo.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevcargo.presentation.settings.SettingsEvent
import dev.kevin.kevcargo.presentation.settings.SettingsUiState
import dev.kevin.kevcargo.presentation.settings.SettingsViewModel
import dev.kevin.kevcargo.resources.Res
import dev.kevin.kevcargo.resources.percent
import dev.kevin.kevcargo.resources.settings_dpad
import dev.kevin.kevcargo.resources.settings_haptics
import dev.kevin.kevcargo.resources.settings_music
import dev.kevin.kevcargo.resources.settings_reduced_motion
import dev.kevin.kevcargo.resources.settings_reset
import dev.kevin.kevcargo.resources.settings_reset_confirm
import dev.kevin.kevcargo.resources.settings_sfx
import dev.kevin.kevcargo.resources.settings_title
import dev.kevin.kevcargo.resources.switch_off
import dev.kevin.kevcargo.resources.switch_on
import dev.kevin.kevcargo.resources.title_footnote
import dev.kevin.kevcargo.ui.components.AppButton
import dev.kevin.kevcargo.ui.components.ButtonStyle
import dev.kevin.kevcargo.ui.components.LocalUiFeedback
import dev.kevin.kevcargo.ui.components.MenuScaffold
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevColors
import dev.kevin.kevcargo.ui.theme.KevTheme
import dev.kevin.kevcargo.ui.theme.KevcargoTheme
import dev.kevin.kevcargo.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsScreenContent(state, viewModel::onEvent)
}

@Composable
fun SettingsScreenContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    MenuScaffold(
        title = stringResource(Res.string.settings_title),
        onBack = { onEvent(SettingsEvent.BackClicked) },
        tag = "ecran-reglages",
    ) {
        Volume(stringResource(Res.string.settings_music), state.music, "musique") { onEvent(SettingsEvent.MusicChanged(it)) }
        Volume(stringResource(Res.string.settings_sfx), state.sfx, "effets") { onEvent(SettingsEvent.SfxChanged(it)) }
        Toggle(stringResource(Res.string.settings_haptics), state.haptics, "vibrations") { onEvent(SettingsEvent.HapticsToggled) }
        Toggle(stringResource(Res.string.settings_dpad), state.dpad, "fleches") { onEvent(SettingsEvent.DpadToggled) }
        Toggle(stringResource(Res.string.settings_reduced_motion), state.reducedMotion, "animation-reduite") {
            onEvent(SettingsEvent.ReducedMotionToggled)
        }
        AppButton(
            stringResource(if (state.isResetArmed) Res.string.settings_reset_confirm else Res.string.settings_reset),
            { onEvent(SettingsEvent.ResetClicked) },
            Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth().testTag("effacer"),
            if (state.isResetArmed) ButtonStyle.NORMAL else ButtonStyle.GHOST,
        )
        Text(stringResource(Res.string.title_footnote, state.version), style = KevTheme.type.caption)
    }
}

@Composable
private fun Volume(
    label: String,
    value: Float,
    tag: String,
    onChange: (Float) -> Unit,
) {
    val percent = stringResource(Res.string.percent, (value * 100).roundToInt())
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = KevTheme.type.body)
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..1f,
            steps = STEPS,
            colors =
                SliderDefaults.colors(
                    thumbColor = KevColors.LanternLight,
                    activeTrackColor = KevColors.Lantern,
                    inactiveTrackColor = KevColors.PanelLight,
                    activeTickColor = KevColors.Transparent,
                    inactiveTickColor = KevColors.Transparent,
                ),
            modifier =
                Modifier.testTag("curseur-$tag").semantics {
                    contentDescription = label
                    stateDescription = percent
                },
        )
    }
}

@Composable
private fun Toggle(
    label: String,
    checked: Boolean,
    tag: String,
    onToggle: () -> Unit,
) {
    val feedback = LocalUiFeedback.current
    val status = stringResource(if (checked) Res.string.switch_on else Res.string.switch_off)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = Dimens.touchTarget)
                .toggleable(checked, role = Role.Switch) {
                    feedback()
                    onToggle()
                }.semantics { stateDescription = status }
                .testTag("interrupteur-$tag"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Text(label, style = KevTheme.type.body, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors =
                SwitchDefaults.colors(
                    checkedThumbColor = KevColors.Ink,
                    checkedTrackColor = KevColors.Lantern,
                    uncheckedThumbColor = KevColors.FoamDim,
                    uncheckedTrackColor = KevColors.Panel,
                    uncheckedBorderColor = KevColors.FoamFaint,
                ),
        )
    }
}

private const val STEPS = 19

@Preview
@Composable
private fun SettingsScreenPreview() {
    KevcargoTheme { SettingsScreenContent(SettingsUiState(isResetArmed = true, version = "1.2.0"), onEvent = {}) }
}
