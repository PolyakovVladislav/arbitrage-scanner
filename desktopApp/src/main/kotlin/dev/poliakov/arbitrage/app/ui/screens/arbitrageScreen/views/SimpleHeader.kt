package dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.views

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit

@Composable
fun SimpleHeader(
    width: Dp, text: String,
    fontSize: TextUnit,
) {
    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
    ) {
        Text(
            modifier = Modifier
                .fillMaxWidth(1f)
                .align(Alignment.Center),
            text = text,
            style = TextStyle(
                fontSize = fontSize,
                fontWeight = FontWeight.Bold
            ),
            textAlign = TextAlign.Center
        )
    }
}
