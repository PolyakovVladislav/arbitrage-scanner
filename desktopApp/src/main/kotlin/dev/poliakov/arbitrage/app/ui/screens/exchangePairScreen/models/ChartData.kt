package dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models

data class ChartData(
    val timeStart: Long,
    val green: List<ComparableEntry>,
    val red: List<ComparableEntry>,
)
