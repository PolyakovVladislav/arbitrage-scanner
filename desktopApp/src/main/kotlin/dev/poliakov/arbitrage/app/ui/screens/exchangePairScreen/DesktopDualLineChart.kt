package dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.onPointerEvent
import com.patrykandpatrick.vico.multiplatform.cartesian.AutoScrollCondition
import com.patrykandpatrick.vico.multiplatform.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.multiplatform.cartesian.Scroll
import com.patrykandpatrick.vico.multiplatform.cartesian.Zoom
import com.patrykandpatrick.vico.multiplatform.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.multiplatform.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.multiplatform.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.multiplatform.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.multiplatform.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.multiplatform.cartesian.data.lineSeries
import com.patrykandpatrick.vico.multiplatform.cartesian.decoration.HorizontalLine
import com.patrykandpatrick.vico.multiplatform.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.multiplatform.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.multiplatform.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.multiplatform.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.multiplatform.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.multiplatform.common.Fill
import com.patrykandpatrick.vico.multiplatform.common.component.rememberLineComponent
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models.ChartData
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.roundToInt

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun DesktopDualLineChart(
    chartData: ChartData,
    modifier: Modifier = Modifier,
    datePattern: String,
    xToTimestampMultiplier: Long,
    xLabelStep: Int,
    visibleXRangeUnits: Double,
    followLastOnGrowth: Boolean,
    withAreaFill: Boolean,
    animateModelChanges: Boolean = true,
    xStep: Double = 1.0,
    showZeroLine: Boolean = false,
    onInteractionChanged: (Boolean) -> Unit = {},
    minYOverride: Double? = null,
    maxYOverride: Double? = null,
) {
    val modelProducer = remember { CartesianChartModelProducer() }
    val greenLine = rememberDesktopLine(
        color = Color(0xFF2E7D32),
        withAreaFill = withAreaFill,
    )
    val redLine = rememberDesktopLine(
        color = Color(0xFFC62828),
        withAreaFill = withAreaFill,
    )
    val lineLayer = rememberLineCartesianLayer(
        lineProvider = remember(greenLine, redLine) {
            LineCartesianLayer.LineProvider.series(greenLine, redLine)
        },
        rangeProvider = remember(minYOverride, maxYOverride) {
            CartesianLayerRangeProvider.fixed(
                minY = minYOverride,
                maxY = maxYOverride,
            )
        },
    )
    val xAxisFormatter = remember(chartData.timeStart, datePattern, xToTimestampMultiplier) {
        val dateFormat = SimpleDateFormat(datePattern)
        CartesianValueFormatter { _, value, _ ->
            val timestamp = value.toLong() * xToTimestampMultiplier + chartData.timeStart
            dateFormat.format(Date(timestamp))
        }
    }
    val zeroLineComponent = rememberLineComponent(
        fill = Fill(Color(0xAA555555)),
    )
    val zeroLineDecoration = remember(showZeroLine, zeroLineComponent) {
        if (showZeroLine) HorizontalLine(
            y = { 0.0 },
            line = zeroLineComponent,
        ) else null
    }
    val chart = rememberCartesianChart(
        lineLayer,
        startAxis = VerticalAxis.rememberStart(),
        bottomAxis = HorizontalAxis.rememberBottom(
            valueFormatter = xAxisFormatter,
            itemPlacer = remember(xLabelStep) {
                HorizontalAxis.ItemPlacer.aligned(
                    spacing = { xLabelStep },
                )
            },
        ),
        getXStep = { xStep },
        decorations = zeroLineDecoration?.let { listOf(it) } ?: emptyList(),
    )
    val scrollState = rememberVicoScrollState(
        initialScroll = Scroll.Absolute.End,
        autoScroll = Scroll.Absolute.End,
        autoScrollCondition = if (followLastOnGrowth) {
            AutoScrollCondition.OnModelGrowth
        } else {
            AutoScrollCondition.Never
        },
    )
    val zoomState = rememberVicoZoomState(
        initialZoom = Zoom.x(visibleXRangeUnits),
    )

    LaunchedEffect(chartData.green, chartData.red) {
        val greenX = chartData.green.map { it.x.roundToInt().toDouble() }
        val greenY = chartData.green.map { it.y.toDouble() }
        val redX = chartData.red.map { it.x.roundToInt().toDouble() }
        val redY = chartData.red.map { it.y.toDouble() }

        modelProducer.runTransaction {
            if (greenX.isNotEmpty() || redX.isNotEmpty()) {
                lineSeries {
                    if (greenX.isNotEmpty()) series(greenX, greenY)
                    if (redX.isNotEmpty()) series(redX, redY)
                }
            }
        }
    }

    val chartModifier = modifier
        .onPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Enter) {
            onInteractionChanged(true)
        }
        .onPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Exit) {
            onInteractionChanged(false)
        }
    if (animateModelChanges) {
        CartesianChartHost(
            chart = chart,
            modelProducer = modelProducer,
            modifier = chartModifier,
            scrollState = scrollState,
            zoomState = zoomState,
        )
    } else {
        CartesianChartHost(
            chart = chart,
            modelProducer = modelProducer,
            modifier = chartModifier,
            scrollState = scrollState,
            zoomState = zoomState,
            animationSpec = null,
        )
    }
}

@Composable
private fun rememberDesktopLine(
    color: Color,
    withAreaFill: Boolean,
): LineCartesianLayer.Line {
    val lineFill = remember(color) { LineCartesianLayer.LineFill.single(Fill(color)) }
    val areaFill = remember(color, withAreaFill) {
        if (withAreaFill) {
            LineCartesianLayer.AreaFill.single(
                Fill(color.copy(alpha = 0.25f)),
            )
        } else {
            null
        }
    }
    return remember(lineFill, areaFill) {
        LineCartesianLayer.Line(
            fill = lineFill,
            areaFill = areaFill,
        )
    }
}

internal fun historySpacing(intervalStepInMinutes: Float): Int =
    intervalStepInMinutes.roundToInt().coerceAtLeast(1)
