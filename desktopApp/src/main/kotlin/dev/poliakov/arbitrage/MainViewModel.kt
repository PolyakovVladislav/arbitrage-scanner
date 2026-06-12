package dev.poliakov.arbitrage

import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.useCases.FetchRepetitiveExchangeUseCase
import dev.poliakov.arbitrage.app.domain.useCases.fundingHistory.FetchFundingsHistoryUseCase
import dev.poliakov.arbitrage.log.logDebug
import dev.poliakov.arbitrage.log.logError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class MainViewModel(
    private val fetchFundingsHistoryUseCase: FetchFundingsHistoryUseCase,
    private val fetchRepetitiveExchangeUseCase: FetchRepetitiveExchangeUseCase,
    private val scope: CoroutineScope
) {

    private val tag = "MainViewModel"

    private var fetchJob: Job? = null
    private var fundingHistoryJob: Job? = null

    fun runExchangesFetching() {
        fetchJob = scope.launch(Dispatchers.Default) {
            ExchangeName.entries.forEach {
                launch {
                    fetchRepetitiveExchangeUseCase(
                        it,
                        250,
                        60_000,
                        60_000,
                        60_000,
                    )
                }.invokeOnCompletion { cause ->
                    logDebug(tag) { "Fetch job for $it finished. Cause = $cause" }
                }
            }
        }
        fetchJob?.invokeOnCompletion { cause ->
            logDebug(tag) { "Fetch job finished. Cause = $cause" }
        }
    }

    fun cancelFetching() {
        fetchJob?.cancel()
        fetchJob = null
        fundingHistoryJob?.cancel()
        fundingHistoryJob = null
    }

    fun scheduleFetchFundingsHistory() {
        if (fundingHistoryJob?.isActive == true) return

        fundingHistoryJob = scope.launch(Dispatchers.Default) {
            // First invocation runs immediately.
            runFundingHistoryFetch()

            while (isActive) {
                val nextHourStart = nextHourStartInstant()
                val firstSecondAt = nextHourStart + 1.seconds
                val thirdMinuteAt = nextHourStart + 3.minutes

                delayUntil(firstSecondAt)
                val firstFetchFinishedAt = runFundingHistoryFetch()

                // Run the second fetch at HH:03 or immediately if first fetch finished later.
                if (firstFetchFinishedAt < thirdMinuteAt) {
                    delayUntil(thirdMinuteAt)
                }
                runFundingHistoryFetch()
            }
        }
    }

    private suspend fun runFundingHistoryFetch(): Instant {
        return try {
            fetchFundingsHistoryUseCase()
            Clock.System.now()
        } catch (cause: Throwable) {
            logError(tag, "Failed to fetch funding history", cause)
            Clock.System.now()
        }
    }

    private suspend fun delayUntil(target: Instant) {
        val delayMs = (target - Clock.System.now()).inWholeMilliseconds
        if (delayMs > 0) delay(delayMs)
    }

    private fun nextHourStartInstant(now: Instant = Clock.System.now()): Instant {
        val nowSec = now.epochSeconds
        val nextHourEpochSec = ((nowSec / 3600L) + 1L) * 3600L
        return Instant.fromEpochSeconds(nextHourEpochSec)
    }
}
