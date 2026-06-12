package dev.poliakov.arbitrage.app.domain.models

sealed class DataResult<out T> {
    data class Success<T>(val data: T, val timestamp: Long) : DataResult<T>()
    data class Error(val exception: Throwable) : DataResult<Nothing>()
    data class Loading<T>(val data: T, val timestamp: Long) : DataResult<T>()

    fun getOrThrow(): T {
        return when (this) {
            is Error -> throw exception
            is Loading -> data
            is Success -> data
        }
    }

    fun getOrNull(): T? {
        return when (this) {
            is Error -> null
            is Loading -> data
            is Success -> data
        }
    }

    fun extractTimestamp(): Long {
        return when (this) {
            is Success -> timestamp
            is Loading -> timestamp
            is Error -> throw IllegalStateException("Data is Error object")
        }
    }

    fun extractTimestampOrNull(): Long? {
        return when (this) {
            is Success -> timestamp
            is Loading -> timestamp
            is Error -> null
        }
    }

    fun extractException(): Throwable {
        if (this is Error) {
            return exception
        } else {
            throw IllegalStateException("Data is not Error object")
        }
    }

    fun extractExceptionOrNull(): Throwable? {
        return if (this is Error) {
            exception
        } else {
            null
        }
    }

    val isLoading: Boolean
        get() = this is Loading

    val isException: Boolean
        get() = this is Error

    val isSuccess: Boolean
        get() = this is Success
}