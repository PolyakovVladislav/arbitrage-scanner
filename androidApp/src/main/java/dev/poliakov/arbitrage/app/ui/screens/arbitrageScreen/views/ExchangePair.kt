package dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.views

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import dev.poliakov.arbitrage.app.domain.models.exchange.PositionType
import dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.models.ExchangePairUiState
import dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.models.ExchangeUiState
import dev.poliakov.arbitrage.app.ui.utils.UiState
import dev.poliakov.arbitrage.app.ui.views.Icon

@Composable
fun ExchangePair(
    modifier: Modifier = Modifier,
    onTokenClicked: () -> Unit,
    tokenColumnWidth: Dp,
    exchangeColumnWidth: Dp,
    fundingColumnWidth: Dp,
    limitsColumnWidth: Dp,
    fundingTimerColumnWidth: Dp,
    fundingSpreadColumnWidth: Dp,
    fundingSpread8hColumnWidth: Dp,
    spreadColumnWidth: Dp,
    fundingHistoryColumnWidth: Dp,
    stabilityColumnWidth: Dp,
    singleLaneFontSize: TextUnit,
    doubleLaneFontSize: TextUnit,
    tripleLaneFontSize: TextUnit,
    scrollState: ScrollState,
    token: String,
    exchangePair: ExchangePairUiState,
    onPinClicked: () -> Unit
) {
    Row(modifier) {
        Box(
            modifier = Modifier
                .width(tokenColumnWidth)
                .fillMaxHeight(),
        ) {
            TextButton(
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .align(Alignment.Center),
                contentPadding = PaddingValues(horizontal = 2.dp),
                onClick = onTokenClicked
            ) {
                Text(
                    style = TextStyle(
                        fontSize = singleLaneFontSize,
                        textDecoration = TextDecoration.Underline,
                        fontWeight = FontWeight.Bold
                    ),
                    text = token,
                    modifier = Modifier.fillMaxWidth(1f),
                    textAlign = TextAlign.Start
                )
            }
            Row(
                Modifier
                    .wrapContentWidth()
                    .align(Alignment.TopEnd)
            ) {
                Icon(
                    modifier = Modifier
                        .padding(2.dp)
                        .size(12.dp)
                        .clickable { onPinClicked() },
                    imageVector = if (exchangePair.pinnedUiState.isPinned) {
                        Icons.Filled.Favorite
                    } else {
                        Icons.Filled.FavoriteBorder
                    }
                )
            }
        }
        VerticalDivider(Modifier.fillMaxHeight())

        Row(
            modifier = Modifier
                .horizontalScroll(scrollState),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExchangePair(
                modifier = Modifier.width(exchangeColumnWidth),
                exchangePair = exchangePair,
                fontSize = doubleLaneFontSize
            )
            VerticalDivider(Modifier.fillMaxHeight())
            FundingPair(
                modifier = Modifier.width(fundingColumnWidth),
                exchangePair = exchangePair,
                fontSize = doubleLaneFontSize
            )
            VerticalDivider(Modifier.fillMaxHeight())
            FundingTimerPair(
                modifier = Modifier.width(fundingTimerColumnWidth),
                exchangePair = exchangePair,
                fontSize = doubleLaneFontSize
            )
            VerticalDivider(Modifier.fillMaxHeight())
            FundingSpread(
                modifier = Modifier
                    .width(fundingSpreadColumnWidth)
                    .fillMaxHeight(1f),
                fundingFeeSpread = exchangePair.fundingFeeSpread,
                fundingFeeSpreadColor = exchangePair.fundingFeeSpreadColor,
                fontSize = singleLaneFontSize
            )
            VerticalDivider(Modifier.fillMaxHeight())
            FundingSpread(
                modifier = Modifier
                    .width(fundingSpread8hColumnWidth)
                    .fillMaxHeight(1f),
                fundingFeeSpread = exchangePair.predictedFundingFee8h,
                fundingFeeSpreadColor = exchangePair.predictedFundingFee8hColor,
                fontSize = singleLaneFontSize
            )
            VerticalDivider(Modifier.fillMaxHeight())
            Spread(
                modifier = Modifier
                    .width(spreadColumnWidth)
                    .fillMaxHeight(1f),
                exchangePair = exchangePair,
                fontSize = singleLaneFontSize
            )
            VerticalDivider(Modifier.fillMaxHeight())
            LimitPair(
                modifier = Modifier.width(limitsColumnWidth),
                exchangePair = exchangePair,
                fontSize = doubleLaneFontSize
            )
            VerticalDivider(Modifier.fillMaxHeight())
            FundingHistoryPair(
                modifier = Modifier.width(fundingHistoryColumnWidth),
                fundingSpread = exchangePair.fundingFeeSpread24h,
                fundingHistoryUiState1 = exchangePair.exchangeUiState1.fundingFee24h,
                fundingHistoryUiState2 = exchangePair.exchangeUiState2.fundingFee24h,
                fontSize = tripleLaneFontSize
            )
            VerticalDivider(Modifier.fillMaxHeight())
            FundingHistoryStabilityRate(
                modifier = Modifier.width(stabilityColumnWidth),
                stabilityRate = exchangePair.fundingFeeSpread24hStabilityRate,
                fontSize = singleLaneFontSize
            )
            VerticalDivider(Modifier.fillMaxHeight())
            FundingHistoryPair(
                modifier = Modifier.width(fundingHistoryColumnWidth),
                fundingSpread = exchangePair.fundingFeeSpread2d,
                fundingHistoryUiState1 = exchangePair.exchangeUiState1.fundingFee2d,
                fundingHistoryUiState2 = exchangePair.exchangeUiState2.fundingFee2d,
                fontSize = tripleLaneFontSize
            )
            VerticalDivider(Modifier.fillMaxHeight())
            FundingHistoryStabilityRate(
                modifier = Modifier.width(stabilityColumnWidth),
                stabilityRate = exchangePair.fundingFeeSpread2dStabilityRate,
                fontSize = singleLaneFontSize
            )
            VerticalDivider(Modifier.fillMaxHeight())
            FundingHistoryPair(
                modifier = Modifier.width(fundingHistoryColumnWidth),
                fundingSpread = exchangePair.fundingFeeSpread3d,
                fundingHistoryUiState1 = exchangePair.exchangeUiState1.fundingFee3d,
                fundingHistoryUiState2 = exchangePair.exchangeUiState2.fundingFee3d,
                fontSize = tripleLaneFontSize
            )
            VerticalDivider(Modifier.fillMaxHeight())
            FundingHistoryStabilityRate(
                modifier = Modifier.width(stabilityColumnWidth),
                stabilityRate = exchangePair.fundingFeeSpread3dStabilityRate,
                fontSize = singleLaneFontSize
            )
            VerticalDivider(Modifier.fillMaxHeight())
            FundingHistoryPair(
                modifier = Modifier.width(fundingHistoryColumnWidth),
                fundingSpread = exchangePair.fundingFeeSpread7d,
                fundingHistoryUiState1 = exchangePair.exchangeUiState1.fundingFee7d,
                fundingHistoryUiState2 = exchangePair.exchangeUiState2.fundingFee7d,
                fontSize = tripleLaneFontSize
            )
            VerticalDivider(Modifier.fillMaxHeight())
            FundingHistoryStabilityRate(
                modifier = Modifier.width(stabilityColumnWidth),
                stabilityRate = exchangePair.fundingFeeSpread7dStabilityRate,
                fontSize = singleLaneFontSize
            )
            VerticalDivider(Modifier.fillMaxHeight())
            FundingHistoryPair(
                modifier = Modifier.width(fundingHistoryColumnWidth),
                fundingSpread = exchangePair.fundingFeeSpread14d,
                fundingHistoryUiState1 = exchangePair.exchangeUiState1.fundingFee14d,
                fundingHistoryUiState2 = exchangePair.exchangeUiState2.fundingFee14d,
                fontSize = tripleLaneFontSize
            )
            VerticalDivider(Modifier.fillMaxHeight())
            FundingHistoryStabilityRate(
                modifier = Modifier.width(stabilityColumnWidth),
                stabilityRate = exchangePair.fundingFeeSpread14dStabilityRate,
                fontSize = singleLaneFontSize
            )
        }
    }
}

@Composable
fun ExchangePair(
    modifier: Modifier,
    exchangePair: ExchangePairUiState,
    fontSize: TextUnit
) {
    Column(modifier) {
        ExchangePairRow(
            modifier = Modifier.fillMaxHeight(0.5f),
            exchange = exchangePair.exchangeUiState1,
            fontSize = fontSize
        )
        ExchangePairRow(
            modifier = Modifier.fillMaxHeight(1f),
            exchange = exchangePair.exchangeUiState2,
            fontSize = fontSize
        )
    }
}

val iconShort: ImageVector get() = Icons.Default.KeyboardArrowDown
val iconLong: ImageVector get() = Icons.Default.KeyboardArrowUp
val colorShort: Color get() = Color.Red
val colorLong: Color get() = Color.Green

@Composable
private fun ExchangePairRow(
    modifier: Modifier,
    exchange: ExchangeUiState,
    fontSize: TextUnit
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            modifier = Modifier.fillMaxWidth(0.16f),
            imageVector = when (exchange.positionType) {
                PositionType.Long -> iconLong
                PositionType.Short -> iconShort
            },
            tint = when (exchange.positionType) {
                PositionType.Long -> colorLong
                PositionType.Short -> colorShort
            }
        )
        Text(
            modifier = Modifier.fillMaxWidth(1f),
            text = exchange.exchange,
            style = TextStyle(fontSize = fontSize)
        )
    }
}

@Composable
fun FundingPair(
    modifier: Modifier,
    exchangePair: ExchangePairUiState,
    fontSize: TextUnit
) {
    Column(modifier = modifier) {
        FundingRow(
            modifier = Modifier.fillMaxHeight(0.5f),
            exchange = exchangePair.exchangeUiState1,
            fontSize = fontSize
        )
        FundingRow(
            modifier = Modifier.fillMaxHeight(1f),
            exchange = exchangePair.exchangeUiState2,
            fontSize = fontSize
        )
    }
}

@Composable
private fun FundingRow(
    modifier: Modifier,
    exchange: ExchangeUiState,
    fontSize: TextUnit
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LoadingBox(
            modifier = Modifier
                .fillMaxWidth(0.6f)
                .fillMaxHeight(1f),
            progressBarAlignment = Alignment.TopEnd,
            showLoadingBar = exchange.fundingFee.isLoading
        ) {
            Text(
                modifier = Modifier
                    .fillMaxWidth(1f)
                    .padding(start = 4.dp)
                    .align(Alignment.Center),
                text = exchange.fundingFee.data!!,
                style = TextStyle(fontSize = fontSize)
            )
        }
        LoadingBox(
            modifier = Modifier
                .fillMaxWidth(1f)
                .fillMaxHeight(1f),
            progressBarAlignment = Alignment.TopEnd,
            showLoadingBar = exchange.fundingTimeRate.isLoading
        ) {
            Text(
                modifier = Modifier
                    .padding(end = 4.dp)
                    .align(Alignment.CenterEnd),
                text = exchange.fundingTimeRate.data!!,
                textAlign = TextAlign.End,
                style = TextStyle(fontSize = fontSize)
            )
        }
    }
}

@Composable
private fun FundingTimerPair(
    modifier: Modifier,
    exchangePair: ExchangePairUiState,
    fontSize: TextUnit
) {
    Column(modifier = modifier) {
        LoadingBox(
            modifier = Modifier
                .fillMaxWidth(1f)
                .fillMaxHeight(0.5f),
            progressBarAlignment = Alignment.TopEnd,
            showLoadingBar = exchangePair.exchangeUiState1.fundingClock.isLoading
        ) {
            Text(
                modifier = Modifier.align(Alignment.Center),
                text = exchangePair.exchangeUiState1.fundingClock.data!!,
                textAlign = TextAlign.Center,
                style = TextStyle(fontSize = fontSize)
            )
        }
        LoadingBox(
            modifier = Modifier
                .fillMaxWidth(1f)
                .fillMaxHeight(1f),
            progressBarAlignment = Alignment.TopEnd,
            showLoadingBar = exchangePair.exchangeUiState2.fundingClock.isLoading
        ) {
            Text(
                modifier = Modifier.align(Alignment.Center),
                text = exchangePair.exchangeUiState2.fundingClock.data!!,
                textAlign = TextAlign.Center,
                style = TextStyle(fontSize = fontSize)
            )
        }
    }
}

@Composable
fun FundingSpread(
    modifier: Modifier,
    fundingFeeSpread: UiState<String>,
    fundingFeeSpreadColor: Color,
    fontSize: TextUnit
) {
    LoadingBox(
        modifier = modifier.background(color = fundingFeeSpreadColor),
        progressBarAlignment = Alignment.TopEnd,
        showLoadingBar = fundingFeeSpread.isLoading
    ) {
        val fundingSpread = if (fundingFeeSpread.isError) {
            fundingFeeSpread.extractErrorMessage()
        } else {
            fundingFeeSpread.data!!
        }

        Text(
            modifier = Modifier
                .fillMaxWidth(1f)
                .align(Alignment.Center)
                .wrapContentHeight(Alignment.CenterVertically),
            text = fundingSpread,
            textAlign = TextAlign.Center,
            style = TextStyle(fontSize = fontSize)
        )
    }
}

@Composable
fun Spread(
    modifier: Modifier,
    exchangePair: ExchangePairUiState,
    fontSize: TextUnit
) {
    LoadingBox(
        modifier = modifier
            .background(color = exchangePair.spreadColor)
            .fillMaxWidth(1f)
            .wrapContentHeight(Alignment.CenterVertically),
        progressBarAlignment = Alignment.TopEnd,
        showLoadingBar = exchangePair.spread.isLoading
    ) {
        Text(
            modifier = modifier
                .fillMaxWidth(1f)
                .wrapContentHeight(Alignment.CenterVertically),
            text = exchangePair.spread.data ?: exchangePair.spread.extractErrorMessage(),
            textAlign = TextAlign.Center,
            style = TextStyle(fontSize = fontSize)
        )
    }
}

@Composable
private fun LimitPair(
    modifier: Modifier,
    exchangePair: ExchangePairUiState,
    fontSize: TextUnit
) {
    LoadingBox(
        modifier = modifier.fillMaxSize(),
        progressBarAlignment = Alignment.TopEnd,
        showLoadingBar = exchangePair.exchangeUiState1.limit.isLoading || exchangePair.exchangeUiState2.limit.isLoading
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.5f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = exchangePair.exchangeUiState1.limit.data
                        ?: exchangePair.exchangeUiState1.limit.extractErrorMessage(),
                    textAlign = TextAlign.Center,
                    style = TextStyle(fontSize = fontSize)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = exchangePair.exchangeUiState2.limit.data
                        ?: exchangePair.exchangeUiState2.limit.extractErrorMessage(),
                    textAlign = TextAlign.Center,
                    style = TextStyle(fontSize = fontSize)
                )
            }
        }
    }
}

@Composable
fun FundingHistoryPair(
    modifier: Modifier,
    fundingSpread: String,
    fundingHistoryUiState1: UiState<String>,
    fundingHistoryUiState2: UiState<String>,
    fontSize: TextUnit
) {
    LoadingBox(
        modifier = modifier.fillMaxSize(),
        progressBarAlignment = Alignment.TopEnd,
        showLoadingBar = fundingHistoryUiState1.isLoading || fundingHistoryUiState2.isLoading
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.33f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = fundingHistoryUiState1.data
                        ?: fundingHistoryUiState1.extractErrorMessage(),
                    style = TextStyle(fontSize = fontSize),
                    textAlign = TextAlign.Center
                )
            }

            HorizontalDivider()

            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.5f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = fundingSpread,
                    style = TextStyle(
                        fontSize = fontSize,
                        fontWeight = FontWeight.Bold
                    ),
                    textAlign = TextAlign.Center
                )
            }

            HorizontalDivider()

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = fundingHistoryUiState2.data
                        ?: fundingHistoryUiState2.extractErrorMessage(),
                    textAlign = TextAlign.Center,
                    style = TextStyle(fontSize = fontSize)
                )
            }
        }

    }
}

@Composable
private fun FundingHistoryStabilityRate(
    modifier: Modifier,
    stabilityRate: UiState<String>,
    fontSize: TextUnit
) {
    LoadingBox(
        modifier = modifier.fillMaxSize(),
        progressBarAlignment = Alignment.TopEnd,
        showLoadingBar = stabilityRate.isLoading
    ) {
        Text(
            modifier = Modifier.align(Alignment.Center),
            text = stabilityRate.data!!,
            textAlign = TextAlign.Center,
            style = TextStyle(fontSize = fontSize)
        )
    }
}

@Composable
private fun LoadingBox(
    modifier: Modifier = Modifier,
    showLoadingBar: Boolean,
    progressBarAlignment: Alignment,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier) {
        content()
        if (showLoadingBar) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(progressBarAlignment)
                    .size(8.dp)
            )
        }
    }
}
