package dev.poliakov.arbitrage.app.ui.screens.alarmsScreen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.poliakov.arbitrage.app.ui.Strings
import dev.poliakov.arbitrage.app.ui.screens.alarmsScreen.models.AlarmItemUiState
import dev.poliakov.arbitrage.app.ui.screens.alarmsScreen.models.AlarmsScreenUiState
import dev.poliakov.arbitrage.di.koinInject
import dev.poliakov.arbitrage.utils.toast

@Composable
fun AlarmsRoute(
    viewModel: AlarmsViewModel = koinInject(),
    onAlarmClicked: (Int?) -> Unit
) {
    val alarmsScreenUiState = viewModel.alarmsScreenUiState.collectAsState()

    if (alarmsScreenUiState.value == null) {
        Box(modifier = Modifier.fillMaxSize(1f)) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxSize(0.25f)
            )
        }
    } else {
        AlarmsScreen(
            alarmsScreenUiState = alarmsScreenUiState.value!!,
            onAlarmsSwitchClicked = viewModel::onAlarmsSwitchClicked,
            onAlarmSwitchClicked = viewModel::onAlarmSwitchClicked,
            onMarketDataFetchFrequencyChange = viewModel::onMarketDataFetchFrequencyChange,
            onFundingDataFetchFrequencyChange = viewModel::onFundingDataFetchFrequencyChange,
            onDeleteAlarmClicked = viewModel::onDeleteAlarmClicked,
            onAlarmClicked = onAlarmClicked,
            onAddAlarmClicked = { onAlarmClicked(null) }
        )

        if (alarmsScreenUiState.value!!.toast != null) {
            toast(alarmsScreenUiState.value!!.toast!!)
        }
    }
}

@Composable
private fun AlarmsScreen(
    alarmsScreenUiState: AlarmsScreenUiState,
    onAlarmsSwitchClicked: (Boolean) -> Unit,
    onAlarmSwitchClicked: (Int, Boolean) -> Unit,
    onMarketDataFetchFrequencyChange: (String) -> Unit,
    onFundingDataFetchFrequencyChange: (String) -> Unit,
    onDeleteAlarmClicked: (AlarmItemUiState) -> Unit,
    onAlarmClicked: (Int) -> Unit,
    onAddAlarmClicked: () -> Unit
) {
    val marketDataFetchFrequencyTextFieldValue = remember {
        mutableStateOf(alarmsScreenUiState.marketDataFetchFrequency)
    }
    val fundingDataFetchFrequencyTextFieldValue = remember {
        mutableStateOf(alarmsScreenUiState.fundingDataFetchFrequency)
    }
    Column {
        Row(
            modifier = Modifier.padding(8.dp)
        ) {
            Text(
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .align(Alignment.CenterVertically),
                text = Strings.fetching_working_in_background
            )
            Switch(
                modifier = Modifier
                    .padding(end = 32.dp)
                    .fillMaxWidth(1f),
                checked = alarmsScreenUiState.backgroundDataFetching,
                onCheckedChange = onAlarmsSwitchClicked
            )
        }
        Row(
            modifier = Modifier.padding(8.dp)
        ) {
            Text(
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .align(Alignment.CenterVertically),
                text = Strings.market_data_update_frequency
            )
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = marketDataFetchFrequencyTextFieldValue.value,
                onValueChange = { newValue ->
                    marketDataFetchFrequencyTextFieldValue.value = newValue
                    onMarketDataFetchFrequencyChange(newValue)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }
        Row(
            modifier = Modifier.padding(8.dp)
        ) {
            Text(
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .align(Alignment.CenterVertically),
                text = Strings.funding_data_update_frequency
            )
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = fundingDataFetchFrequencyTextFieldValue.value,
                onValueChange = { newValue ->
                    fundingDataFetchFrequencyTextFieldValue.value = newValue
                    onFundingDataFetchFrequencyChange(newValue)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp)
        )

        LazyColumn {
            itemsIndexed(
                items = alarmsScreenUiState.alarms,
                key = { _, alarmUiState -> alarmUiState.id }
            ) { alarmItemUiStateIndex, alarmUiState ->
                AlarmItem(
                    alarmItemUiState = alarmUiState,
                    onAlarmItemClicked = { onAlarmClicked(alarmUiState.id) },
                    onSwitchClicked = { isEnabled ->
                        onAlarmSwitchClicked(alarmUiState.id, isEnabled)
                    },
                    onDeleteClicked = {
                        onDeleteAlarmClicked(alarmUiState)
                    }
                )
            }
        }

        Button(
            modifier = Modifier
                .wrapContentHeight()
                .align(Alignment.CenterHorizontally),
            onClick = {
                onAddAlarmClicked()
            }
        ) {
            Text(
                text = Strings.add_alarm
            )
        }
    }
}


