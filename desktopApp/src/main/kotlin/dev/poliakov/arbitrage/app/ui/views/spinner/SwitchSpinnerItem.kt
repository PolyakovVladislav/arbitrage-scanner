package dev.poliakov.arbitrage.app.ui.views.spinner

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun SwitchSpinnerItem(
    modifier: Modifier = Modifier,
    text: String,
    checked: Boolean,
    onSwitchChanged: () -> Unit
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            modifier = Modifier
                .fillMaxWidth(0.6f)
                .padding(horizontal = 4.dp),
            text = text,
            textAlign = TextAlign.Start
        )
        Switch(
            modifier = Modifier
                .fillMaxWidth(1f)
                .padding(horizontal = 4.dp),
            checked = checked,
            onCheckedChange = { onSwitchChanged() }
        )
    }
}
