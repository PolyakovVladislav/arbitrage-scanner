package dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.views

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import dev.poliakov.arbitrage.R
import dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.models.SortingOrder

@Composable
fun Headers(
    fontSize: TextUnit,
    searchTextFontSize: TextUnit,
    rowHeight: Dp,
    tokenColumnWidth: Dp,
    exchangeColumnWidth: Dp,
    fundingColumnWidth: Dp,
    fundingTimerColumnWidth: Dp,
    fundingSpreadColumnWidth: Dp,
    fundingSpread8hColumnWidth: Dp,
    spreadColumnWidth: Dp,
    limitsColumnWidth: Dp,
    fundingHistoryColumnWidth: Dp,
    stabilityColumnWidth: Dp,
    scrollState: ScrollState,
    isSearchActive: Boolean,
    searchText: String,
    currentSortingOrder: SortingOrder,
    onSearchTextChanged: (String) -> Unit,
    onSearchClicked: () -> Unit,
    onCloseSearchClicked: () -> Unit,
    onSortingOrderChanged: (SortingOrder) -> Unit
) {
    Row(
        modifier = Modifier.height(rowHeight)
    ) {
        SearchHeader(
            width = tokenColumnWidth,
            text = stringResource(R.string.token),
            fontSize = fontSize,
            searchTextFontSize = searchTextFontSize,
            isSearchActive = isSearchActive,
            searchText = searchText,
            onSearchTextChanged = onSearchTextChanged,
            onSearchClicked = onSearchClicked,
            onCloseSearchClicked = onCloseSearchClicked
        )
        VerticalDivider(Modifier.fillMaxHeight())
        Row(
            modifier = Modifier
                .horizontalScroll(scrollState)
        ) {
            SimpleHeader(
                width = exchangeColumnWidth,
                text = stringResource(R.string.exchange),
                fontSize = fontSize
            )
            VerticalDivider(Modifier.fillMaxHeight())
            SimpleHeader(
                width = fundingColumnWidth,
                text = stringResource(R.string.funding),
                fontSize = fontSize
            )
            VerticalDivider(Modifier.fillMaxHeight())
            SortableHeader(
                width = fundingTimerColumnWidth,
                text = stringResource(R.string.funding_time),
                fontSize = fontSize,
                sortingIcon = getSortingIcon(
                    SortingOrder.DescendingFundingTime,
                    SortingOrder.IncreasingFundingTime,
                    currentSortingOrder
                ),
                onClicked = {
                    onSortingOrderChanged(
                        getSortingOrder(
                            SortingOrder.DescendingFundingTime,
                            SortingOrder.IncreasingFundingTime,
                            currentSortingOrder
                        )
                    )
                }
            )
            VerticalDivider(Modifier.fillMaxHeight())
            SortableHeader(
                width = fundingSpreadColumnWidth,
                text = stringResource(R.string.next_funding),
                fontSize = fontSize,
                sortingIcon = getSortingIcon(
                    SortingOrder.DescendingFunding,
                    SortingOrder.IncreasingFunding,
                    currentSortingOrder
                ),
                onClicked = {
                    onSortingOrderChanged(
                        getSortingOrder(
                            SortingOrder.DescendingFunding,
                            SortingOrder.IncreasingFunding,
                            currentSortingOrder
                        )
                    )
                }
            )
            VerticalDivider(Modifier.fillMaxHeight())
            SortableHeader(
                width = fundingSpread8hColumnWidth,
                text = stringResource(R.string.fund_8h),
                fontSize = fontSize,
                sortingIcon = getSortingIcon(
                    SortingOrder.DescendingFunding8h,
                    SortingOrder.IncreasingFunding8h,
                    currentSortingOrder
                ),
                onClicked = {
                    onSortingOrderChanged(
                        getSortingOrder(
                            SortingOrder.DescendingFunding8h,
                            SortingOrder.IncreasingFunding8h,
                            currentSortingOrder
                        )
                    )
                }
            )
            VerticalDivider(Modifier.fillMaxHeight())
            SortableHeader(
                width = spreadColumnWidth,
                text = stringResource(R.string.spread),
                fontSize = fontSize,
                sortingIcon = getSortingIcon(
                    SortingOrder.DescendingSpread,
                    SortingOrder.IncreasingSpread,
                    currentSortingOrder
                ),
                onClicked = {
                    onSortingOrderChanged(
                        getSortingOrder(
                            SortingOrder.DescendingSpread,
                            SortingOrder.IncreasingSpread,
                            currentSortingOrder
                        )
                    )
                }
            )
            VerticalDivider(Modifier.fillMaxHeight())
            SimpleHeader(
                width = limitsColumnWidth,
                text = stringResource(R.string.limits),
                fontSize = fontSize
            )
            VerticalDivider(Modifier.fillMaxHeight())
            SortableHeader(
                width = fundingHistoryColumnWidth,
                text = stringResource(R.string.funding_24h),
                fontSize = fontSize,
                sortingIcon = getSortingIcon(
                    SortingOrder.DescendingFunding24h,
                    SortingOrder.IncreasingFunding24h,
                    currentSortingOrder
                ),
                onClicked = {
                    onSortingOrderChanged(
                        getSortingOrder(
                            SortingOrder.DescendingFunding24h,
                            SortingOrder.IncreasingFunding24h,
                            currentSortingOrder
                        )
                    )
                }
            )
            VerticalDivider(Modifier.fillMaxHeight())
            SortableHeader(
                width = stabilityColumnWidth,
                text = stringResource(R.string.stability_rate_24h),
                fontSize = fontSize,
                sortingIcon = getSortingIcon(
                    SortingOrder.DescendingStabilityRate24h,
                    SortingOrder.IncreasingStabilityRate24h,
                    currentSortingOrder
                ),
                onClicked = {
                    onSortingOrderChanged(
                        getSortingOrder(
                            SortingOrder.DescendingStabilityRate24h,
                            SortingOrder.IncreasingStabilityRate24h,
                            currentSortingOrder
                        )
                    )
                }
            )
            VerticalDivider(Modifier.fillMaxHeight())
            SortableHeader(
                width = fundingHistoryColumnWidth,
                text = stringResource(R.string.funding_2d),
                fontSize = fontSize,
                sortingIcon = getSortingIcon(
                    SortingOrder.DescendingFunding2d,
                    SortingOrder.IncreasingFunding2d,
                    currentSortingOrder
                ),
                onClicked = {
                    onSortingOrderChanged(
                        getSortingOrder(
                            SortingOrder.DescendingFunding2d,
                            SortingOrder.IncreasingFunding2d,
                            currentSortingOrder
                        )
                    )
                }
            )
            VerticalDivider(Modifier.fillMaxHeight())
            SortableHeader(
                width = stabilityColumnWidth,
                text = stringResource(R.string.stability_rate_2d),
                fontSize = fontSize,
                sortingIcon = getSortingIcon(
                    SortingOrder.DescendingStabilityRate2d,
                    SortingOrder.IncreasingStabilityRate2d,
                    currentSortingOrder
                ),
                onClicked = {
                    onSortingOrderChanged(
                        getSortingOrder(
                            SortingOrder.DescendingStabilityRate2d,
                            SortingOrder.IncreasingStabilityRate2d,
                            currentSortingOrder
                        )
                    )
                }
            )
            VerticalDivider(Modifier.fillMaxHeight())
            SortableHeader(
                width = fundingHistoryColumnWidth,
                text = stringResource(R.string.funding_3d),
                fontSize = fontSize,
                sortingIcon = getSortingIcon(
                    SortingOrder.DescendingFunding3d,
                    SortingOrder.IncreasingFunding3d,
                    currentSortingOrder
                ),
                onClicked = {
                    onSortingOrderChanged(
                        getSortingOrder(
                            SortingOrder.DescendingFunding3d,
                            SortingOrder.IncreasingFunding3d,
                            currentSortingOrder
                        )
                    )
                }
            )
            VerticalDivider(Modifier.fillMaxHeight())
            SortableHeader(
                width = stabilityColumnWidth,
                text = stringResource(R.string.stability_rate_3d),
                fontSize = fontSize,
                sortingIcon = getSortingIcon(
                    SortingOrder.DescendingStabilityRate3d,
                    SortingOrder.IncreasingStabilityRate3d,
                    currentSortingOrder
                ),
                onClicked = {
                    onSortingOrderChanged(
                        getSortingOrder(
                            SortingOrder.DescendingStabilityRate3d,
                            SortingOrder.IncreasingStabilityRate3d,
                            currentSortingOrder
                        )
                    )
                }
            )
            VerticalDivider(Modifier.fillMaxHeight())
            SortableHeader(
                width = fundingHistoryColumnWidth,
                text = stringResource(R.string.funding_7d),
                fontSize = fontSize,
                sortingIcon = getSortingIcon(
                    SortingOrder.DescendingFunding7d,
                    SortingOrder.IncreasingFunding7d,
                    currentSortingOrder
                ),
                onClicked = {
                    onSortingOrderChanged(
                        getSortingOrder(
                            SortingOrder.DescendingFunding7d,
                            SortingOrder.IncreasingFunding7d,
                            currentSortingOrder
                        )
                    )
                }
            )
            VerticalDivider(Modifier.fillMaxHeight())
            SortableHeader(
                width = stabilityColumnWidth,
                text = stringResource(R.string.stability_rate_7d),
                fontSize = fontSize,
                sortingIcon = getSortingIcon(
                    SortingOrder.DescendingStabilityRate7d,
                    SortingOrder.IncreasingStabilityRate7d,
                    currentSortingOrder
                ),
                onClicked = {
                    onSortingOrderChanged(
                        getSortingOrder(
                            SortingOrder.DescendingStabilityRate7d,
                            SortingOrder.IncreasingStabilityRate7d,
                            currentSortingOrder
                        )
                    )
                }
            )
            VerticalDivider(Modifier.fillMaxHeight())
            SortableHeader(
                width = fundingHistoryColumnWidth,
                text = stringResource(R.string.funding_14d),
                fontSize = fontSize,
                sortingIcon = getSortingIcon(
                    SortingOrder.DescendingFunding14d,
                    SortingOrder.IncreasingFunding14d,
                    currentSortingOrder
                ),
                onClicked = {
                    onSortingOrderChanged(
                        getSortingOrder(
                            SortingOrder.DescendingFunding14d,
                            SortingOrder.IncreasingFunding14d,
                            currentSortingOrder
                        )
                    )
                }
            )
            VerticalDivider(Modifier.fillMaxHeight())
            SortableHeader(
                width = stabilityColumnWidth,
                text = stringResource(R.string.stability_rate_14d),
                fontSize = fontSize,
                sortingIcon = getSortingIcon(
                    SortingOrder.DescendingStabilityRate14d,
                    SortingOrder.IncreasingStabilityRate14d,
                    currentSortingOrder
                ),
                onClicked = {
                    onSortingOrderChanged(
                        getSortingOrder(
                            SortingOrder.DescendingStabilityRate14d,
                            SortingOrder.IncreasingStabilityRate14d,
                            currentSortingOrder
                        )
                    )
                }
            )
        }
    }
}

@Composable
private fun getSortingIcon(
    expectingDescending: SortingOrder,
    expectingIncreasing: SortingOrder,
    actualOrder: SortingOrder
): ImageVector? {
    return when (actualOrder) {
        expectingDescending -> Icons.Default.KeyboardArrowDown
        expectingIncreasing -> Icons.Default.KeyboardArrowUp
        else -> null
    }
}

private fun getSortingOrder(
    expectingDescending: SortingOrder,
    expectingIncreasing: SortingOrder,
    currentSortingOrder: SortingOrder,
): SortingOrder {
    return when (currentSortingOrder) {
        expectingDescending -> expectingIncreasing
        expectingIncreasing -> expectingDescending
        else -> expectingDescending
    }
}


