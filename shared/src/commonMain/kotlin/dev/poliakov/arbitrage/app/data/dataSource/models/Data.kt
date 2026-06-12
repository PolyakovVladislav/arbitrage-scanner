package dev.poliakov.arbitrage.app.data.dataSource.models

sealed class Data<out T> {
    data class Success<T>(val data: T, val timestamp: Long) : Data<T>()
    data class Error(val exception: Throwable) : Data<Nothing>()
    data class Loading<T>(val data: T, val timestamp: Long) : Data<T>()
    data object NotInitialized : Data<Nothing>()

    fun getOrThrow(): T {
        return when (this) {
            is Error -> throw exception
            is Loading -> data
            is Success -> data
            NotInitialized -> throw IllegalStateException("Data is not initialized")
        }
    }

    fun getOrNull(): T? {
        return when (this) {
            is Error -> null
            is Loading -> data
            is Success -> data
            NotInitialized -> null
        }
    }

    fun extractTimestamp(): Long {
        return when (this) {
            is Success -> timestamp
            is Loading -> timestamp
            is Error -> throw IllegalStateException("Data is Error object")
            NotInitialized -> throw IllegalStateException("Data is not initialized")
        }
    }

    fun extractTimestampOrNull(): Long? {
        return when (this) {
            is Success -> timestamp
            is Loading -> timestamp
            else -> null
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

    val isNotInitialized: Boolean
        get() = this is NotInitialized
}