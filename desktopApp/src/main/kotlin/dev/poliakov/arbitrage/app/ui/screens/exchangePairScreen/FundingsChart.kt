package dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.patrykandpatrick.vico.multiplatform.cartesian.AutoScrollCondition
import com.patrykandpatrick.vico.multiplatform.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.multiplatform.cartesian.Scroll
import com.patrykandpatrick.vico.multiplatform.cartesian.Zoom
import com.patrykandpatrick.vico.multiplatform.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.multiplatform.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.multiplatform.cartesian.axis.rememberAxisGuidelineComponent
import com.patrykandpatrick.vico.multiplatform.cartesian.axis.rememberAxisTickComponent
import com.patrykandpatrick.vico.multiplatform.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.multiplatform.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.multiplatform.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.multiplatform.cartesian.data.lineSeries
import com.patrykandpatrick.vico.multiplatform.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.multiplatform.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.multiplatform.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.multiplatform.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.multiplatform.common.Fill
import com.patrykandpatrick.vico.multiplatform.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.multiplatform.common.component.rememberTextComponent
import com.patrykandpatrick.vico.multiplatform.common.data.ExtraStore
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models.ChartData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun FundingsChart(
    chartData: ChartData,
    modifier: Modifier = Modifier,
    onInteractionChanged: (Boolean) -> Unit = {}
) {
    val minY = min(
        chartData.green.minOfOrNull { it.y }?.minus(0.5f) ?: -2.5f,
        chartData.red.minOfOrNull { it.y }?.minus(0.5f) ?: -2.5f
    ).toDouble()
    val maxY = max(
        chartData.green.maxOfOrNull { it.y }?.plus(0.5f) ?: 2.5f,
        chartData.red.maxOfOrNull { it.y }?.plus(0.5f) ?: 2.5f
    ).toDouble()
    val modelProducer = remember { CartesianChartModelProducer() }
    val pointSize = 4.dp
    val labelComponent = rememberTextComponent(
        style = TextStyle(
            color = Color(0xFF4D4D4D),
            fontSize = 9.sp
        )
    )

    val greenLine = rememberFundingLine(
        lineColor = Color(0xFF2E7D32),
        areaColor = Color(0xFF7EE67E),
        pointSize = pointSize,
        labelComponent = labelComponent
    )
    val redLine = rememberFundingLine(
        lineColor = Color(0xFFC62828),
        areaColor = Color(0xFFC58A4D),
        pointSize = pointSize,
        labelComponent = labelComponent
    )

    val lineLayer = rememberLineCartesianLayer(
        lineProvider = remember(greenLine, redLine) {
            LineCartesianLayer.LineProvider.series(greenLine, redLine)
        },
        rangeProvider = remember(minY, maxY) {
            CartesianLayerRangeProvider.fixed(
                minY = minY,
                maxY = maxY
            )
        }
    )
    val xAxisFormatter = remember(chartData.timeStart) {
        val dateFormat = SimpleDateFormat("dd.MM HH:mm")
        CartesianValueFormatter { _, value, _ ->
            dateFormat.format(Date(value.toLong() * 60_000L + chartData.timeStart))
        }
    }
    val chart = rememberCartesianChart(
        lineLayer,
        startAxis = VerticalAxis.rememberStart(),
        bottomAxis = HorizontalAxis.rememberBottom(
            valueFormatter = xAxisFormatter,
            tick = rememberAxisTickComponent(
                fill = Fill(Color(0x80333333)),
                thickness = 1.dp
            ),
            tickLength = 6.dp,
            guideline = rememberAxisGuidelineComponent(
                fill = Fill(Color(0x33333333)),
                thickness = 1.dp,
                shape = RectangleShape
            ),
            // Vertical divisions are attached to actual x-points and go every 4 hours.
            itemPlacer = remember {
                HorizontalAxis.ItemPlacer.aligned(
                    spacing = { FUNDING_TICK_STEP_MINUTES }
                )
            }
        ),
        // Use minute-based x-step so spacing=240 means exactly 4 hours.
        getXStep = { 1.0 }
    )
    val scrollState = rememberVicoScrollState(
        initialScroll = Scroll.Absolute.End,
        autoScroll = Scroll.Absolute.End,
        autoScrollCondition = AutoScrollCondition.OnModelGrowth
    )
    val zoomState = com.patrykandpatrick.vico.multiplatform.cartesian.rememberVicoZoomState(
        // Tune this one number empirically (minutes visible by default).
        initialZoom = Zoom.x(FUNDING_VISIBLE_X_RANGE_MINUTES)
    )

    CartesianChartHost(
        chart = chart,
        modelProducer = modelProducer,
        modifier = modifier
            .fillMaxSize()
            .onPointerEvent(PointerEventType.Enter) { onInteractionChanged(true) }
            .onPointerEvent(PointerEventType.Exit) { onInteractionChanged(false) },
        scrollState = scrollState,
        zoomState = zoomState
    )

    LaunchedEffect(chartData.green, chartData.red, minY) {
        val greenX = chartData.green.map { it.x.roundToInt().toDouble() }
        val greenY = chartData.green.map { it.y.toDouble() }
        val redX = chartData.red.map { it.x.roundToInt().toDouble() }
        val redY = chartData.red.map { it.y.toDouble() }

        modelProducer.runTransaction {
            extras { it[FundingsMinYKey] = minY }
            if (greenX.isNotEmpty() || redX.isNotEmpty()) {
                lineSeries {
                    if (greenX.isNotEmpty()) series(greenX, greenY)
                    if (redX.isNotEmpty()) series(redX, redY)
                }
            }
        }
    }

}

@Composable
private fun rememberFundingLine(
    lineColor: Color,
    areaColor: Color,
    pointSize: androidx.compose.ui.unit.Dp,
    labelComponent: com.patrykandpatrick.vico.multiplatform.common.component.TextComponent
): LineCartesianLayer.Line {
    val pointComponent = rememberShapeComponent(
        fill = Fill(lineColor)
    )
    val point = remember(pointComponent, pointSize) {
        LineCartesianLayer.Point(
            component = pointComponent,
            size = pointSize
        )
    }
    val pointProvider = remember(point) {
        LineCartesianLayer.PointProvider.single(point)
    }
    val lineFill = remember(lineColor) {
        LineCartesianLayer.LineFill.single(Fill(lineColor))
    }
    val areaFill = remember(areaColor) {
        LineCartesianLayer.AreaFill.single(
            fill = Fill(areaColor.copy(alpha = 0.55f)),
            splitY = { extraStore -> extraStore.getOrNull(FundingsMinYKey) ?: 0.0 }
        )
    }
    val labelFormatter = remember {
        CartesianValueFormatter { _, value, _ ->
            String.format(Locale.US, "%.2f", value)
        }
    }
    return remember(lineFill, areaFill, pointProvider, labelComponent, labelFormatter) {
        LineCartesianLayer.Line(
            fill = lineFill,
            areaFill = areaFill,
            pointProvider = pointProvider,
            dataLabel = labelComponent,
            dataLabelValueFormatter = labelFormatter
        )
    }
}

private val FundingsMinYKey = ExtraStore.Key<Double>()

// Main manual knob for default distance between vertical divisions.
private const val FUNDING_VISIBLE_X_RANGE_MINUTES = 2880.0
private const val FUNDING_TICK_STEP_MINUTES = 240
