package dev.poliakov.arbitrage.app.ui.screens.alarmDialog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.InputChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.poliakov.arbitrage.R
import dev.poliakov.arbitrage.app.ui.screens.alarmDialog.models.AlarmDialogUiState
import dev.poliakov.arbitrage.app.ui.screens.alarmDialog.models.ExcludedTokensUiState
import dev.poliakov.arbitrage.app.ui.screens.alarmDialog.models.IncludedTokensUiState
import dev.poliakov.arbitrage.app.ui.screens.alarmDialog.models.MathConditionUiState
import dev.poliakov.arbitrage.app.ui.views.SearchTextField
import dev.poliakov.arbitrage.app.ui.views.spinner.Spinner
import dev.poliakov.arbitrage.utils.toast
import org.koin.androidx.compose.koinViewModel

@Composable
fun AlarmDialogRoute(
    onDismissRequest: () -> Unit,
    id: Int,
    viewModel: AlarmDialogViewModel = koinViewModel()
) {
    if (id >= 0) {
        viewModel.loadAlarm(id)
    }

    val alarmScreenUiState = viewModel.alarmDialogUiState.collectAsStateWithLifecycle()

    if (alarmScreenUiState.value == null) {
        Box(modifier = Modifier.fillMaxSize(1f)) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxSize(0.25f)
            )
        }
    } else {
        AlarmDialogScreen(
            onDismissRequest = onDismissRequest,
            alarmDialogUiState = alarmScreenUiState.value!!,
            onIncludeAnyTokenEnabledChanged = viewModel::onIncludeAnyTokenEnabledChanged,
            onIncludeSearchTextChanged = viewModel::onIncludeSearchTextChanged,
            onIncludeTokenSelected = viewModel::onIncludeTokenSelected,
            onRemoveIncludedToken = viewModel::onRemoveIncludedToken,
            onExcludedSearchTextChanged = viewModel::onExcludedSearchTextChanged,
            onExcludedTokenSelected = viewModel::onExcludedTokenSelected,
            onRemoveExcludedToken = viewModel::onRemoveExcludedToken,
            onExchangeSelectStateChanged = viewModel::onExchangeSelectStateChanged,
            onFundingSpreadConditionEnabledChanged = viewModel::onFundingSpreadConditionEnabledChanged,
            onFundingSpreadConditionChange = viewModel::onFundingSpreadConditionChange,
            onFundingSpreadValueChanged = viewModel::onFundingSpreadValueChanged,
            onLogicalConditionSelected = viewModel::onLogicalConditionSelected,
            onSpreadConditionEnabledChanged = viewModel::onSpreadConditionEnabledChanged,
            onSpreadConditionChange = viewModel::onSpreadConditionChange,
            onSpreadValueChanged = viewModel::onSpreadValueChanged,
            onSaveButtonClicked = viewModel::onSaveButtonClicked
        )

        if (alarmScreenUiState.value!!.toast != null) {
            toast(alarmScreenUiState.value!!.toast!!)
        }
        if (alarmScreenUiState.value!!.closeDialog) {
            onDismissRequest()
        }
    }
}

@Composable
private fun AlarmDialogScreen(
    onDismissRequest: () -> Unit,
    alarmDialogUiState: AlarmDialogUiState,
    onIncludeAnyTokenEnabledChanged: (Boolean) -> Unit,
    onIncludeSearchTextChanged: (String) -> Unit,
    onIncludeTokenSelected: (String) -> Unit,
    onRemoveIncludedToken: (String) -> Unit,
    onExcludedSearchTextChanged: (String) -> Unit,
    onExcludedTokenSelected: (String) -> Unit,
    onRemoveExcludedToken: (String) -> Unit,
    onExchangeSelectStateChanged: (String, Boolean) -> Unit,
    onFundingSpreadConditionEnabledChanged: (Boolean) -> Unit,
    onFundingSpreadConditionChange: (String) -> Unit,
    onFundingSpreadValueChanged: (String) -> Unit,
    onLogicalConditionSelected: (String) -> Unit,
    onSpreadConditionEnabledChanged: (Boolean) -> Unit,
    onSpreadConditionChange: (String) -> Unit,
    onSpreadValueChanged: (String) -> Unit,
    onSaveButtonClicked: () -> Unit
) {
    Dialog(
        onDismissRequest = { onDismissRequest() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .background(Color.White, shape = ShapeDefaults.Medium)
                .padding(top = 32.dp, bottom = 16.dp, start = 16.dp, end = 16.dp)
        ) {
            IncludedTokensRow(
                includedTokensUiState = alarmDialogUiState.includedTokens,
                onAnySelectedCheckedChange = onIncludeAnyTokenEnabledChanged,
                onSearchTextChanged = onIncludeSearchTextChanged,
                onItemSelected = onIncludeTokenSelected,
                onChipClicked = onRemoveIncludedToken
            )

            ExcludedTokensRow(
                excludedTokensUiState = alarmDialogUiState.excludedTokens,
                onSearchTextChanged = onExcludedSearchTextChanged,
                onItemSelected = onExcludedTokenSelected,
                onChipClicked = onRemoveExcludedToken
            )

            ExchangeCheckboxGroup(
                selectedExchanges = alarmDialogUiState.exchanges.selectedExchanges,
                availableExchanges = alarmDialogUiState.exchanges.availableExchanges,
                onExchangeClicked = onExchangeSelectStateChanged
            )

            SpreadCondition(
                label = stringResource(R.string.funding_spread_condition),
                mathConditionUiState = alarmDialogUiState.fundingSpreadConditionState,
                onMathConditionCheckedChange = onFundingSpreadConditionEnabledChanged,
                onMathConditionChanged = onFundingSpreadConditionChange,
                onValueChanged = onFundingSpreadValueChanged
            )

            RadioGroup(
                selectedLogicalCondition = alarmDialogUiState.selectedFundingAndSpreadCondition,
                availableLogicalConditions = alarmDialogUiState.availableLogicalConditions,
                onLogicalConditionSelected = onLogicalConditionSelected
            )

            SpreadCondition(
                label = stringResource(R.string.spread_condition),
                mathConditionUiState = alarmDialogUiState.spreadConditionState,
                onMathConditionCheckedChange = onSpreadConditionEnabledChanged,
                onMathConditionChanged = onSpreadConditionChange,
                onValueChanged = onSpreadValueChanged
            )

            Button(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 16.dp),
                onClick = onSaveButtonClicked
            ) {
                Text(
                    text = stringResource(R.string.save)
                )
            }
        }
    }
}

@Composable
private fun IncludedTokensRow(
    includedTokensUiState: IncludedTokensUiState,
    onAnySelectedCheckedChange: (Boolean) -> Unit,
    onSearchTextChanged: (String) -> Unit,
    onItemSelected: (String) -> Unit,
    onChipClicked: (String) -> Unit
) {
    Text(
        text = stringResource(R.string.tokens)
    )

    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(R.string.any))

        Checkbox(
            checked = includedTokensUiState.isAnyChecked,
            onCheckedChange = {
                onAnySelectedCheckedChange(it)
            }
        )

        SearchTextField(
            searchText = includedTokensUiState.searchQuery,
            dropdownItemContent = { token ->
                Text(text = token)
            },
            items = includedTokensUiState.availableTokens,
            onSearchTextChanged = onSearchTextChanged,
            onItemSelected = onItemSelected,
            enabled = includedTokensUiState.isAnyChecked.not()
        )
    }

    LazyVerticalStaggeredGrid(
        modifier = Modifier,
        columns = StaggeredGridCells.Adaptive(minSize = 50.dp),
        contentPadding = PaddingValues(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalItemSpacing = 4.dp
    ) {
        items(
            count = includedTokensUiState.selectedTokens.size,
            key = { index -> includedTokensUiState.selectedTokens[index] }
        ) { index ->
            InputChip(
                modifier = Modifier.wrapContentSize(),
                label = {
                    Text(
                        modifier = Modifier.wrapContentWidth(),
                        text = includedTokensUiState.selectedTokens[index],
                        style = TextStyle(fontSize = 10.sp)
                    )
                },
                onClick = {
                    onChipClicked(includedTokensUiState.selectedTokens[index])
                },
                selected = true,
            )
        }
    }
}

@Composable
private fun ExcludedTokensRow(
    excludedTokensUiState: ExcludedTokensUiState,
    onSearchTextChanged: (String) -> Unit,
    onItemSelected: (String) -> Unit,
    onChipClicked: (String) -> Unit
) {
    Text(
        text = stringResource(R.string.excluded_tokens)
    )

    Row {
        SearchTextField(
            searchText = excludedTokensUiState.searchQuery,
            dropdownItemContent = { token ->
                Text(text = token)
            },
            items = excludedTokensUiState.availableTokens,
            onSearchTextChanged = onSearchTextChanged,
            onItemSelected = onItemSelected,
            enabled = excludedTokensUiState.isAnyChecked
        )
    }

    LazyVerticalStaggeredGrid(
        modifier = Modifier,
        columns = StaggeredGridCells.Adaptive(minSize = 50.dp),
        contentPadding = PaddingValues(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalItemSpacing = 4.dp
    ) {
        items(
            count = excludedTokensUiState.selectedTokens.size,
            key = { index -> excludedTokensUiState.selectedTokens[index] }
        ) { index ->
            InputChip(
                modifier = Modifier.wrapContentSize(),
                label = {
                    Text(
                        modifier = Modifier.wrapContentWidth(),
                        text = excludedTokensUiState.selectedTokens[index],
                        style = TextStyle(fontSize = 10.sp)
                    )
                },
                onClick = {
                    onChipClicked(excludedTokensUiState.selectedTokens[index])
                },
                selected = true,
            )
        }
    }
}

@Composable
private fun SpreadCondition(
    label: String,
    mathConditionUiState: MathConditionUiState,
    onMathConditionCheckedChange: (Boolean) -> Unit,
    onMathConditionChanged: (String) -> Unit,
    onValueChanged: (String) -> Unit
) {
    Text(
        text = label
    )

    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = mathConditionUiState.mathConditionEnabled,
            onCheckedChange = {
                onMathConditionCheckedChange(it)
            }
        )

        Text(
            modifier = Modifier.padding(horizontal = 16.dp),
            text = stringResource(R.string.percent_symbol)
        )

        Spinner(
            selectedItemContent = {
                Text(
                    text = mathConditionUiState.currentMathCondition
                )
            },
            dropdownItemContent = { mathCondition ->
                Text(
                    text = mathCondition
                )
            },
            selectedItem = mathConditionUiState.currentMathCondition,
            items = mathConditionUiState.availableMathConditions,
            onItemSelected = { mathCondition ->
                onMathConditionChanged(mathCondition)
            },
            dropdownIcon = Icons.Default.ArrowDropDown,
            enabled = mathConditionUiState.mathConditionEnabled
        )
        OutlinedTextField(
            value = mathConditionUiState.value,
            onValueChange = { newValue ->
                onValueChanged(newValue)
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            enabled = mathConditionUiState.mathConditionEnabled
        )
    }
}

@Composable
private fun ExchangeCheckboxGroup(
    selectedExchanges: List<String>,
    availableExchanges: List<String>,
    onExchangeClicked: (String, Boolean) -> Unit,
) {
    LazyVerticalStaggeredGrid(
        modifier = Modifier,
        columns = StaggeredGridCells.Adaptive(minSize = 100.dp),
        contentPadding = PaddingValues(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalItemSpacing = 4.dp
    ) {
        items(
            count = availableExchanges.size,
            key = { i -> availableExchanges[i] }
        ) { i ->
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = selectedExchanges.contains(availableExchanges[i]),
                    onCheckedChange = {
                        onExchangeClicked(availableExchanges[i], it)
                    }
                )
                Text(
                    text = availableExchanges[i],
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun RadioGroup(
    selectedLogicalCondition: String,
    availableLogicalConditions: List<String>,
    onLogicalConditionSelected: (String) -> Unit,
) {
    Row {
        availableLogicalConditions.forEach { logicalCondition ->
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = (selectedLogicalCondition == logicalCondition),
                    onClick = {
                        if (selectedLogicalCondition != logicalCondition) {
                            onLogicalConditionSelected(logicalCondition)
                        }
                    }
                )
                Text(
                    text = logicalCondition,
                )
            }
        }
    }
}