package dev.poliakov.arbitrage.app.ui.views

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector

@Composable
fun Icon(
    modifier: Modifier = Modifier,
    imageVector: ImageVector,
    tint: Color = Color.Unspecified,
    contentDescription: String = ""
) {
    androidx.compose.material3.Icon(
        modifier = modifier,
        imageVector = imageVector,
        tint = tint,
        contentDescription = contentDescription
    )
}

@Composable
fun Icon(
    modifier: Modifier = Modifier,
    painter: Painter,
    tint: Color = Color.Unspecified,
    contentDescription: String = ""
) {
    androidx.compose.material3.Icon(
        modifier = modifier,
        painter = painter,
        tint = tint,
        contentDescription = contentDescription
    )
}
