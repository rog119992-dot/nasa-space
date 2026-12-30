package shadow.space.demo

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import ink.moran.jianghu.R

/** The supplied project artwork, shared by the identity and editorial card. */
@Composable
internal fun PortraitArt(modifier: Modifier = Modifier, dark: Boolean = false, description: String? = null) {
    val invert = if (dark) ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
        -1f, 0f, 0f, 0f, 255f,
        0f, -1f, 0f, 0f, 255f,
        0f, 0f, -1f, 0f, 255f,
        0f, 0f, 0f, 1f, 0f
    ))) else null
    Image(painter = painterResource(R.drawable.moran_portrait),
        contentDescription = description, modifier = modifier,
        contentScale = ContentScale.Crop, colorFilter = invert)
}
