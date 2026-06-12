package dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.views

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import dev.poliakov.arbitrage.app.ui.views.Icon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchHeader(
    width: Dp,
    text: String,
    fontSize: TextUnit,
    searchTextFontSize: TextUnit,
    isSearchActive: Boolean,
    searchText: String,
    onSearchTextChanged: (String) -> Unit,
    onSearchClicked: () -> Unit,
    onCloseSearchClicked: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }

    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
    ) {
        if (isSearchActive) {
            Row(Modifier.fillMaxHeight()) {
                BasicTextField(
                    value = searchText,
                    onValueChange = onSearchTextChanged,
                    modifier = Modifier
                        .focusRequester(focusRequester)
                        .align(Alignment.CenterVertically)
                        .height(30.dp)
                        .fillMaxWidth(0.8f)
                        .padding(start = 4.dp),
                    singleLine = true,
                    textStyle = TextStyle(fontSize = searchTextFontSize),
                ) {
                    OutlinedTextFieldDefaults.DecorationBox(
                        value = searchText,
                        visualTransformation = VisualTransformation.None,
                        innerTextField = it,
                        singleLine = true,
                        enabled = true,
                        interactionSource = remember { MutableInteractionSource() },
                        contentPadding = OutlinedTextFieldDefaults.contentPadding(
                            top = 1.dp, bottom = 1.dp, start = 3.dp, end = 1.dp
                        ),
                    )
                }

                Icon(
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .size(12.dp)
                        .fillMaxWidth(1f)
                        .clickable(onClick = onCloseSearchClicked),
                    imageVector = Icons.Default.Close,
                )
            }
        } else {
            Text(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(end = 12.dp),
                text = text,
                style = TextStyle(fontSize = fontSize, fontWeight = FontWeight.Bold)
            )
            Icon(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(12.dp)
                    .clickable(onClick = onSearchClicked),
                imageVector = Icons.Default.Search
            )
        }
    }
}