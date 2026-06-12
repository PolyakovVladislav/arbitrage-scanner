package dev.poliakov.arbitrage.app.ui.utils

import androidx.compose.runtime.Immutable

@Immutable
sealed class UiState<T>(
    val data: T?
) {

    class Loading<T>(data: T) : UiState<T>(data) {
        override fun equals(other: Any?): Boolean = other is Loading<*> && data == other.data
        override fun hashCode(): Int = data.hashCode()
    }

    class Success<T>(data: T) : UiState<T>(data) {
        override fun equals(other: Any?): Boolean = other is Success<*> && data == other.data
        override fun hashCode(): Int = data.hashCode()
    }

    class Error<T>(val message: String) : UiState<T>(null) {
        override fun equals(other: Any?): Boolean = other is Error<*> && message == other.message
        override fun hashCode(): Int = message.hashCode()
    }

    fun extractErrorMessage(): String {
        if (this is Error) {
            return message
        } else {
            throw IllegalStateException("Data is not Error object")
        }
    }

    val isLoading: Boolean
        get() = this is Loading

    val isError: Boolean
        get() = this is Error

    val isSuccess: Boolean
        get() = this is Success
}
