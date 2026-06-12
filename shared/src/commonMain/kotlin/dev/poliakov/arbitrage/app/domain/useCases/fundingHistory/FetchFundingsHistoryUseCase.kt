package dev.poliakov.arbitrage.app.domain.useCases.fundingHistory

import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.combineAllExchangePairs
import dev.poliakov.arbitrage.app.domain.AsterRepository
import dev.poliakov.arbitrage.app.domain.BinanceRepository
import dev.poliakov.arbitrage.app.domain.BingxRepository
import dev.poliakov.arbitrage.app.domain.CacheRepository
import dev.poliakov.arbitrage.app.domain.GateRepository
import dev.poliakov.arbitrage.app.domain.LBankRepository
import dev.poliakov.arbitrage.app.domain.MexcRepository
import dev.poliakov.arbitrage.app.domain.OkxRepository
import dev.poliakov.arbitrage.app.domain.PinnedExchangePairsRepository
import dev.poliakov.arbitrage.app.domain.models.DataResult
import dev.poliakov.arbitrage.app.domain.models.exchange.Exchange
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangePair
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.Period
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.fundingFeeSpreadOrNull
import dev.poliakov.arbitrage.app.domain.models.exchange.hasFundingTimeRate
import dev.poliakov.arbitrage.app.domain.models.exchange.spreadOrNull
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.extensions.normalize
import dev.poliakov.arbitrage.extensions.normalizeLong
import dev.poliakov.arbitrage.extensions.sumOfFloat
import dev.poliakov.arbitrage.log.logDebug
import dev.poliakov.arbitrage.log.logError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FetchFundingsHistoryUseCase(
    private val mexcRepository: MexcRepository,
    private val lBankRepository: LBankRepository,
    private val gateRepository: GateRepository,
    private val binanceRepository: BinanceRepository,
    private val bingxRepository: BingxRepository,
    private val asterRepository: AsterRepository,
    private val okxRepository: OkxRepository,
    private val cacheRepository: CacheRepository,
    private val pinnedExchangePairsRepository: PinnedExchangePairsRepository
) {
    private val tag = "FetchFundingsHistoryUseCase"
    private val historyAge = Period.TWO_WEEKS.timeMillis

    suspend operator fun invoke(): DataResult<Unit> {
        return withContext(Dispatchers.Default) {
            try {
                if (ExchangeName.entries.size != 7) throw Exception("Update FetchFundingsHistoryUseCase")
                launch {
                    mexcRepository.fetchPricesAndFundings()
                    logDebug(tag) { "MEXC: fetch successful" }
                }
                launch {
                    lBankRepository.fetchPricesAndFundings()
                    logDebug(tag) { "LBANK: fetch successful" }
                }
                launch {
                    gateRepository.fetchExchange()
                    logDebug(tag) { "GATE: fetch successful" }
                }
                launch {
                    binanceRepository.fetchFutures(
                        360_000,
                        10_000
                    )
                    logDebug(tag) { "BINANCE: fetch successful" }
                }
                launch {
                    bingxRepository.fetchFutures()
                    logDebug(tag) { "BINGX: fetch successful" }
                }
                launch {
                    asterRepository.fetchFutures()
                    logDebug(tag) { "ASTER: fetch successful" }
                }
                launch {
                    okxRepository.fetchFutures()
                    logDebug(tag) { "OKX: fetch successful" }
                }

                val gateExchangeListDeferred = async {
                    gateRepository.exchangeFlow.first { it.exchanges.isNotEmpty() || it.status == LoadStatus.ERROR }
                        .also { logDebug(tag) { "GATE: exchange data ready, status=${it.status}, count=${it.exchanges.size}" } }
                }
                val mexcExchangeListDeferred = async {
                    mexcRepository.exchangeFlow.first { it.exchanges.isNotEmpty() || it.status == LoadStatus.ERROR }
                        .also { logDebug(tag) { "MEXC: exchange data ready, status=${it.status}, count=${it.exchanges.size}" } }
                }
                val lBankExchangeListDeferred = async {
                    lBankRepository.exchangeFlow.first { it.exchanges.isNotEmpty() || it.status == LoadStatus.ERROR }
                        .also { logDebug(tag) { "LBANK: exchange data ready, status=${it.status}, count=${it.exchanges.size}" } }
                }
                val binanceExchangeListDeferred = async {
                    binanceRepository.exchangeFlow.first { it.exchanges.isNotEmpty() || it.status == LoadStatus.ERROR }
                        .also { logDebug(tag) { "BINANCE: exchange data ready, status=${it.status}, count=${it.exchanges.size}" } }
                }
                val bingxExchangeListDeferred = async {
                    bingxRepository.exchangeFlow.first { it.exchanges.isNotEmpty() || it.status == LoadStatus.ERROR }
                        .also { logDebug(tag) { "BINGX: exchange data ready, status=${it.status}, count=${it.exchanges.size}" } }
                }
                val asterExchangeListDeferred = async {
                    asterRepository.exchangeFlow.first { it.exchanges.isNotEmpty() || it.status == LoadStatus.ERROR }
                        .also { logDebug(tag) { "ASTER: exchange data ready, status=${it.status}, count=${it.exchanges.size}" } }
                }
                val okxExchangeListDeferred = async {
                    okxRepository.exchangeFlow.first { it.exchanges.isNotEmpty() || it.status == LoadStatus.ERROR }
                        .also { logDebug(tag) { "OKX: exchange data ready, status=${it.status}, count=${it.exchanges.size}" } }
                }

                val fundingHistoryListDeferred = async {
                    cacheRepository.getCachedFundingHistory().getOrNull()
                        .also { logDebug(tag) { "Funding history data ready, count=${it?.size}" } }
                }

                val exchangePairs = combineAllExchangePairs(
                    lBankExchangeListDeferred.await(),
                    mexcExchangeListDeferred.await(),
                    gateExchangeListDeferred.await(),
                    binanceExchangeListDeferred.await(),
                    bingxExchangeListDeferred.await(),
                    asterExchangeListDeferred.await(),
                    okxExchangeListDeferred.await()
                )

                val filteredExchangePairs = exchangePairs.pairs
                    .filter {
                        (it.fundingFeeSpreadOrNull() ?: 0.05f) >= 0.0f &&
                                it.status != LoadStatus.ERROR
                    }
                val fundingSpreadList = filteredExchangePairs
                    .map { exchangePair ->
                        exchangePair.fundingFeeSpreadOrNull() ?: 0.05f
                    }
                val fundingSpreadRateList = fundingSpreadList
                    .normalize(0.0f, 40.0f)
                    .mapIndexed { i, rate ->
                        Pair(rate, filteredExchangePairs[i].tokenName)
                    }

                val spreadList = filteredExchangePairs
                    .map { exchangePair ->
                        exchangePair.spreadOrNull() ?: 0.0f
                    }
                val spreadRateList = spreadList
                    .normalize(0.0f, 15.0f)
                    .mapIndexed { i, rate ->
                        Pair(rate, filteredExchangePairs[i].tokenName)
                    }

                val fundingHistoryList = fundingHistoryListDeferred.await() ?: run {
                    logError(tag, "Cached funding history returned null")
                    emptyList()
                }
                val updateTimestampList = fundingHistoryList
                    .map { it.updateTimestamp }
                val existingFundingsTokens = fundingHistoryList.map { it.token }
                val updateTimestampRateList: MutableList<Pair<Float, String>> = updateTimestampList
                    .normalizeLong(29.0f, 0.0f)
                    .mapIndexed { i, rate ->
                        Pair(rate, fundingHistoryList[i].token)
                    }.plus(
                        exchangePairs
                            .pairs
                            .filter {
                                existingFundingsTokens.contains(it.tokenName).not()
                            }
                            .map { Pair(30.0f, it.tokenName) }
                    ).toMutableList()
                updateTimestampRateList
                    .toList()
                    .forEach { pairs ->
                        val missingHistoryRecords =
                            ExchangeName.entries.size - updateTimestampRateList.count { it.second == pairs.second }
                        repeat(missingHistoryRecords) {
                            updateTimestampRateList.add(Pair(30.0f, pairs.second))
                        }
                    }

                val pinnedRatesList = pinnedExchangePairsRepository.flow.first()
                    .map { Pair(1000.0, it.token) }

                val nonEmptyExchangePairs: List<ExchangePair> = exchangePairs.pairs.ifEmpty {
                    throw IllegalStateException("No exchange pairs")
                }
                val distinctExchangePairs: List<ExchangePair> = nonEmptyExchangePairs
                    .distinctBy { it.tokenName }
//                    .filterNot { exchangePairResult ->
//
//                        val exchangePair = exchangePairResult.getOrNull()
//                        val fundingHistoryFilteredList =
//                            fundingHistoryList.filter { it.token == exchangePair?.tokenName }
//
//                        val historyMissingData = ExchangeName.entries
//                            .toList()
//                            .map { exchangeName ->
//                                val historyNeverLoaded = fundingHistoryFilteredList.any {
//                                    it.exchangeName.name.equals(
//                                        exchangeName.name,
//                                        true
//                                    )
//                                }
//                                if (historyNeverLoaded) {
//                                    run<Boolean> {
//                                        fundingHistoryFilteredList.forEach { fundingHistory ->
//                                            val list = fundingHistory
//                                                .list
//                                            list.forEachIndexed { index, fundingItem ->
//                                                if (fundingHistory.list.size > index + 1) {
//                                                    if (fundingItem.settleTime != list[index + 1].settleTime - list[index + 1].cycle) {
//                                                        return@run true
//                                                    }
//                                                }
//                                            }
//                                            if (list.isNotEmpty()) {
//                                                if (System.currentTimeMillis() - Period.TWO_WEEKS.timeMillis <= list[0].settleTime - Period.EIGHT_HOURS.timeMillis) {
//                                                    return@run true
//                                                }
//                                            }
//                                        }
//                                        false
//                                    }
//                                } else {
//                                    true
//                                }
//                            }
//
//                        historyMissingData.none { it }
//                    }
                val updateList: List<ExchangePair>? = distinctExchangePairs
                    .takeIf { it.isNotEmpty() }
                    ?.sortedBy { exchangePair ->

                        val tokenFundingSpreadRateList = fundingSpreadRateList
                            .filter { it.second == exchangePair.tokenName }
                        val fundingSpreadRate =
                            tokenFundingSpreadRateList.sumOfFloat { it.first } / tokenFundingSpreadRateList.size

                        val tokenSpreadRateList = spreadRateList
                            .filter { it.second == exchangePair.tokenName }
                        val spreadRate =
                            tokenSpreadRateList.sumOfFloat { it.first } / tokenSpreadRateList.size

                        val tokenUpdateTimestampRateList = updateTimestampRateList
                            .filter { it.second == exchangePair.tokenName }
                        val updateTimestampRate =
                            tokenUpdateTimestampRateList.sumOfFloat { it.first } / tokenUpdateTimestampRateList.size

                        val pinnedRate = pinnedRatesList
                            .filter { it.second == exchangePair.tokenName }
                            .map { it.first }
                            .average()

                        fundingSpreadRate + spreadRate + updateTimestampRate + pinnedRate
                    }

                val lbankTokens = lBankRepository.exchangeFlow.first()
                    .exchanges
                    .map { it.token }
                    .toSet()

                val mexcTokens = mexcRepository.exchangeFlow.first()
                    .exchanges
                    .map { it.token }
                    .toSet()

                val gateTokens = gateRepository.exchangeFlow.first()
                    .exchanges
                    .map { it.token }
                    .toSet()

                val binanceTokens = binanceRepository.exchangeFlow.first()
                    .exchanges
                    .map { it.token }
                    .toSet()

                val bingxTokens = bingxRepository.exchangeFlow.first()
                    .exchanges
                    .map { it.token }
                    .toSet()

                val asterTokens = asterRepository.exchangeFlow.first()
                    .exchanges
                    .map { it.token }
                    .toSet()

                val okxTokens = okxRepository.exchangeFlow.first()
                    .exchanges
                    .map { it.token }
                    .toSet()

                val tokensFlow: Flow<String> = if (updateList == null) {
                    emptyFlow()
                } else {
                    updateList
                        .asFlow()
                        .map { exchangePair -> exchangePair.tokenName }
                        .distinctUntilChanged()
                }

                var lbank = 0
                var mexc = 0
                var gate = 0
                var binance = 0
                var bingx = 0
                var aster = 0
                var okx = 0
                merge(
                    tokensFlow.fetchForRepo(
                        1,
                        lbankTokens,
                        getUpdateNotRequiredTokens(
                            fundingHistoryList,
                            lBankExchangeListDeferred.await().exchanges,
                            ExchangeName.LBank
                        )
                    ) { token ->
                        val i = lbank
                        lbank += 1
                        logDebug(tag) { "LBANK: $i funding history $token" }
                        val result = lBankRepository.fetchFundingHistory(token, historyAge)
                        logDebug(tag) { "LBANK: $i funding history $token FINISH" }
                        result
                    },
                    tokensFlow.fetchForRepo(
                        1,
                        mexcTokens,
                        getUpdateNotRequiredTokens(
                            fundingHistoryList,
                            mexcExchangeListDeferred.await().exchanges,
                            ExchangeName.Mexc
                        )
                    ) { token ->
                        val i = mexc
                        mexc += 1
                        logDebug(tag) { "MEXC: $i funding history $token" }
                        val result = mexcRepository.fetchFundingHistory(token, historyAge)
                        logDebug(tag) { "MEXC: $i funding history $token FINISH" }
                        result
                    },
                    tokensFlow.fetchForRepo(
                        1,
                        gateTokens,
                        getUpdateNotRequiredTokens(
                            fundingHistoryList,
                            gateExchangeListDeferred.await().exchanges,
                            ExchangeName.Gate
                        )
                    ) { token ->
                        val i = gate
                        gate += 1
                        logDebug(tag) { "GATE: $i funding history $token" }
                        val result = gateRepository.fetchFundingHistory(token, historyAge)
                        logDebug(tag) { "GATE: $i funding history $token FINISH" }
                        result
                    },
                    tokensFlow.fetchForRepo(
                        1,
                        binanceTokens,
                        getUpdateNotRequiredTokens(
                            fundingHistoryList,
                            binanceExchangeListDeferred.await().exchanges,
                            ExchangeName.Binance
                        )
                    ) { token ->
                        val i = binance
                        binance += 1
                        logDebug(tag) { "BINANCE: $i funding history $token" }
                        val result = binanceRepository.fetchFundingHistory(
                            token,
                            Period.TWO_WEEKS.timeMillis
                        )
                        logDebug(tag) { "BINANCE: $i funding history $token FINISH" }
                        result
                    },
                    tokensFlow.fetchForRepo(
                        1,
                        bingxTokens,
                        getUpdateNotRequiredTokens(
                            fundingHistoryList,
                            bingxExchangeListDeferred.await().exchanges,
                            ExchangeName.Bingx
                        )
                    ) { token ->
                        val i = bingx
                        bingx += 1
                        logDebug(tag) { "BINGX: $i funding history $token" }
                        val result = bingxRepository.fetchFundingHistory(token, historyAge)
                        logDebug(tag) { "BINGX: $i funding history $token FINISH" }
                        result
                    },
                    tokensFlow.fetchForRepo(
                        1,
                        asterTokens,
                        getUpdateNotRequiredTokens(
                            fundingHistoryList,
                            asterExchangeListDeferred.await().exchanges,
                            ExchangeName.Aster
                        )
                    ) { token ->
                        val i = aster
                        aster += 1
                        logDebug(tag) { "ASTER: $i funding history $token" }
                        val result = asterRepository.fetchFundingHistory(token, historyAge)
                        logDebug(tag) { "ASTER: $i funding history $token FINISH" }
                        result
                    },
                    tokensFlow.fetchForRepo(
                        1,
                        okxTokens,
                        getUpdateNotRequiredTokens(
                            fundingHistoryList,
                            okxExchangeListDeferred.await().exchanges,
                            ExchangeName.Okx
                        )
                    ) { token ->
                        val i = okx
                        okx += 1
                        logDebug(tag) { "OKX: $i funding history $token" }
                        val result = okxRepository.fetchFundingHistory(token, historyAge)
                        logDebug(tag) { "OKX: $i funding history $token FINISH" }
                        result
                    },
                ).collect {}
                logDebug(tag) { "-----------Funding history fetch FINISHED-------" }
                DataResult.Success(Unit, getCurrentTimestamp())
            } catch (e: Throwable) {
                logError(tag, e)
                return@withContext DataResult.Error(e)
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun Flow<String>.fetchForRepo(
        parallelism: Int,
        allowedTokens: Set<String>,
        updateNotRequiredTokens: Set<String>,
        fetch: suspend (String) -> DataResult<Any>
    ): Flow<Unit> =
        this
            .filter { it in allowedTokens }
            .filterNot { it in updateNotRequiredTokens }
            .flatMapMerge(concurrency = parallelism) { token ->
                flow {
                    val result = fetch(token)
                    if (result.isException) {
                        throw result.extractException()
                    }
                    emit(Unit)
                }
                    .retryWhen { cause, attempt ->
                        if (attempt < 3) {
                            true
                        } else {
                            logError(tag, "Error fetching after 3 attempts: $token: $cause")
                            false
                        }
                    }
                    .catch { cause ->
                        if (cause is CancellationException) throw cause
                        logError(tag, "Skipping token after retries: $token", cause)
                    }
                    .flowOn(Dispatchers.Default)
            }

    private fun List<FundingHistory.Funding>.sortedByDescendingSettleTimeIfNeeded(): List<FundingHistory.Funding> {
        for (index in 1 until size) {
            if (this[index - 1].settleTime < this[index].settleTime) {
                return sortedByDescending { it.settleTime }
            }
        }
        return this
    }

    private fun getUpdateNotRequiredTokens(
        fundingHistoryList: List<FundingHistory>,
        exchangeList: List<Exchange>,
        exchangeName: ExchangeName
    ): Set<String> {
        val exchangeByToken = HashMap<String, Exchange>(exchangeList.size)
        for (exchange in exchangeList) {
            if (exchangeByToken.containsKey(exchange.token).not()) {
                exchangeByToken[exchange.token] = exchange
            }
        }
        val currentTimestamp = getCurrentTimestamp()

        val result = fundingHistoryList
            .asSequence()
            .filter { it.exchangeName == exchangeName }
            .filter { fundingHistory ->

                var isDataInMiddleMissing = false
                var isEarliestFundingMissing = false
                val isUpdateTimestampOutdated: Boolean

                val fundingItemsHistoryList =
                    fundingHistory.list.sortedByDescendingSettleTimeIfNeeded()

                val tokenExchange = exchangeByToken[fundingHistory.token]
                val hasUpdateRate =
                    tokenExchange != null && tokenExchange.hasFundingTimeRate()
                val updateRate = tokenExchange?.fundingTimeRate ?: 0L
                val updateRateTs =
                    if (tokenExchange == null || tokenExchange.fundingTimeRateStatus == LoadStatus.ERROR) {
                        0L
                    } else {
                        tokenExchange.fundingTimeRateTs
                    }

                if (hasUpdateRate.not() ||
                    currentTimestamp - updateRateTs >= Period.ONE_HOUR.timeMillis
                ) {
                    val hourFundingHistoryFetched =
                        fundingHistory.updateTimestamp - (fundingHistory.updateTimestamp % Period.ONE_HOUR.timeMillis)
                    isUpdateTimestampOutdated =
                        currentTimestamp - Period.ONE_HOUR.timeMillis >= hourFundingHistoryFetched
                } else {
                    if (fundingItemsHistoryList.isEmpty()) {
                        val hourFundingHistoryFetched =
                            fundingHistory.updateTimestamp - (fundingHistory.updateTimestamp % Period.ONE_HOUR.timeMillis)
                        isUpdateTimestampOutdated =
                            currentTimestamp - updateRate <= hourFundingHistoryFetched
                    } else {
                        val latestSettleTime = fundingItemsHistoryList.first().settleTime
                        isUpdateTimestampOutdated =
                            currentTimestamp - updateRate >= latestSettleTime
                    }
                }


                for (index in fundingItemsHistoryList.indices) {
                    if (index + 1 >= fundingItemsHistoryList.size) break
                    val fundingItem = fundingItemsHistoryList[index]
                    if (fundingItem.settleTime - fundingItem.cycle != fundingItemsHistoryList[index + 1].settleTime) {
                        isDataInMiddleMissing = true
                        break
                    }
                }
                if (fundingItemsHistoryList.isNotEmpty() && fundingItemsHistoryList.last().settleTime >= currentTimestamp - historyAge) {
                    if (fundingHistory.earliestSettleTimeSeen == null) {
                        isEarliestFundingMissing = true
                    } else if (fundingHistory.earliestSettleTimeSeen < fundingItemsHistoryList.last().settleTime) {
                        isEarliestFundingMissing = true
                    } else {
                        if (fundingHistory.isEarliestSettleTimeInitial.not()) {
                            isEarliestFundingMissing = true
                        }
                    }
                }

                if (isUpdateTimestampOutdated || isDataInMiddleMissing || isEarliestFundingMissing) {
                    logDebug(tag) {
                        "Update required for $exchangeName ${fundingHistory.token}: isUpdateTimestampOutdated = $isUpdateTimestampOutdated, isDataInMiddleMissing = $isDataInMiddleMissing, isEarliestFundingMissing = $isEarliestFundingMissing"
                    }
                }

                isUpdateTimestampOutdated.not() && isDataInMiddleMissing.not() && isEarliestFundingMissing.not()
            }
            .map { it.token }
            .toSet()

        logDebug(tag) {
            "Update not required for $exchangeName: ${result.size}/${exchangeList.filter { it.exchangeName == exchangeName }.size}"
        }
        return result
    }
}