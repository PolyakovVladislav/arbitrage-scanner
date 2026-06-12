package dev.poliakov.arbitrage.app.data.dataSource

interface RemoteConfigDataSource {

    suspend fun initialize(): Boolean
    fun getDemoEnabledList(): Map<String, Boolean>
    fun getLbankApiMistakes(): Map<String, String>
    fun getMexcApiMistakes(): Map<String, String>
}


