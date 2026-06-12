package dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.poliakov.arbitrage.app.domain.models.exchange.Interval
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models.ChartData

@Composable
fun HistorySpreadsChart(
    chartData: ChartData,
    modifier: Modifier = Modifier,
    selectedInterval: Interval,
    onInteractionChanged: (Boolean) -> Unit = {}
) {
    val intervalMinutes =
        (selectedInterval.timeMillis / Interval.ONE_MINUTE.timeMillis).toInt().coerceAtLeast(1)
    val visibleRangeMinutes = (intervalMinutes * 40).toDouble()

    DesktopDualLineChart(
        chartData = chartData,
        modifier = modifier,
        datePattern = "dd.MM HH:mm",
        xToTimestampMultiplier = 60_000L,
        xLabelStep = intervalMinutes,
        visibleXRangeUnits = visibleRangeMinutes,
        followLastOnGrowth = false,
        withAreaFill = false,
        xStep = 1.0,
        showZeroLine = true,
        onInteractionChanged = onInteractionChanged,
    )
}
