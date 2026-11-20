package mx.edu.ita.mapita.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mx.edu.ita.mapita.R

/** Variantes oficiales del logotipo (archivos en `design-assets/logo`). */
enum class MapitaLogoVariant(@param:DrawableRes val res: Int) {
    /** Isotipo + nombre (splash / bienvenida). */
    Full(R.drawable.img_logo_mapita),
    /** Solo el nombre «mapITA» (encabezados). */
    Wordmark(R.drawable.img_logo_mapita_nombre),
    /** Solo el isotipo de nodos. */
    Isotype(R.drawable.img_logo_mapita_isotipo),
}

/**
 * Logotipo de mapITA (vectores generados desde los SVG de `design-assets/logo`).
 * Es blanco y menta sobre fondo transparente: colócalo sobre el verde de marca
 * (`MapitaPalette.BrandDeep`).
 */
@Composable
fun MapitaLogo(
    modifier: Modifier = Modifier,
    variant: MapitaLogoVariant = MapitaLogoVariant.Full,
    maxWidth: Dp = 220.dp,
) {
    Image(
        painter = painterResource(variant.res),
        contentDescription = stringResource(R.string.cd_logo_mapita),
        contentScale = ContentScale.Fit,
        modifier = modifier.widthIn(max = maxWidth),
    )
}
