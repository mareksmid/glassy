package cz.mareksmid.glassy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset

@Composable
fun GlassesComponent(offset: Int, modifier: Modifier = Modifier, eyeContent: @Composable (Boolean, Int) -> Unit) {
    Row(modifier.fillMaxSize()) {
        Eye(
            offset = offset,
            eyeOffset = 0,
            left = true,
            modifier = Modifier.weight(1f).fillMaxSize(),
            eyeContent = eyeContent,
        )
        Eye(
            offset = offset,
            eyeOffset = offset,
            left = false,
            modifier = Modifier.weight(1f).fillMaxSize(),
            eyeContent = eyeContent,
        )
    }
}

private val BgColor = Color(0xFF14161E)

@Composable
private fun Eye(
    offset: Int,
    eyeOffset: Int,
    left: Boolean,
    modifier: Modifier = Modifier,
    eyeContent: @Composable (Boolean, Int) -> Unit,
) {
    Column(
        modifier.background(BgColor)
        .absoluteOffset { IntOffset(eyeOffset, 0) }
    ) {
        eyeContent(left, offset)
    }
}

