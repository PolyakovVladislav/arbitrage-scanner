package dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen

import android.graphics.Color
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.YAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IFillFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.listener.ChartTouchListener
import com.github.mikephil.charting.listener.OnChartGestureListener
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models.ChartData
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models.ComparableEntry
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.max
import kotlin.math.min

@Composable
fun FundingsChart(
    chartData: ChartData,
    modifier: Modifier = Modifier
) {
    var initialScrolled by remember { mutableStateOf(false) }
    var previousGreen by remember { mutableStateOf<List<ComparableEntry>>(emptyList()) }
    var previousRed by remember { mutableStateOf<List<ComparableEntry>>(emptyList()) }
    var followLast by remember { mutableStateOf(true) }

    AndroidView(
        factory = { context ->
            LineChart(context).apply {

                description.isEnabled = false
                setTouchEnabled(true)
                isDragEnabled = true
                setScaleEnabled(true)
                setPinchZoom(false)
                setDrawGridBackground(true)
                legend.isEnabled = false

                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM
                    textColor = Color.BLACK

                    isGranularityEnabled = true
                    granularity = 240f

                    valueFormatter = object : ValueFormatter() {
                        private val df = SimpleDateFormat("dd.MM HH:mm")
                        override fun getFormattedValue(value: Float): String =
                            df.format(Date((value.toLong() * 60000 + chartData.timeStart)))
                    }
                }
                axisRight.isEnabled = false
                axisLeft.apply {
                    setDrawGridLines(true)
                    setDrawAxisLine(true)
                    textColor = Color.BLACK
                }

                onChartGestureListener = object : OnChartGestureListener {
                    override fun onChartGestureStart(
                        me: MotionEvent?, lastPerformedGesture: ChartTouchListener.ChartGesture?
                    ) {
                    }

                    override fun onChartGestureEnd(
                        me: MotionEvent?, lastPerformedGesture: ChartTouchListener.ChartGesture?
                    ) {
                    }

                    override fun onChartLongPressed(me: MotionEvent?) {}
                    override fun onChartDoubleTapped(me: MotionEvent?) {}
                    override fun onChartSingleTapped(me: MotionEvent?) {}
                    override fun onChartFling(
                        me1: MotionEvent?, me2: MotionEvent?, velocityX: Float, velocityY: Float
                    ) {
                    }

                    override fun onChartScale(me: MotionEvent?, scaleX: Float, scaleY: Float) {}
                    override fun onChartTranslate(me: MotionEvent?, dX: Float, dY: Float) {
                        val highestVisibleX = this@apply.highestVisibleX
                        val maxX = data?.xMax ?: 0f

                        followLast = (maxX - highestVisibleX < 1f)
                    }
                }
            }
        },
        modifier = modifier,
        update = { chart ->

            if (chartData.green != previousGreen || chartData.red != previousRed) {

                chart.xAxis.valueFormatter = object : ValueFormatter() {
                    private val df = SimpleDateFormat("dd.MM HH:mm")
                    override fun getFormattedValue(value: Float): String =
                        df.format(Date((value.toLong() * 60000 + chartData.timeStart)))
                }

                fun makeSet(entries: List<Entry>, lineColor: Int, fillColor: Int) =
                    LineDataSet(entries, "").apply {
                        mode = LineDataSet.Mode.LINEAR
                        setDrawCircles(true)
                        setDrawFilled(true)
                        setDrawValues(true)
                        setCircleColor(lineColor)
                        color = lineColor
                        setFillColor(fillColor)
                        fillAlpha = 120
                        lineWidth = 1.0f
                        highLightColor = Color.TRANSPARENT
                        fillFormatter = IFillFormatter { _, _ ->
                            chart.axisLeft.axisMinimum
                        }
                    }

                val greenSet = makeSet(chartData.green, Color.GREEN, Color.GREEN)
                val redSet = makeSet(chartData.red, Color.RED, Color.RED)

                chart.data = LineData(listOf(greenSet, redSet))

                chart.setVisibleXRange(240f, 980f)

                val minY = min(
                    chartData.green.minOfOrNull { it.y }?.minus(0.5f) ?: -2.5f,
                    chartData.red.minOfOrNull { it.y }?.minus(0.5f) ?: -2.5f
                )
                val maxY = max(
                    chartData.green.maxOfOrNull { it.y }?.plus(0.5f) ?: 2.5f,
                    chartData.red.maxOfOrNull { it.y }?.plus(0.5f) ?: 2.5f
                )
                chart.setVisibleYRange(minY, maxY, YAxis.AxisDependency.LEFT)

                chart.invalidate()

                previousGreen = chartData.green
                previousRed = chartData.red

                when {
                    initialScrolled.not() && chartData.green.isNotEmpty() && chartData.red.isNotEmpty() -> {
                        val lastX = maxOf(
                            chartData.green.maxOfOrNull { it.x } ?: 0f,
                            chartData.red.maxOfOrNull { it.x } ?: 0f
                        )
                        chart.moveViewTo(lastX, 0f, YAxis.AxisDependency.RIGHT)
                        initialScrolled = true
                    }

                    followLast && initialScrolled -> {
                        val lastX = maxOf(
                            chartData.green.maxOfOrNull { it.x } ?: 0f,
                            chartData.red.maxOfOrNull { it.x } ?: 0f
                        )
                        chart.moveViewTo(lastX, 0f, YAxis.AxisDependency.RIGHT)
                    }
                }
            }
        }
    )
}