package dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models

import com.github.mikephil.charting.data.Entry

data class ComparableEntry(
    private val a: Float,
    private val b: Float
) : Entry(a, b)
