package dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models.ChartData
import kotlin.math.max
import kotlin.math.min

@Composable
fun RealtimeSpreadsChart(
    chartData: ChartData,
    modifier: Modifier = Modifier,
    onInteractionChanged: (Boolean) -> Unit = {}
) {
    val minYRaw = min(
        chartData.green.minOfOrNull { it.y } ?: 0f,
        chartData.red.minOfOrNull { it.y } ?: 0f
    ).toDouble()
    val maxYRaw = max(
        chartData.green.maxOfOrNull { it.y } ?: 0f,
        chartData.red.maxOfOrNull { it.y } ?: 0f
    ).toDouble()
    val minY = min(minYRaw - 0.02, -0.30)
    val maxY = max(maxYRaw + 0.02, 0.30)
    val visibleXRangeSeconds = 600.0

    DesktopDualLineChart(
        chartData = chartData,
        modifier = modifier,
        datePattern = "HH:mm:ss",
        xToTimestampMultiplier = 1_000L,
        xLabelStep = 30,
        visibleXRangeUnits = visibleXRangeSeconds,
        followLastOnGrowth = false,
        withAreaFill = false,
        animateModelChanges = false,
        xStep = 1.0,
        showZeroLine = true,
        onInteractionChanged = onInteractionChanged,
        minYOverride = minY,
        maxYOverride = maxY,
    )
}
