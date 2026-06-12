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
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IFillFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.listener.ChartTouchListener
import com.github.mikephil.charting.listener.OnChartGestureListener
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models.ChartData
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun RealtimeSpreadsChart(
    chartData: ChartData,
    modifier: Modifier = Modifier
) {
    var previousGreen by remember { mutableStateOf<List<Entry>>(emptyList()) }
    var previousRed by remember { mutableStateOf<List<Entry>>(emptyList()) }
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

                isAutoScaleMinMaxEnabled = true

                xAxis.apply {
                    granularity = 30f
                    position = XAxis.XAxisPosition.BOTTOM
                    textColor = Color.BLACK
                    isGranularityEnabled = true
                    valueFormatter = object : ValueFormatter() {
                        private val df = SimpleDateFormat("HH:mm:ss")
                        override fun getFormattedValue(value: Float): String =
                            df.format(Date((value.toLong() * 1000 + chartData.timeStart)))
                    }
                }
                axisRight.isEnabled = true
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
                    private val df = SimpleDateFormat("HH:mm:ss")
                    override fun getFormattedValue(value: Float): String =
                        df.format(Date((value.toLong() * 1000 + chartData.timeStart)))
                }

                fun makeSet(entries: List<Entry>, lineColor: Int) =
                    LineDataSet(entries, "").apply {
                        mode = LineDataSet.Mode.LINEAR
                        setDrawCircles(false)
                        setDrawValues(false)
                        setCircleColor(lineColor)
                        color = lineColor
                        lineWidth = 1.0f
                        highLightColor = Color.TRANSPARENT
                        fillFormatter = IFillFormatter { _, _ ->
                            chart.axisLeft.axisMinimum
                        }
                    }

                val greenSet = makeSet(chartData.green, Color.GREEN)
                val redSet = makeSet(chartData.red, Color.RED)
                val lineData = LineData(listOf(greenSet, redSet))

                chart.data = lineData
                chart.setVisibleXRange(30f, 60f)

                lineData.notifyDataChanged()
                chart.notifyDataSetChanged()

                if (followLast && (chartData.green.isNotEmpty() || chartData.red.isNotEmpty())) {
                    val lastX = maxOf(
                        chartData.green.maxOfOrNull { it.x } ?: 0f,
                        chartData.green.maxOfOrNull { it.x } ?: 0f
                    )
                    chart.moveViewToX(lastX)
                }

                chart.invalidate()
                previousGreen = chartData.green
                previousRed = chartData.red
            }
        }
    )
}
