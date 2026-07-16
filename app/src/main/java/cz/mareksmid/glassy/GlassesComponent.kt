package cz.mareksmid.glassy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout

@Composable
fun GlassesComponent(adjust: Float, zoom: Float, modifier: Modifier = Modifier, eyeContent: @Composable (Boolean, Float) -> Unit) {
    Row(modifier.fillMaxSize()) {
        Eye(
            adjust = adjust,
            zoom = zoom,
            left = true,
            modifier = Modifier.weight(1f).fillMaxSize(),
            eyeContent = eyeContent,
        )
        Eye(
            adjust = adjust,
            zoom = zoom,
            left = false,
            modifier = Modifier.weight(1f).fillMaxSize(),
            eyeContent = eyeContent,
        )
    }
}

private val BgColor = Color(0xFF14161E)

@Composable
private fun Eye(
    adjust: Float,
    zoom: Float,
    left: Boolean,
    modifier: Modifier = Modifier,
    eyeContent: @Composable (Boolean, Float) -> Unit,
) {
    Column(
        modifier.background(BgColor)
        .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    placeable.placeRelative(
                        x = (if (left) 1 else -1) * (constraints.maxWidth / 2 * (1 - adjust)).toInt(),
                        y = 0
                    )
                }
            }
        .scale(if (adjust > 1) 1.0f / adjust else adjust )
        .scale(zoom)
    ) {
        eyeContent(left, adjust)
    }
}

