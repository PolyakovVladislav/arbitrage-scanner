package dev.poliakov.arbitrage.app.ui.utils

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
sealed class ColoredUiState<T>(
    val data: T?,
    val color: Color
) {

    class Loading<T>(data: T, color: Color) : ColoredUiState<T>(data, color) {
        override fun equals(other: Any?): Boolean =
            other is Loading<*> && data == other.data && color == other.color

        override fun hashCode(): Int = 31 * data.hashCode() + color.hashCode()
    }

    class Success<T>(data: T, color: Color) : ColoredUiState<T>(data, color) {
        override fun equals(other: Any?): Boolean =
            other is Success<*> && data == other.data && color == other.color

        override fun hashCode(): Int = 31 * data.hashCode() + color.hashCode()
    }

    class Error<T>(val message: String, color: Color = Color.Unspecified) :
        ColoredUiState<T>(null, color) {
        override fun equals(other: Any?): Boolean =
            other is Error<*> && message == other.message && color == other.color

        override fun hashCode(): Int = 31 * message.hashCode() + color.hashCode()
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
