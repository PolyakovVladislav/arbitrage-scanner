package dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.views

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import dev.poliakov.arbitrage.app.ui.views.Icon

@Composable
fun SortableHeader(
    width: Dp,
    text: String,
    fontSize: TextUnit,
    sortingIcon: ImageVector?,
    onClicked: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .clickable { onClicked() }
    ) {
        Text(
            modifier = Modifier.align(Alignment.Center),
            text = text,
            style = TextStyle(fontSize = fontSize, fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center
        )
        if (sortingIcon != null) {
            Icon(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(14.dp)
                    .padding(end = 2.dp),
                imageVector = sortingIcon
            )
        }
    }
}
