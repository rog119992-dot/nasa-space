package com.kyant.shapes

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

@Immutable
data class Corners(
    val topLeft: Float,
    val topRight: Float,
    val bottomRight: Float,
    val bottomLeft: Float
)

interface RoundedRectangularShape : Shape {
    fun corners(size: Size, layoutDirection: LayoutDirection, density: Density): Corners
}

/** Continuous capsule identical to the original component library's default shape. */
@Immutable
data class Capsule(val radius: Float = Float.MAX_VALUE) : RoundedRectangularShape {
    override fun corners(size: Size, layoutDirection: LayoutDirection, density: Density): Corners {
        val r = minOf(radius, size.minDimension / 2f).coerceAtLeast(0f)
        return Corners(r, r, r, r)
    }

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = minOf(radius, size.minDimension / 2f).coerceAtLeast(0f)
        return Outline.Generic(Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, size.width, size.height, androidx.compose.ui.geometry.CornerRadius(r, r))) })
    }
}

@Immutable
data class RoundedRectangular(val radius: Float) : RoundedRectangularShape {
    override fun corners(size: Size, layoutDirection: LayoutDirection, density: Density): Corners {
        val r = minOf(radius, size.minDimension / 2f).coerceAtLeast(0f)
        return Corners(r, r, r, r)
    }

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        return Capsule(radius).createOutline(size, layoutDirection, density)
    }
}
