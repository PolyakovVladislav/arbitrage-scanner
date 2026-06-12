package dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen

import android.graphics.Color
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
import dev.poliakov.arbitrage.app.domain.models.exchange.Interval
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models.ChartData
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models.ComparableEntry
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun HistorySpreadsChart(
    chartData: ChartData,
    modifier: Modifier = Modifier,
    interval: Interval
) {
    var scrolled by remember { mutableStateOf(false) }
    var previousGreen by remember { mutableStateOf<List<ComparableEntry>>(emptyList()) }
    var previousRed by remember { mutableStateOf<List<ComparableEntry>>(emptyList()) }
    val granularity = when (interval) {
        Interval.ONE_MINUTE -> interval.timeMillis / Interval.ONE_MINUTE.timeMillis.toFloat()
        Interval.FIFTEEN_MINUTES -> interval.timeMillis / Interval.ONE_MINUTE.timeMillis.toFloat() * 2f
        Interval.FOUR_HOURS -> interval.timeMillis / Interval.ONE_MINUTE.timeMillis.toFloat() * 1.75f
        else -> interval.timeMillis / Interval.ONE_MINUTE.timeMillis * 1.5f
    }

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

                isAutoScaleMinMaxEnabled = false

                axisRight.isEnabled = false
                axisLeft.apply {
                    setDrawGridLines(true)
                    setDrawAxisLine(true)
                    textColor = Color.BLACK
                }
                xAxis.granularity = granularity
            }
        },
        modifier = modifier,
        update = { chart ->

            if (chartData.green != previousGreen || chartData.red != previousRed) {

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

                chart.xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM
                    textColor = Color.BLACK
                    isGranularityEnabled = true
                    valueFormatter = object : ValueFormatter() {
                        private val df = SimpleDateFormat("dd.MM HH:mm")
                        override fun getFormattedValue(value: Float): String =
                            df.format(Date((value.toLong() * 60000 + chartData.timeStart)))
                    }
                }

                chart.data = lineData
                chart.setVisibleXRange(10f * granularity, 50f * granularity)

                lineData.notifyDataChanged()
                chart.notifyDataSetChanged()
                chart.invalidate()

                if (scrolled.not() && chartData.green.isNotEmpty() && chartData.red.isNotEmpty()) {

                    val lastX = maxOf(
                        chartData.green.maxOfOrNull { it.x } ?: 0f,
                        chartData.red.maxOfOrNull { it.x } ?: 0f
                    )
                    chart.moveViewTo(lastX, 0f, YAxis.AxisDependency.RIGHT)
                    scrolled = true
                }

                previousGreen = chartData.green
                previousRed = chartData.red
            }
        }
    )
}
