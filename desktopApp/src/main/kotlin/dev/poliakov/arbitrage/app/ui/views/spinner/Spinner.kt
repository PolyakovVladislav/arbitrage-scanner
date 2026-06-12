package dev.poliakov.arbitrage.app.ui.views.spinner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.poliakov.arbitrage.app.ui.views.Icon

@Composable
fun <T> Spinner(
    modifier: Modifier = Modifier,
    selectedItemContent: @Composable (T) -> Unit,
    dropdownItemContent: @Composable (T) -> Unit,
    selectedItem: T,
    items: List<T>,
    onItemSelected: (T) -> Unit,
    dropdownIcon: ImageVector,
    enabled: Boolean = true
) {
    var expanded: Boolean by remember { mutableStateOf(false) }
    Dropdown(
        modifier = modifier.wrapContentSize(),
        dropDownModifier = Modifier
            .wrapContentSize(),
        items = items,
        selectedItem = selectedItem,
        onItemSelected = onItemSelected,
        selectedItemFactory = { selectedItemModifier, item ->
            Row(
                modifier = selectedItemModifier
                    .wrapContentSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selectedItem != null) {
                    selectedItemContent(selectedItem)
                    Spacer(
                        modifier = Modifier.width(12.dp)
                    )
                    Icon(
                        modifier = if (expanded) Modifier.rotate(180f) else Modifier,
                        imageVector = dropdownIcon,
                    )
                }
            }
        },
        dropdownItemFactory = { item, _ ->
            dropdownItemContent(item)
        },
        expanded = expanded,
        onExpandedStateChanged = {
            expanded = it
        },
        enabled = enabled
    )
}

@Composable
private fun <T> Dropdown(
    modifier: Modifier = Modifier,
    dropDownModifier: Modifier = Modifier,
    items: List<T>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    selectedItemFactory: @Composable (Modifier, T) -> Unit,
    dropdownItemFactory: @Composable (T, Int) -> Unit,
    expanded: Boolean,
    onExpandedStateChanged: (Boolean) -> Unit,
    enabled: Boolean
) {
    Box(
        modifier = modifier
            .wrapContentSize(Alignment.TopStart)
            .alpha(if (enabled) 1f else 0.5f),
    ) {
        val selectedItemFactoryModifier = if (enabled) {
            Modifier.clickable(onClick = { onExpandedStateChanged(true) })
        } else {
            Modifier
        }
        selectedItemFactory(
            selectedItemFactoryModifier,
            selectedItem
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedStateChanged(false) },
            modifier = dropDownModifier
        ) {
            items.forEachIndexed { index, element ->
                DropdownMenuItem(
                    onClick = {
                        onItemSelected(element)
                        onExpandedStateChanged(false)
                    },
                    text = {
                        dropdownItemFactory(element, index)
                    }
                )
            }
        }
    }
}
