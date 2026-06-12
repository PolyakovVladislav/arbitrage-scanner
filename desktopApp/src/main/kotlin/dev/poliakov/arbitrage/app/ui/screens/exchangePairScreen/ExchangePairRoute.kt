package dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.poliakov.arbitrage.app.domain.models.exchange.Interval
import dev.poliakov.arbitrage.app.domain.models.exchange.PositionType
import dev.poliakov.arbitrage.app.ui.Strings
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models.ChartData
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models.ExchangePairUiState
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models.ExchangeUiState
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models.SpreadsUiState
import dev.poliakov.arbitrage.app.ui.utils.ColoredUiState
import dev.poliakov.arbitrage.app.ui.utils.UiState
import dev.poliakov.arbitrage.app.ui.views.Icon
import dev.poliakov.arbitrage.di.koinInject
import dev.poliakov.arbitrage.utils.toast

@Composable
fun ExchangePairRoute(
    token: String,
    exchangeNameOne: String,
    positionTypeOne: String,
    exchangeNameTwo: String,
    positionTypeTwo: String,
    viewModel: ExchangePairViewModel = koinInject()
) {
    LaunchedEffect(token, exchangeNameOne, positionTypeOne, exchangeNameTwo, positionTypeTwo) {
        viewModel.loadExchangePair(
            token,
            exchangeNameOne,
            positionTypeOne,
            exchangeNameTwo,
            positionTypeTwo
        )
    }

    val pairState =
        viewModel.exchangePairExtendedScreenState.collectAsState()

    val spreadsState =
        viewModel.spreadsScreenState.collectAsState()

    val historySpreadsState =
        viewModel.historySpreadsScreenState.collectAsState()

    val historyFundingState =
        viewModel.historyFundingScreenState.collectAsState()

    if (pairState.value.isLoading || pairState.value.data == null) {
        Box(modifier = Modifier.fillMaxSize()) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(150.dp)
            )
        }
    } else {
        ExchangePairScreen(
            uiState = pairState.value.data!!,
            spreadsUiState = spreadsState.value.data,
            spreadsLoading = spreadsState.value.isLoading,
            historySpreadsChartData = historySpreadsState.value.data,
            historySpreadsLoading = historySpreadsState.value.isLoading,
            historyFundingChartData = historyFundingState.value.data,
            historyFundingLoading = historyFundingState.value.isLoading,
            selectedInterval = viewModel.selectedInterval.collectAsState().value,
            onIntervalSelected = viewModel::onIntervalSelected,
            onSpreadTabSelected = viewModel::onSpreadTabSelected,
            onSwitchClicked = {
                viewModel.onSwitchPositionClicked(
                    token,
                    exchangeNameOne,
                    positionTypeOne,
                    exchangeNameTwo,
                    positionTypeTwo
                )
            },
            onPinClicked = {
                viewModel.onPinClicked(
                    token,
                    exchangeNameOne,
                    positionTypeOne,
                    exchangeNameTwo,
                    positionTypeTwo
                )
            }
        )
    }

    pairState.value.toast?.let { toast(it) }
    spreadsState.value.toast?.let { toast(it) }
    historySpreadsState.value.toast?.let { toast(it) }
    historyFundingState.value.toast?.let { toast(it) }
}

@Composable
private fun ExchangePairScreen(
    uiState: ExchangePairUiState,
    spreadsUiState: SpreadsUiState?,
    spreadsLoading: Boolean,
    historySpreadsChartData: ChartData?,
    historySpreadsLoading: Boolean,
    historyFundingChartData: ChartData?,
    historyFundingLoading: Boolean,
    selectedInterval: Interval,
    onIntervalSelected: (Interval) -> Unit,
    onSpreadTabSelected: (Int) -> Unit,
    onSwitchClicked: () -> Unit,
    onPinClicked: () -> Unit
) {
    var isAnyChartInteracting by remember { mutableStateOf(false) }
    val screenScrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .padding(8.dp)
            .verticalScroll(
                state = screenScrollState,
                enabled = isAnyChartInteracting.not()
            )
    ) {

        Row {
            Column(
                Modifier
                    .fillMaxWidth(0.4f)
                    .padding(top = 1.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    text = uiState.token,
                    style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        modifier = Modifier
                            .padding(top = 8.dp, end = 4.dp)
                            .size(24.dp)
                            .clickable { onSwitchClicked() },
                        imageVector = Icons.Default.SwapHoriz
                    )

                    Icon(
                        modifier = Modifier
                            .padding(top = 8.dp, start = 4.dp)
                            .size(24.dp)
                            .clickable { onPinClicked() },
                        imageVector = if (uiState.pinnedUiState.isPinned) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder
                    )
                }
            }

            Column {
                // next funding / 8h funding Р В±Р ВµРЎР‚РЎвЂР С Р С‘Р В· ExchangePairUiState
                LabelValueRow(
                    modifier = Modifier.fillMaxWidth(),
                    labelWidthFraction = 0.55f,
                    label = Strings.next_funding,
                    value = uiState.nextFundingFeeSpread
                )
                LabelValueRow(
                    modifier = Modifier.fillMaxWidth(),
                    labelWidthFraction = 0.55f,
                    label = Strings.fund_8h,
                    value = uiState.predictedFundingFee8h
                )

                // open / close spread РІР‚вЂњ Р С‘Р В· SpreadsUiState
                val openSpreadState: ColoredUiState<String> =
                    spreadsUiState?.openSpread
                        ?: if (spreadsLoading) {
                            ColoredUiState.Loading("", Color.Unspecified)
                        } else {
                            ColoredUiState.Success("", Color.Unspecified)
                        }

                val closeSpreadState: ColoredUiState<String> =
                    spreadsUiState?.closeSpread
                        ?: if (spreadsLoading) {
                            ColoredUiState.Loading("", Color.Unspecified)
                        } else {
                            ColoredUiState.Success("", Color.Unspecified)
                        }

                LabelValueRow(
                    modifier = Modifier.fillMaxWidth(),
                    labelWidthFraction = 0.55f,
                    label = Strings.open_spread,
                    value = openSpreadState
                )
                LabelValueRow(
                    modifier = Modifier.fillMaxWidth(),
                    labelWidthFraction = 0.55f,
                    label = Strings.close_spread,
                    value = closeSpreadState
                )
            }
        }

        // --------- ask/bid Р СР В°Р С—Р С—Р С‘Р Р…Р С– (short/long) ---------

        fun defaultPriceUi(loading: Boolean): UiState<String> =
            if (loading) UiState.Loading("") else UiState.Success("")

        val isFirstShort =
            uiState.exchangeUiState1.positionTypeUiState.positionType == PositionType.Short

        val card1Ask: UiState<String>
        val card1Bid: UiState<String>
        val card2Ask: UiState<String>
        val card2Bid: UiState<String>

        if (isFirstShort) {
            // Р С—Р ВµРЎР‚Р Р†Р В°РЎРЏ Р С”Р В°РЎР‚РЎвЂљР С•РЎвЂЎР С”Р В° РІР‚вЂќ short, Р Р†РЎвЂљР С•РЎР‚Р В°РЎРЏ РІР‚вЂќ long
            card1Ask = spreadsUiState?.shortAsk ?: defaultPriceUi(spreadsLoading)
            card1Bid = spreadsUiState?.shortBid ?: defaultPriceUi(spreadsLoading)
            card2Ask = spreadsUiState?.longAsk ?: defaultPriceUi(spreadsLoading)
            card2Bid = spreadsUiState?.longBid ?: defaultPriceUi(spreadsLoading)
        } else {
            // Р С—Р ВµРЎР‚Р Р†Р В°РЎРЏ Р С”Р В°РЎР‚РЎвЂљР С•РЎвЂЎР С”Р В° РІР‚вЂќ long, Р Р†РЎвЂљР С•РЎР‚Р В°РЎРЏ РІР‚вЂќ short
            card1Ask = spreadsUiState?.longAsk ?: defaultPriceUi(spreadsLoading)
            card1Bid = spreadsUiState?.longBid ?: defaultPriceUi(spreadsLoading)
            card2Ask = spreadsUiState?.shortAsk ?: defaultPriceUi(spreadsLoading)
            card2Bid = spreadsUiState?.shortBid ?: defaultPriceUi(spreadsLoading)
        }

        Row(
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            ExchangeCard(
                modifier = Modifier
                    .fillMaxWidth(0.5f),
                uiState = uiState.exchangeUiState1,
                ask = card1Ask,
                bid = card1Bid
            )
            Spacer(
                modifier = Modifier.size(4.dp)
            )
            ExchangeCard(
                modifier = Modifier.fillMaxWidth(),
                uiState = uiState.exchangeUiState2,
                ask = card2Ask,
                bid = card2Bid
            )
        }

        // ---------- Funding history chart ----------
        when {
            historyFundingChartData != null -> {
                FundingsChart(
                    chartData = historyFundingChartData,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .padding(vertical = 24.dp, horizontal = 8.dp),
                    onInteractionChanged = { interacting ->
                        isAnyChartInteracting = interacting
                    }
                )
            }

            historyFundingLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .padding(vertical = 24.dp, horizontal = 8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }

        // ---------- Tabs ----------
        TabRow(
            selectedTabIndex = uiState.selectedTabIndex,
        ) {
            val tabs = listOf(
                Strings.history_spreads,
                Strings.realtime_spreads
            )
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = uiState.selectedTabIndex == index,
                    onClick = { onSpreadTabSelected(index) },
                    text = { Text(title) }
                )
            }
        }

        // ---------- Spreads charts ----------
        if (uiState.selectedTabIndex == 0) {
            // History spreads tab
            // Interval selection chips
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(Interval.entries) { interval ->
                    FilterChip(
                        selected = selectedInterval == interval,
                        onClick = { onIntervalSelected(interval) },
                        label = {
                            Text(
                                text = when (interval) {
                                    Interval.ONE_MINUTE -> "1m"
                                    Interval.FIVE_MINUTES -> "5m"
                                    Interval.FIFTEEN_MINUTES -> "15m"
                                    Interval.ONE_HOUR -> "1h"
                                    Interval.FOUR_HOURS -> "4h"
                                    Interval.ONE_DAY -> "1d"
                                }
                            )
                        }
                    )
                }
            }

            when {
                historySpreadsChartData != null -> {
                    HistorySpreadsChart(
                        chartData = historySpreadsChartData,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .padding(vertical = 24.dp, horizontal = 8.dp),
                        selectedInterval = selectedInterval,
                        onInteractionChanged = { interacting ->
                            isAnyChartInteracting = interacting
                        }
                    )
                }

                historySpreadsLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .padding(vertical = 24.dp, horizontal = 8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
        } else {
            // Realtime spreads tab
            val realtimeChartData = spreadsUiState?.realtimeSpreadChartData

            when {
                realtimeChartData != null -> {
                    RealtimeSpreadsChart(
                        chartData = realtimeChartData,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .padding(bottom = 24.dp, start = 8.dp, end = 8.dp),
                        onInteractionChanged = { interacting ->
                            isAnyChartInteracting = interacting
                        }
                    )
                }

                spreadsLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .padding(bottom = 24.dp, start = 8.dp, end = 8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExchangeCard(
    modifier: Modifier = Modifier,
    uiState: ExchangeUiState,
    ask: UiState<String>,
    bid: UiState<String>
) {
    Card(
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .padding(8.dp)
        ) {
            Row {
                Icon(
                    imageVector = uiState.positionTypeUiState.imageVector,
                    tint = uiState.positionTypeUiState.imageVectorTint
                )
                Text(
                    uiState.exchangeName
                )
            }

            LabelValueRow(
                labelWidthFraction = 0.4f,
                label = Strings.ask,
                value = ask
            )

            LabelValueRow(
                labelWidthFraction = 0.4f,
                label = Strings.bid,
                value = bid
            )

            LabelValueRow(
                labelWidthFraction = 0.45f,
                label = Strings.time_rate,
                value = uiState.fundingTimeRate
            )
            LabelValueRow(
                labelWidthFraction = 0.55f,
                label = Strings.funding,
                value = uiState.fundingFee
            )
            LabelValueRow(
                labelWidthFraction = 0.45f,
                label = Strings.time,
                value = uiState.fundingClock
            )
            LabelValueRow(
                labelWidthFraction = 0.5f,
                label = Strings.trade_24h,
                value = uiState.amount24h
            )
            LabelValueRow(
                labelWidthFraction = 0.45f,
                label = Strings.limit,
                value = uiState.limit
            )
        }
    }
}

@Composable
private fun LabelValueRow(
    modifier: Modifier = Modifier,
    labelWidthFraction: Float,
    label: String,
    value: ColoredUiState<String>
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Text(
            modifier = Modifier.fillMaxWidth(labelWidthFraction),
            text = label
        )
        LoadingBox(
            modifier = Modifier.fillMaxWidth(),
            showLoadingBar = value.isLoading
        ) {
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = value.data ?: value.extractErrorMessage(),
                color = value.color,
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
private fun LabelValueRow(
    modifier: Modifier = Modifier,
    labelWidthFraction: Float,
    label: String,
    value: UiState<String>
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Text(
            modifier = Modifier.fillMaxWidth(labelWidthFraction),
            text = label
        )
        LoadingBox(
            modifier = Modifier.fillMaxWidth(),
            showLoadingBar = value.isLoading
        ) {
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = value.data ?: value.extractErrorMessage(),
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
private fun LabelValueRow(
    modifier: Modifier = Modifier,
    labelWidthFraction: Float,
    label: String,
    value: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Text(
            modifier = Modifier.fillMaxWidth(labelWidthFraction),
            text = label
        )
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = value,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun LoadingBox(
    modifier: Modifier = Modifier,
    showLoadingBar: Boolean,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(if (showLoadingBar) 0.8f else 1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            content()
        }
        if (showLoadingBar) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
            ) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(16.dp)
                        .align(Alignment.CenterEnd)
                )
            }
        }
    }
}



