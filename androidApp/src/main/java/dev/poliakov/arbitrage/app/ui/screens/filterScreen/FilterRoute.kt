package dev.poliakov.arbitrage.app.ui.screens.filterScreen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.poliakov.arbitrage.R
import dev.poliakov.arbitrage.app.ui.screens.filterScreen.models.FilterUiState
import dev.poliakov.arbitrage.app.ui.screens.filterScreen.models.LogicalConditionUiState
import dev.poliakov.arbitrage.app.ui.screens.filterScreen.models.MathConditionUiState
import dev.poliakov.arbitrage.app.ui.views.spinner.Spinner
import dev.poliakov.arbitrage.app.ui.views.spinner.SwitchSpinnerItem
import org.koin.androidx.compose.koinViewModel

@Composable
fun FilterRoute(
    viewModel: FilterViewModel = koinViewModel(),
) {
    val filterUiState = viewModel.filterUiStateFlow.collectAsState()

    DisposableEffect(Unit) {
        onDispose { viewModel.saveFilter() }
    }

    if (filterUiState.value == null) {
        Box(modifier = Modifier.fillMaxSize(1f)) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxSize(0.25f)
            )
        }
    } else {
        FilterScreen(
            filterUiState = filterUiState.value!!,

            onExchangeEnabledChanged = viewModel::onExchangeEnabledChanged,

            onFundingSpreadConditionEnabledChanged = viewModel::onFundingSpreadConditionEnabledChanged,
            onFundingSpreadConditionChange = viewModel::onFundingSpreadConditionChange,
            onFundingSpreadValueChanged = viewModel::onFundingSpreadValueChanged,

            onLogicalConditionSelected = viewModel::onLogicalConditionSelected,

            onSpreadConditionEnabledChanged = viewModel::onSpreadConditionEnabledChanged,
            onSpreadConditionChange = viewModel::onSpreadConditionChange,
            onSpreadValueChanged = viewModel::onSpreadValueChanged,

            onAmountTrade24hConditionEnabledChanged = viewModel::onAmountTrade24hConditionEnabledChanged,
            onAmountTrade24hConditionChange = viewModel::onAmountTrade24hConditionChange,
            onAmountTrade24hValueChanged = viewModel::onAmountTrade24hValueChanged,

            onLimitsConditionEnabledChanged = viewModel::onLimitsConditionEnabledChanged,
            onLimitsConditionChange = viewModel::onLimitsConditionChange,
            onLimitsValueChanged = viewModel::onLimitsValueChanged,

            onFundingSum1DayEnabledChanged = viewModel::onFundingSum1DayEnabledChanged,
            onFundingSum1DayConditionChange = viewModel::onFundingSum1DayConditionChange,
            onFundingSum1DayValueChanged = viewModel::onFundingSum1DayValueChanged,

            onFundingSum2DaysEnabledChanged = viewModel::onFundingSum2DaysEnabledChanged,
            onFundingSum2DaysConditionChange = viewModel::onFundingSum2DaysConditionChange,
            onFundingSum2DaysValueChanged = viewModel::onFundingSum2DaysValueChanged,

            onFundingSum3DaysEnabledChanged = viewModel::onFundingSum3DaysEnabledChanged,
            onFundingSum3DaysConditionChange = viewModel::onFundingSum3DaysConditionChange,
            onFundingSum3DaysValueChanged = viewModel::onFundingSum3DaysValueChanged,

            onFundingSum7DaysEnabledChanged = viewModel::onFundingSum7DaysEnabledChanged,
            onFundingSum7DaysConditionChange = viewModel::onFundingSum7DaysConditionChange,
            onFundingSum7DaysValueChanged = viewModel::onFundingSum7DaysValueChanged,

            onFundingSum14DaysEnabledChanged = viewModel::onFundingSum14DaysEnabledChanged,
            onFundingSum14DaysConditionChange = viewModel::onFundingSum14DaysConditionChange,
            onFundingSum14DaysValueChanged = viewModel::onFundingSum14DaysValueChanged
        )
    }
}

@Composable
fun FilterScreen(
    filterUiState: FilterUiState,

    onExchangeEnabledChanged: (String, Boolean) -> Unit,

    onFundingSpreadConditionEnabledChanged: (Boolean) -> Unit,
    onFundingSpreadConditionChange: (String) -> Unit,
    onFundingSpreadValueChanged: (String) -> Unit,

    onLogicalConditionSelected: (LogicalConditionUiState, Boolean) -> Unit,

    onSpreadConditionEnabledChanged: (Boolean) -> Unit,
    onSpreadConditionChange: (String) -> Unit,
    onSpreadValueChanged: (String) -> Unit,

    onFundingSum1DayEnabledChanged: (Boolean) -> Unit,
    onFundingSum1DayConditionChange: (String) -> Unit,
    onFundingSum1DayValueChanged: (String) -> Unit,

    onAmountTrade24hConditionEnabledChanged: (Boolean) -> Unit,
    onAmountTrade24hConditionChange: (String) -> Unit,
    onAmountTrade24hValueChanged: (String) -> Unit,

    onLimitsConditionEnabledChanged: (Boolean) -> Unit,
    onLimitsConditionChange: (String) -> Unit,
    onLimitsValueChanged: (String) -> Unit,

    onFundingSum2DaysEnabledChanged: (Boolean) -> Unit,
    onFundingSum2DaysConditionChange: (String) -> Unit,
    onFundingSum2DaysValueChanged: (String) -> Unit,

    onFundingSum3DaysEnabledChanged: (Boolean) -> Unit,
    onFundingSum3DaysConditionChange: (String) -> Unit,
    onFundingSum3DaysValueChanged: (String) -> Unit,

    onFundingSum7DaysEnabledChanged: (Boolean) -> Unit,
    onFundingSum7DaysConditionChange: (String) -> Unit,
    onFundingSum7DaysValueChanged: (String) -> Unit,

    onFundingSum14DaysEnabledChanged: (Boolean) -> Unit,
    onFundingSum14DaysConditionChange: (String) -> Unit,
    onFundingSum14DaysValueChanged: (String) -> Unit
) {
    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Spinner(
            modifier = Modifier.padding(bottom = 16.dp),
            selectedItem = filterUiState.exchangeUiStateList.first(),
            dropdownItemContent = {
                SwitchSpinnerItem(
                    modifier = Modifier.width(200.dp),
                    text = it.name,
                    checked = it.selected,
                    onSwitchChanged = { onExchangeEnabledChanged(it.name, !it.selected) }
                )
            },
            items = filterUiState.exchangeUiStateList,
            onItemSelected = {},
            dropdownIcon = Icons.Default.ArrowDropDown,
            selectedItemContent = {
                Text(
                    stringResource(R.string.exchange_filter)
                )
            }
        )

        MathConditionRow(
            label = stringResource(R.string.funding_spread_condition),
            mathConditionUiState = filterUiState.fundingSpreadCondition,
            onMathConditionCheckedChange = onFundingSpreadConditionEnabledChanged,
            onMathConditionChanged = onFundingSpreadConditionChange,
            onValueChanged = onFundingSpreadValueChanged
        )

        LogicalCondition(
            logicalConditionUiStateList = filterUiState.logicalCondition,
            onLogicalConditionSelected = onLogicalConditionSelected
        )

        MathConditionRow(
            label = stringResource(R.string.spread_condition),
            mathConditionUiState = filterUiState.spreadCondition,
            onMathConditionCheckedChange = onSpreadConditionEnabledChanged,
            onMathConditionChanged = onSpreadConditionChange,
            onValueChanged = onSpreadValueChanged
        )

        MathConditionRow(
            label = stringResource(R.string.amount_24h),
            mathConditionUiState = filterUiState.amountTrade24hConditions,
            onMathConditionCheckedChange = onAmountTrade24hConditionEnabledChanged,
            onMathConditionChanged = onAmountTrade24hConditionChange,
            onValueChanged = onAmountTrade24hValueChanged
        )

        MathConditionRow(
            label = stringResource(R.string.limits),
            mathConditionUiState = filterUiState.limitsCondition,
            onMathConditionCheckedChange = onLimitsConditionEnabledChanged,
            onMathConditionChanged = onLimitsConditionChange,
            onValueChanged = onLimitsValueChanged
        )

        MathConditionRow(
            label = stringResource(R.string.funding_24h),
            mathConditionUiState = filterUiState.fundingSum24h,
            onMathConditionCheckedChange = onFundingSum1DayEnabledChanged,
            onMathConditionChanged = onFundingSum1DayConditionChange,
            onValueChanged = onFundingSum1DayValueChanged
        )

        MathConditionRow(
            label = stringResource(R.string.funding_2d),
            mathConditionUiState = filterUiState.fundingSum2Days,
            onMathConditionCheckedChange = onFundingSum2DaysEnabledChanged,
            onMathConditionChanged = onFundingSum2DaysConditionChange,
            onValueChanged = onFundingSum2DaysValueChanged
        )

        MathConditionRow(
            label = stringResource(R.string.funding_3d),
            mathConditionUiState = filterUiState.fundingSum3Days,
            onMathConditionCheckedChange = onFundingSum3DaysEnabledChanged,
            onMathConditionChanged = onFundingSum3DaysConditionChange,
            onValueChanged = onFundingSum3DaysValueChanged
        )

        MathConditionRow(
            label = stringResource(R.string.funding_7d),
            mathConditionUiState = filterUiState.fundingSum7Days,
            onMathConditionCheckedChange = onFundingSum7DaysEnabledChanged,
            onMathConditionChanged = onFundingSum7DaysConditionChange,
            onValueChanged = onFundingSum7DaysValueChanged
        )

        MathConditionRow(
            label = stringResource(R.string.funding_14d),
            mathConditionUiState = filterUiState.fundingSum14Days,
            onMathConditionCheckedChange = onFundingSum14DaysEnabledChanged,
            onMathConditionChanged = onFundingSum14DaysConditionChange,
            onValueChanged = onFundingSum14DaysValueChanged
        )
    }
}

@Composable
private fun LogicalCondition(
    logicalConditionUiStateList: List<LogicalConditionUiState>,
    onLogicalConditionSelected: (LogicalConditionUiState, Boolean) -> Unit,
) {
    Row {
        logicalConditionUiStateList.forEach { logicalCondition ->
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = (logicalCondition.isSelected),
                    onClick = {
                        onLogicalConditionSelected(logicalCondition, !logicalCondition.isSelected)
                    }
                )
                Text(
                    text = logicalCondition.name,
                )
            }
        }
    }
}

@Composable
private fun MathConditionRow(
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
            text = mathConditionUiState.units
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

