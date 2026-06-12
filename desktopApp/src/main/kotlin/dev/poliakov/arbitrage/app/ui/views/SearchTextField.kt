package dev.poliakov.arbitrage.app.ui.views

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredHeightIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties

@Composable
fun <T> SearchTextField(
    modifier: Modifier = Modifier,
    searchText: String,
    dropdownItemContent: @Composable (T) -> Unit,
    items: List<T>,
    onSearchTextChanged: (String) -> Unit,
    onItemSelected: (T) -> Unit,
    enabled: Boolean = true
) {
    var expanded: Boolean by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .wrapContentSize(Alignment.TopStart)
            .alpha(if (enabled) 1f else 0.5f),
    ) {
        OutlinedTextField(
            modifier = Modifier,
            value = searchText,
            onValueChange = {
                onSearchTextChanged(it)
                expanded = true
            },
            enabled = enabled,
        )

        DropdownMenu(
            modifier = Modifier.requiredHeightIn(1.dp, 300.dp),
            expanded = expanded,
            onDismissRequest = { expanded = false },
            properties = PopupProperties(
                focusable = false,
                dismissOnClickOutside = true,
                dismissOnBackPress = true
            ),
        ) {
            items.forEach { element ->
                DropdownMenuItem(
                    onClick = {
                        onItemSelected(element)
                        expanded = false
                    },
                    text = {
                        dropdownItemContent(element)
                    }
                )
            }
        }
    }
}
