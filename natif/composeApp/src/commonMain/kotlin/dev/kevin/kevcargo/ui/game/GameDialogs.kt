package dev.kevin.kevcargo.ui.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevcargo.presentation.game.GameEvent
import dev.kevin.kevcargo.presentation.game.IntroUiState
import dev.kevin.kevcargo.resources.Res
import dev.kevin.kevcargo.resources.intro_go
import dev.kevin.kevcargo.resources.pause_home
import dev.kevin.kevcargo.resources.pause_quais
import dev.kevin.kevcargo.resources.pause_restart
import dev.kevin.kevcargo.resources.pause_resume
import dev.kevin.kevcargo.resources.pause_title
import dev.kevin.kevcargo.ui.components.AppButton
import dev.kevin.kevcargo.ui.components.ButtonStyle
import dev.kevin.kevcargo.ui.components.PopCard
import dev.kevin.kevcargo.ui.components.Scrim
import dev.kevin.kevcargo.ui.components.worldArt
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevTheme
import dev.kevin.kevcargo.ui.theme.Spacing
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Carte d'un nouveau monde : sa toile, l'heure de la nuit, la mécanique en deux phrases, un seul bouton. */
@Composable
fun IntroCard(
    intro: IntroUiState,
    onDismiss: () -> Unit,
) {
    Scrim(Modifier.testTag("intro")) {
        PopCard {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Image(
                    painterResource(worldArt(intro.world)),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(Dimens.introArt).clip(RoundedCornerShape(Dimens.cardRadius)),
                )
                Text(intro.hour, style = KevTheme.type.label)
                Text(intro.title, style = KevTheme.type.title, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
                intro.lines.forEach { Text(it, style = KevTheme.type.body, textAlign = TextAlign.Center) }
                AppButton(stringResource(Res.string.intro_go), onDismiss, Modifier.fillMaxWidth().testTag("intro-ok"), ButtonStyle.HERO)
            }
        }
    }
}

/** Pause : reprendre d'abord (gros bouton), puis recommencer, changer de quai, revenir à l'accueil. */
@Composable
fun PauseSheet(onEvent: (GameEvent) -> Unit) {
    Scrim(Modifier.testTag("pause"), onTapOutside = { onEvent(GameEvent.ResumeClicked) }) {
        PopCard {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text(stringResource(Res.string.pause_title), style = KevTheme.type.title, modifier = Modifier.semantics { heading() })
                val wide = Modifier.fillMaxWidth()
                AppButton(
                    stringResource(Res.string.pause_resume),
                    { onEvent(GameEvent.ResumeClicked) },
                    wide.testTag("continuer"),
                    ButtonStyle.HERO,
                )
                AppButton(
                    stringResource(Res.string.pause_restart),
                    { onEvent(GameEvent.RestartClicked) },
                    wide.testTag("pause-recommencer"),
                )
                AppButton(stringResource(Res.string.pause_quais), { onEvent(GameEvent.QuaisClicked) }, wide.testTag("choisir"))
                AppButton(
                    stringResource(Res.string.pause_home),
                    { onEvent(GameEvent.QuitClicked) },
                    wide.testTag("quitter"),
                    ButtonStyle.GHOST,
                )
            }
        }
    }
}
