package dev.poliakov.arbitrage.app.ui.screens.alarmsScreen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.poliakov.arbitrage.R
import dev.poliakov.arbitrage.app.ui.screens.alarmsScreen.models.AlarmItemUiState
import dev.poliakov.arbitrage.app.ui.views.Icon

@Composable
fun AlarmItem(
    alarmItemUiState: AlarmItemUiState,
    onAlarmItemClicked: () -> Unit,
    onSwitchClicked: (Boolean) -> Unit,
    onDeleteClicked: () -> Unit,
) {
    Column(
        modifier = Modifier
            .padding(16.dp)
            .clickable {
                onAlarmItemClicked()
            }
    ) {
        Switch(
            checked = alarmItemUiState.isEnabled,
            onCheckedChange = onSwitchClicked
        )

        Row {
            Text(
                modifier = Modifier.fillMaxWidth(0.5f),
                text = stringResource(R.string.tokens)
            )

            Text(
                modifier = Modifier.padding(start = 4.dp, end = 8.dp),
                text = alarmItemUiState.tokens
            )
        }

        Row {
            Text(
                modifier = Modifier.fillMaxWidth(0.5f),
                text = stringResource(R.string.excluded_tokens)
            )

            Text(
                modifier = Modifier.padding(start = 4.dp, end = 8.dp),
                text = alarmItemUiState.excludedTokens
            )
        }

        Text(
            text = alarmItemUiState.exchanges
        )

        if (alarmItemUiState.fundingSpreadConditionState.mathConditionEnabled) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    modifier = Modifier.fillMaxWidth(0.7f),
                    text = stringResource(R.string.funding_spread_condition)
                )
                Text(
                    modifier = Modifier.fillMaxWidth(0.5f),
                    text = alarmItemUiState.fundingSpreadConditionState.mathCondition
                )
                Text(
                    modifier = Modifier.fillMaxWidth(1f),
                    text = alarmItemUiState.fundingSpreadConditionState.value
                )
            }
        }

        if (alarmItemUiState.fundingSpreadConditionState.mathConditionEnabled &&
            alarmItemUiState.spreadConditionState.mathConditionEnabled
        ) {
            Text(
                modifier = Modifier
                    .fillMaxWidth(1f),
                textAlign = TextAlign.Center,
                text = alarmItemUiState.fundingAndSpreadCondition
            )
        }

        if (alarmItemUiState.spreadConditionState.mathConditionEnabled) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    modifier = Modifier.fillMaxWidth(0.7f),
                    text = stringResource(R.string.spread_condition)
                )
                Text(
                    modifier = Modifier.fillMaxWidth(0.5f),
                    text = alarmItemUiState.spreadConditionState.mathCondition
                )
                Text(
                    modifier = Modifier.fillMaxWidth(1f),
                    text = alarmItemUiState.spreadConditionState.value
                )
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 12.dp)
                    .align(Alignment.Center)
                    .size(36.dp),
                onClick = onDeleteClicked
            ) {
                Icon(
                    modifier = Modifier.size(36.dp),
                    imageVector = Icons.Default.Delete
                )
            }
        }

        HorizontalDivider()
    }
}