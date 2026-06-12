package dev.poliakov.arbitrage.app.ui.utils

import androidx.compose.runtime.Immutable

@Immutable
data class LoadableScreenState<T>(
    val data: T?,
    val isLoading: Boolean,
    val toast: String?
)
