package cz.mareksmid.glassy

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val CardColor = Color(0xFF232837)
private val BorderColor = Color(0xFF5A82C8)


@Composable
fun CalibrationComponent(
    adjust: Float,
    label: String,
) {
    val loremIpsum = listOf(
        "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad",
        "minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit",
        "in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia",
        "deserunt mollit anim id est laborum."
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .padding(top = 112.dp)
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(CardColor)
            .border(1.5.dp, BorderColor, RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        loremIpsum.forEach { line -> MyText(line) }
        MyText("adjust: $adjust")
        MyText(label)
    }
}

@Composable
private fun MyText(text: String) {
    Text(
        text = text,
        color = Color.White,
        fontSize = 64.sp,
        softWrap = false,
        maxLines = 1,
        overflow = TextOverflow.Clip,
    )
}