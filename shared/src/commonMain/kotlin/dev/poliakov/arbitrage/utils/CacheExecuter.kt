package dev.poliakov.arbitrage.utils

class CacheExecuter<T, R> {

    private var oldData: T? = null
    private var oldResult: R? = null

    fun execute(data: T, action: () -> R): R {
        if (data == oldData) {
            return oldResult!!
        } else {
            val result = action()
            oldData = data
            oldResult = result
            return result
        }
    }
}


