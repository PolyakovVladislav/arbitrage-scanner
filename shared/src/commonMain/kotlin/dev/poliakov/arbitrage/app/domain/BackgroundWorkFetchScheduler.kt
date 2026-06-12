package dev.poliakov.arbitrage.app.domain

interface BackgroundWorkFetchScheduler {
    fun scheduleBackgroundFundingHistorySync()
    fun cancelBackgroundFundingHistorySync()

    fun scheduleBackgroundFundingSync()
    fun cancelBackgroundFundingSync()

    fun schedulePriceFetchAndAlarmsCheck()
    fun cancelPriceFetchAndAlarmsCheck()

    fun scheduleDataCleanup()
    fun cancelDataCleanup()

}