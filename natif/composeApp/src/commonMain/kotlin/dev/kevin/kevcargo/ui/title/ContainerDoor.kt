package dev.kevin.kevcargo.ui.title

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import dev.kevin.kevcargo.domain.progress.Manifest
import dev.kevin.kevcargo.resources.Res
import dev.kevin.kevcargo.resources.title_brand
import dev.kevin.kevcargo.resources.title_brand_cargo
import dev.kevin.kevcargo.resources.title_brand_kev
import dev.kevin.kevcargo.resources.title_container_code
import dev.kevin.kevcargo.resources.title_container_spec
import dev.kevin.kevcargo.resources.title_hour_description
import dev.kevin.kevcargo.resources.title_opening
import dev.kevin.kevcargo.resources.title_port_name
import dev.kevin.kevcargo.resources.titre
import dev.kevin.kevcargo.ui.components.navyPlate
import dev.kevin.kevcargo.ui.theme.Dimens
import dev.kevin.kevcargo.ui.theme.KevColors
import dev.kevin.kevcargo.ui.theme.KevTheme
import dev.kevin.kevcargo.ui.theme.Spacing
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

// Les pièces peintes de la porte du conteneur : code du conteneur, titre au pochoir, plaque du port,
// ouverture sur le quai. Les étiquettes (ce qui se touche) sont dans TitleTags.

/** Le code du conteneur, imprimé en haut à droite : décor, muet pour les lecteurs d'écran. */
@Composable
fun ContainerCode(
    modifier: Modifier = Modifier,
    inline: Boolean = false,
) {
    val code = stringResource(Res.string.title_container_code)
    val spec = stringResource(Res.string.title_container_spec)
    val style = KevTheme.type.mono.copy(fontSize = KevTheme.type.tagLine.fontSize)
    if (inline) {
        Text("$code   $spec", modifier.clearAndSetSemantics {}, style = style, maxLines = 1, overflow = TextOverflow.Clip)
    } else {
        Column(modifier.clearAndSetSemantics {}, horizontalAlignment = Alignment.End) {
            Text(code, style = style, maxLines = 1)
            Text(spec, style = style, maxLines = 1)
        }
    }
}

/**
 * KEV / CARGO peint au pochoir, blanc sur la tôle, un mot par ligne ([stacked]) ou côte à côte. Chaque mot
 * se réduit pour tenir dans [widthShare] de la largeur, sans jamais déborder. La peinture n'est jamais
 * pleine : un léger manque en bas des lettres.
 */
@Composable
fun StencilTitle(
    modifier: Modifier = Modifier,
    stacked: Boolean = true,
    widthShare: Float = TITLE_WIDTH,
    max: TextUnit = KevTheme.type.display.fontSize,
) {
    val brand = stringResource(Res.string.title_brand)
    val words = listOf(stringResource(Res.string.title_brand_kev), stringResource(Res.string.title_brand_cargo)).map { it.uppercase() }
    val style = KevTheme.type.display.copy(fontSize = max)
    val paint = Modifier.stencilWear()
    val semantics =
        Modifier.clearAndSetSemantics {
            contentDescription = brand
            heading()
        }
    if (stacked) {
        Column(modifier.then(semantics), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            words.forEach { Word(it, style, paint.fillMaxWidth(widthShare)) }
        }
    } else {
        Row(modifier.then(semantics), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            words.forEach { Word(it, style, paint) }
        }
    }
}

@Composable
private fun Word(
    text: String,
    style: TextStyle,
    modifier: Modifier,
) {
    val laid = remember { arrayOfNulls<TextLayoutResult>(1) }
    BasicText(
        text,
        modifier.capitals(laid),
        style = style,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        autoSize = TextAutoSize.StepBased(MIN_TITLE.sp, style.fontSize, TITLE_STEP.sp),
        onTextLayout = { laid[0] = it },
    )
}

/**
 * Ramène la hauteur d'un mot en capitales à celle de ses lettres : la police de pochoir réserve beaucoup
 * d'air au-dessus et au-dessous, ce qui écartait KEV de CARGO. Mesuré après l'ajustement de la taille.
 */
private fun Modifier.capitals(laid: Array<TextLayoutResult?>): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val text = laid[0]
        if (text == null) {
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        } else {
            val size =
                text.layoutInput.style.fontSize
                    .toPx()
            val top = (text.firstBaseline - size * CAP_TOP).roundToInt().coerceAtLeast(0)
            val bottom = (text.firstBaseline + size * CAP_BOTTOM).roundToInt().coerceAtMost(placeable.height)
            layout(placeable.width, bottom - top) { placeable.place(0, -top) }
        }
    }

/** Le manque de peinture au bas des lettres : elles pâlissent sur leur dernier quart. */
private fun Modifier.stencilWear(): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            drawRect(
                Brush.verticalGradient(0f to Color.Transparent, WEAR_FROM to Color.Transparent, 1f to Color.Black.copy(alpha = WEAR)),
                blendMode = BlendMode.DstOut,
            )
        }

/**
 * La plaque marine du port : « Port de Brumelune » et le monde où en est la nuit, à côté de l'heure en
 * afficheur jaune, qui clignote doucement (une fois par seconde, fixe en animation réduite).
 */
@Composable
fun PortPlate(
    manifest: Manifest,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    var dim by remember { mutableStateOf(false) }
    LaunchedEffect(reducedMotion) {
        dim = false
        if (!reducedMotion) {
            while (true) {
                delay(BLINK_MS)
                dim = !dim
            }
        }
    }
    val port = stringResource(Res.string.title_port_name)
    val description = stringResource(Res.string.title_hour_description, manifest.hour, manifest.world)
    Row(
        modifier
            .navyPlate()
            .clearAndSetSemantics { contentDescription = "$port. $description" }
            .padding(start = Spacing.m + Dimens.plateEdge, end = Spacing.m, top = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
            Text(port.uppercase(), style = KevTheme.type.mono, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(manifest.world.uppercase(), style = KevTheme.type.mono, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(
            manifest.hour,
            style = KevTheme.type.clock,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.graphicsLayer { alpha = if (dim) DIM else 1f },
        )
    }
}

/**
 * L'ouverture découpée dans la tôle : cadre noir, filet jaune à l'intérieur, ombre portée vers le haut. Elle
 * donne sur le quai, cadrée sur le jeune docker en ciré jaune qui pousse sa caisse : il reste en vue que
 * l'ouverture soit haute (téléphone debout) ou basse et large (couché).
 */
@Composable
fun Opening(modifier: Modifier = Modifier) {
    val description = stringResource(Res.string.title_opening)
    Box(
        modifier
            .heightIn(min = Dimens.openingMin)
            .drawBehind {
                drawRect(KevColors.HardShadow, Offset(Dimens.openingDropX.toPx(), Dimens.openingDropY.toPx()), size)
                drawRect(KevColors.Navy)
            }.semantics { contentDescription = description },
    ) {
        Image(
            painterResource(Res.drawable.titre),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = DockerFraming.alignment,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().openingFrame())
    }
}

/** Le cadre de l'ouverture, dessiné par-dessus la toile : ombre intérieure, filet jaune, cadre noir. */
private fun Modifier.openingFrame(): Modifier =
    drawBehind {
        val frame = Dimens.openingFrame.toPx()
        val line = Dimens.openingLine.toPx()
        val inset = Dimens.openingInset.toPx()
        val shade = Dimens.openingShade.toPx()
        drawRect(
            Brush.verticalGradient(listOf(Color.Black.copy(alpha = SHADE_TOP), Color.Transparent), startY = 0f, endY = shade * 2),
            Offset.Zero,
            Size(size.width, shade * 2),
        )
        drawRect(
            Brush.verticalGradient(
                listOf(Color.Transparent, Color.Black.copy(alpha = SHADE_BOTTOM)),
                startY = size.height - shade,
                endY = size.height,
            ),
            Offset(0f, size.height - shade),
            Size(size.width, shade),
        )
        val half = line / 2
        drawRect(
            KevColors.Hazard,
            Offset(inset - half, inset - half),
            Size(size.width - 2 * inset + line, size.height - 2 * inset + line),
            style = Stroke(line),
        )
        drawRect(KevColors.Tar, Offset(frame / 2, frame / 2), Size(size.width - frame, size.height - frame), style = Stroke(frame))
    }

/**
 * Le cadrage de la toile du titre dans l'ouverture : le docker et sa caisse sont à droite du centre, dans le
 * bas du tableau. [visible] donne la part de la toile que montre une ouverture de taille donnée (recadrage
 * qui remplit, comme l'image), en fractions de la toile ; les tests vérifient que le docker y reste.
 */
object DockerFraming {
    private const val X = 0.3f
    private const val Y = 0.62f

    /** La toile fait 1600 × 900. */
    private const val ASPECT = 16f / 9f

    val alignment = BiasAlignment(X, Y)

    /** Le jeune docker, du bonnet aux bottes, en fractions de la toile. */
    val docker = Rect(0.44f, 0.44f, 0.70f, 0.86f)

    fun visible(
        width: Float,
        height: Float,
    ): Rect {
        val view = width / height
        val w = if (view < ASPECT) view / ASPECT else 1f
        val h = if (view > ASPECT) ASPECT / view else 1f
        val left = (1 - w) * (X + 1) / 2
        val top = (1 - h) * (Y + 1) / 2
        return Rect(left, top, left + w, top + h)
    }
}

private const val TITLE_WIDTH = 0.8f
private const val MIN_TITLE = 30
private const val TITLE_STEP = 2
private const val CAP_TOP = 0.78f
private const val CAP_BOTTOM = 0.04f
private const val WEAR_FROM = 0.72f
private const val WEAR = 0.18f
private const val BLINK_MS = 1000L
private const val DIM = 0.6f
private const val SHADE_TOP = 0.55f
private const val SHADE_BOTTOM = 0.35f
