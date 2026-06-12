package dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.models.ArbitrageScreenUiState
import dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.models.ExchangePairUiState
import dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.models.SortingOrder
import dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.views.ExchangePair
import dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.views.Headers
import dev.poliakov.arbitrage.app.ui.utils.UiState
import dev.poliakov.arbitrage.utils.toast
import org.koin.androidx.compose.koinViewModel

@Composable
fun ArbitrageRoute(
    viewModel: ArbitrageViewModel = koinViewModel(),
    onTokenClicked: (String, String, String, String, String) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.runFetching()
                }

                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.cancelFetching()
                    viewModel.scheduleBackgroundFetching()
                }

                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
    }


    val exchangePairs = viewModel.arbitrageScreenUiState.collectAsStateWithLifecycle()

    ArbitrageScreen(
        state = exchangePairs.value,
        onSearchTextChanged = viewModel::onSearchTextChanged,
        onSearchClicked = viewModel::onSearchClicked,
        onCloseSearchClicked = viewModel::onCloseSearchClicked,
        onSortingOrderChanged = viewModel::onSortingOrderChanged,
        onPinClicked = viewModel::onPinClicked,
        onTokenClicked = onTokenClicked
    )

    if (exchangePairs.value.toast != null) {
        toast(exchangePairs.value.toast!!)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ArbitrageScreen(
    state: ArbitrageScreenUiState,
    onSearchTextChanged: (String) -> Unit,
    onSearchClicked: () -> Unit,
    onCloseSearchClicked: () -> Unit,
    onSortingOrderChanged: (SortingOrder) -> Unit,
    onPinClicked: (exchangePair: ExchangePairUiState) -> Unit,
    onTokenClicked: (String, String, String, String, String) -> Unit
) {
    val rowHeight = 40.dp
    val tokenColumnWidth = 70.dp
    val exchangeColumnWidth = 50.dp
    val fundingColumnWidth = 60.dp
    val fundingTimerColumnWidth = 50.dp
    val fundingSpreadColumnWidth = 50.dp
    val funding8hColumnWidth = 50.dp
    val spreadColumnWidth = 50.dp
    val limitsColumnWidth = 50.dp
    val fundingHistoryColumnWidth = 40.dp
    val stabilityColumnWidth = 50.dp

    val horizontalScrollState = rememberScrollState()
    Column {
        Headers(
            fontSize = 10.sp,
            searchTextFontSize = 8.sp,
            rowHeight = rowHeight,
            tokenColumnWidth = tokenColumnWidth,
            exchangeColumnWidth = exchangeColumnWidth,
            fundingColumnWidth = fundingColumnWidth,
            fundingTimerColumnWidth = fundingTimerColumnWidth,
            fundingSpreadColumnWidth = fundingSpreadColumnWidth,
            fundingSpread8hColumnWidth = funding8hColumnWidth,
            spreadColumnWidth = spreadColumnWidth,
            limitsColumnWidth = limitsColumnWidth,
            fundingHistoryColumnWidth = fundingHistoryColumnWidth,
            stabilityColumnWidth = stabilityColumnWidth,
            isSearchActive = state.isSearchActive,
            searchText = state.searchText,
            scrollState = horizontalScrollState,
            currentSortingOrder = state.sortingOrder,
            onSearchTextChanged = onSearchTextChanged,
            onSearchClicked = onSearchClicked,
            onCloseSearchClicked = onCloseSearchClicked,
            onSortingOrderChanged = onSortingOrderChanged
        )
        HorizontalDivider()
        val listState = rememberLazyListState()

        // LazyColumn keys each row by its own identity, so when live re-sorting moves the item that
        // was first on screen further down the list, Compose scrolls to keep that same item in view.
        // That's the right call once the user has scrolled into the list, but if they were pinned to
        // the very top we want to keep showing "whatever is #1 right now", not chase the old #1 down.
        val wasAtTop = remember(state.exchangePairs) {
            !listState.canScrollBackward
        }

        LaunchedEffect(state.exchangePairs) {
            if (wasAtTop) {
                listState.scrollToItem(0, 0)
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(
                items = state.exchangePairs,
                key = { _, exchangePair -> exchangePair.data!!.token + exchangePair.data.exchangeUiState1.exchange + exchangePair.data.exchangeUiState2.exchange }
            ) { i, exchangePair ->

                when (exchangePair) {
                    is UiState.Error -> {
                        Text(
                            exchangePair.message,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    is UiState.Loading, is UiState.Success -> {
                        ExchangePair(
                            modifier = Modifier
                                .height(rowHeight),
                            onTokenClicked = {
                                onTokenClicked(
                                    exchangePair.data.token,
                                    exchangePair.data.exchangeUiState1.exchange,
                                    exchangePair.data.exchangeUiState1.positionType.name,
                                    exchangePair.data.exchangeUiState2.exchange,
                                    exchangePair.data.exchangeUiState2.positionType.name,
                                )
                            },
                            tokenColumnWidth = tokenColumnWidth,
                            exchangeColumnWidth = exchangeColumnWidth,
                            fundingColumnWidth = fundingColumnWidth,
                            fundingTimerColumnWidth = fundingTimerColumnWidth,
                            fundingSpreadColumnWidth = fundingSpreadColumnWidth,
                            fundingSpread8hColumnWidth = funding8hColumnWidth,
                            spreadColumnWidth = spreadColumnWidth,
                            limitsColumnWidth = limitsColumnWidth,
                            fundingHistoryColumnWidth = fundingHistoryColumnWidth,
                            stabilityColumnWidth = stabilityColumnWidth,
                            singleLaneFontSize = 12.sp,
                            doubleLaneFontSize = 10.sp,
                            tripleLaneFontSize = 8.sp,
                            scrollState = horizontalScrollState,
                            token = exchangePair.data!!.token,
                            exchangePair = exchangePair.data,
                            onPinClicked = remember(
                                exchangePair.data.token,
                                exchangePair.data.pinnedUiState
                            ) {
                                { onPinClicked(exchangePair.data) }
                            }
                        )
                    }
                }

                if (i != state.exchangePairs.lastIndex) {
                    HorizontalDivider()
                }
            }
        }
    }
}
