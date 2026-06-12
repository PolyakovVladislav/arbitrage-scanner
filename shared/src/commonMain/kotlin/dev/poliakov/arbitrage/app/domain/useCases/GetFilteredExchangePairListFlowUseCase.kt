package dev.poliakov.arbitrage.app.domain.useCases

import dev.poliakov.arbitrage.app.data.repositoryImpl.mapper.combineAllExchangePairs
import dev.poliakov.arbitrage.app.domain.AsterRepository
import dev.poliakov.arbitrage.app.domain.BinanceRepository
import dev.poliakov.arbitrage.app.domain.BingxRepository
import dev.poliakov.arbitrage.app.domain.GateRepository
import dev.poliakov.arbitrage.app.domain.LBankRepository
import dev.poliakov.arbitrage.app.domain.MexcRepository
import dev.poliakov.arbitrage.app.domain.OkxRepository
import dev.poliakov.arbitrage.app.domain.PinnedExchangePairsRepository
import dev.poliakov.arbitrage.app.domain.UserPreferencesRepository
import dev.poliakov.arbitrage.app.domain.models.alarms.MathCondition
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangePairsSnapshot
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.PositionType
import dev.poliakov.arbitrage.app.domain.models.exchange.amountTrade24OrNull
import dev.poliakov.arbitrage.app.domain.models.exchange.fundingFeeSpreadOrNull
import dev.poliakov.arbitrage.app.domain.models.exchange.limitLongOrNull
import dev.poliakov.arbitrage.app.domain.models.exchange.limitShortOrNull
import dev.poliakov.arbitrage.app.domain.models.exchange.spreadOrNull
import dev.poliakov.arbitrage.app.domain.models.userPreferences.LogicalCondition
import dev.poliakov.arbitrage.app.domain.models.userPreferences.MathConditionAndValue
import dev.poliakov.arbitrage.log.logError
import dev.poliakov.arbitrage.utils.combineLatest
import dev.poliakov.arbitrage.utils.combineLatestAny
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen

class GetFilteredExchangePairListFlowUseCase(
    private val lBankRepository: LBankRepository,
    private val mexcRepository: MexcRepository,
    private val gateRepository: GateRepository,
    private val binanceRepository: BinanceRepository,
    private val bingxRepository: BingxRepository,
    private val asterRepository: AsterRepository,
    private val okxRepository: OkxRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val pinnedExchangePairsRepository: PinnedExchangePairsRepository
) {

    private val tag = "GetExchangePairListFlowUseCase"

    operator fun invoke(
        globalSample: Long,
        searchTextFlow: Flow<String>,
        isSearchActiveFlow: Flow<Boolean>
    ): Flow<ExchangePairsSnapshot> {
        var lastCalculationsTimestamp = 0L

        val exchangePairsFlow = combineLatestAny(
            lBankRepository.exchangeFlow,
            mexcRepository.exchangeFlow,
            gateRepository.exchangeFlow,
            binanceRepository.exchangeFlow,
            bingxRepository.exchangeFlow,
            asterRepository.exchangeFlow,
            okxRepository.exchangeFlow
        ) { lbankExchangeResult, mexcExchangeResult, gateExchangeResult, binanceExchangeResult, bingxExchangeResult, asterExchangeResult, okxExchangeResult ->
            if (lbankExchangeResult.status != LoadStatus.ERROR &&
                mexcExchangeResult.status != LoadStatus.ERROR &&
                gateExchangeResult.status != LoadStatus.ERROR &&
                binanceExchangeResult.status != LoadStatus.ERROR &&
                bingxExchangeResult.status != LoadStatus.ERROR &&
                asterExchangeResult.status != LoadStatus.ERROR &&
                okxExchangeResult.status != LoadStatus.ERROR &&
                lastCalculationsTimestamp >= System.currentTimeMillis() - globalSample
            ) {
                return@combineLatestAny null
            } else {
                lastCalculationsTimestamp = System.currentTimeMillis()
                combineAllExchangePairs(
                    lbankExchangeResult,
                    mexcExchangeResult,
                    gateExchangeResult,
                    binanceExchangeResult,
                    bingxExchangeResult,
                    asterExchangeResult,
                    okxExchangeResult
                )
            }
        }
            .flowOn(Dispatchers.Default)
            .catch { throwable ->
                logError(tag, throwable)
            }
            .retryWhen { cause, _ -> cause !is CancellationException }
            .filterNotNull()

        val filterConditionsFlow =
            userPreferencesRepository
                .userPreferencesFlow
                .map { it.filterMathConditions }
                .distinctUntilChanged()

        val pinnedExchangePairsFlow = pinnedExchangePairsRepository.flow

        return combineLatest(
            exchangePairsFlow,
            filterConditionsFlow,
            pinnedExchangePairsFlow,
            searchTextFlow,
            isSearchActiveFlow
        ) { exchangePairs, filterConditions, pinnedExchangePairs, searchText, isSearchActive ->
            val filteredExchangePairs =
                if (searchText?.isNotEmpty() == true && isSearchActive == true) {
                    exchangePairs?.pairs?.filter { pair ->
                        pair.tokenName.contains(
                            searchText,
                            ignoreCase = true
                        )
                    }
                } else {
                    exchangePairs?.pairs
                }

            val resultList = if (filterConditions == null) {
                emptyList()
            } else {
                filteredExchangePairs?.filter { pair ->

                        fun pass(cond: MathConditionAndValue, candidate: Double?): Boolean =
                            if (!cond.isEnabled) {
                                true
                            } else {
                                candidate?.let {
                                    when (cond.mathCondition) {
                                        MathCondition.GREATER_THAN -> it > cond.value
                                        MathCondition.LESS_THAN -> it < cond.value
                                    }
                                }
                                    ?: false
                            }

                        fun pass(cond: MathConditionAndValue, candidate: Float): Boolean =
                            if (!cond.isEnabled) {
                                true
                            } else {
                                candidate.let {
                                    when (cond.mathCondition) {
                                        MathCondition.GREATER_THAN -> it > cond.value
                                        MathCondition.LESS_THAN -> it < cond.value
                                    }
                                }
                            }

                        val isPairPinned = pinnedExchangePairs?.any { pinnedExchangePair ->
                            pair.tokenName == pinnedExchangePair.token &&
                                    pair.exchangeOne.exchangeName == pinnedExchangePair.exchangeName1 &&
                                    pair.exchangeTwo.exchangeName == pinnedExchangePair.exchangeName2 &&
                                    pair.exchangeOnePositionType == pinnedExchangePair.positionTypeExchange1 &&
                                    pair.exchangeTwoPositionType == pinnedExchangePair.positionTypeExchange2
                        } ?: false

                        val exchangeOk =
                            if (filterConditions.enabledExchanges.size == ExchangeName.entries.size) {
                                true
                            } else {
                                filterConditions.enabledExchanges.any { exchangeName ->
                                    pair.exchangeOne.exchangeName == exchangeName
                                } && filterConditions.enabledExchanges.any { exchangeName ->
                                    pair.exchangeTwo.exchangeName == exchangeName
                                }
                            }

                        val fundingSpreadOk = pass(
                            filterConditions.fundingSpreadCondition,
                            pair.fundingFeeSpreadOrNull() ?: Float.MAX_VALUE
                        )

                        val spreadOk = pass(
                            filterConditions.spreadCondition,
                            pair.spreadOrNull() ?: 0f
                        )

                        val fundingSpreadEnabled =
                            filterConditions.fundingSpreadCondition.isEnabled
                        val spreadEnabled = filterConditions.spreadCondition.isEnabled
                        val isAnd =
                            filterConditions.fundingAndSpreadLogicalCondition == LogicalCondition.AND

                        val fundingAndSpreadOk = when {
                            fundingSpreadEnabled && spreadEnabled && isAnd -> fundingSpreadOk && spreadOk
                            fundingSpreadEnabled && spreadEnabled && !isAnd -> fundingSpreadOk || spreadOk
                            fundingSpreadEnabled -> fundingSpreadOk
                            spreadEnabled -> spreadOk
                            else -> true
                        }

                        val amount24hOk = pass(
                            filterConditions.amountTrade24hCondition,
                            minOf(
                                pair.exchangeOne.amountTrade24OrNull() ?: 0.0,
                                pair.exchangeTwo.amountTrade24OrNull() ?: 0.0
                            )
                        )

                        val positionOneLimit = when (pair.exchangeOnePositionType) {
                            PositionType.Long -> pair.exchangeOne.limitLongOrNull()
                            PositionType.Short -> pair.exchangeOne.limitShortOrNull()
                        } ?: Double.MAX_VALUE
                        val positionTwoLimit = when (pair.exchangeTwoPositionType) {
                            PositionType.Long -> pair.exchangeTwo.limitLongOrNull()
                            PositionType.Short -> pair.exchangeTwo.limitShortOrNull()
                        } ?: Double.MAX_VALUE

                        val limitsOk = pass(
                            filterConditions.limitsCondition,
                            minOf(
                                positionOneLimit,
                                positionTwoLimit
                            )
                        )

                        val sum24hOk = pass(
                            filterConditions.fundingSum1Day,
                            pair.fundingFee24hSpread?.fundingFeeSpreadSum
                                ?: Float.MAX_VALUE
                        )

                        val sum2dOk = pass(
                            filterConditions.fundingSum2Days,
                            pair.fundingFee2dSpread?.fundingFeeSpreadSum
                                ?: Float.MAX_VALUE
                        )

                        val sum3dOk = pass(
                            filterConditions.fundingSum3Days,
                            pair.fundingFee3dSpread?.fundingFeeSpreadSum
                                ?: Float.MAX_VALUE
                        )

                        val sum7dOk = pass(
                            filterConditions.fundingSum7Days,
                            pair.fundingFee7dSpread?.fundingFeeSpreadSum
                                ?: Float.MAX_VALUE
                        )

                        val sum14dOk = pass(
                            filterConditions.fundingSum14Days,
                            pair.fundingFee14dSpread?.fundingFeeSpreadSum
                                ?: Float.MAX_VALUE
                        )
                        isPairPinned || (
                                exchangeOk &&
                                        fundingAndSpreadOk &&
                                        amount24hOk &&
                                        limitsOk &&
                                        sum24hOk &&
                                        sum2dOk &&
                                        sum3dOk &&
                                        sum7dOk &&
                                        sum14dOk
                                )
                } ?: emptyList()
            }

            when {
                exchangePairs == null -> null
                exchangePairs.status == LoadStatus.ERROR -> exchangePairs
                else -> ExchangePairsSnapshot(
                    exchangePairs.status,
                    exchangePairs.timestamp,
                    pairs = resultList
                )
            }
        }
            .filterNotNull()
    }
}
