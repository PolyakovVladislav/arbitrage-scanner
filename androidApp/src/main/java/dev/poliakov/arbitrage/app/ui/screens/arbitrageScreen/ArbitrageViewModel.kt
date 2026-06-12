package dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.poliakov.arbitrage.app.domain.AlarmsRepository
import dev.poliakov.arbitrage.app.domain.BackgroundWorkFetchScheduler
import dev.poliakov.arbitrage.app.domain.PinnedExchangePairsRepository
import dev.poliakov.arbitrage.app.domain.models.alarms.AlarmCondition
import dev.poliakov.arbitrage.app.domain.models.exchange.Exchange
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangePair
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.PositionType
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistorySpread
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingPeriodHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.fundingClockOrNull
import dev.poliakov.arbitrage.app.domain.models.exchange.fundingFeeOrNull
import dev.poliakov.arbitrage.app.domain.models.exchange.fundingFeeSpreadOrNull
import dev.poliakov.arbitrage.app.domain.models.exchange.fundingTimeRateOrNull
import dev.poliakov.arbitrage.app.domain.models.exchange.predictedFundingFee8hOrNull
import dev.poliakov.arbitrage.app.domain.models.exchange.spreadOrNull
import dev.poliakov.arbitrage.app.domain.models.userPreferences.PinnedExchangePair
import dev.poliakov.arbitrage.app.domain.useCases.FetchRepetitiveExchangeUseCase
import dev.poliakov.arbitrage.app.domain.useCases.GetFilteredExchangePairListFlowUseCase
import dev.poliakov.arbitrage.app.domain.useCases.remoteConfig.IsDemoEnabledUseCase
import dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.models.ArbitrageScreenUiState
import dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.models.ExchangePairUiState
import dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.models.ExchangeUiState
import dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.models.PinnedUiState
import dev.poliakov.arbitrage.app.ui.screens.arbitrageScreen.models.SortingOrder
import dev.poliakov.arbitrage.app.ui.utils.UiState
import dev.poliakov.arbitrage.extensions.roundTo
import dev.poliakov.arbitrage.log.logDebug
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class ArbitrageViewModel(
    private val getFilteredExchangePairListFlowUseCase: GetFilteredExchangePairListFlowUseCase,
    private val fetchRepetitiveExchangeUseCase: FetchRepetitiveExchangeUseCase,
    isDemoEnabledUseCase: IsDemoEnabledUseCase,
    private val pinnedExchangePairsRepository: PinnedExchangePairsRepository,
    private val alarmsRepository: AlarmsRepository,
    private val backgroundWorkFetchScheduler: BackgroundWorkFetchScheduler
) : ViewModel() {

    private val tag = "ArbitrageViewModel"

    val arbitrageScreenUiState: MutableStateFlow<ArbitrageScreenUiState> = MutableStateFlow(
        ArbitrageScreenUiState(
            sortingOrder = SortingOrder.DescendingFunding8h,
            searchText = "",
            isSearchActive = false,
            exchangePairs = emptyList(),
            toast = null,
            isLoading = true
        )
    )
    private val isDemoActivated = isDemoEnabledUseCase.invoke().getOrNull() ?: false
    private var fetchJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.Default) {
            val filteredExchangePairsFlow = getFilteredExchangePairListFlowUseCase(
                5000,
                arbitrageScreenUiState.map { it.searchText }.distinctUntilChanged(),
                arbitrageScreenUiState.map { it.isSearchActive }.distinctUntilChanged()
            )

            val sortingOrderFlow = arbitrageScreenUiState
                .map { it.sortingOrder }
                .distinctUntilChanged()

            combine(
                filteredExchangePairsFlow,
                pinnedExchangePairsRepository.flow,
                alarmsRepository.alarmsFlow,
                sortingOrderFlow,
            ) { filteredExchangePairsSnapshot, pinnedExchangePairs, alarmList, sortingOrder ->

                if (isDemoActivated.not()) {
                    arbitrageScreenUiState.value = arbitrageScreenUiState.value.copy(
                        toast = "Update to latest version"
                    )
                    return@combine emptyList()
                }

                when (filteredExchangePairsSnapshot.status) {
                    LoadStatus.ERROR -> {
                        arbitrageScreenUiState.value = arbitrageScreenUiState.value.copy(
                            toast = filteredExchangePairsSnapshot.error?.message
                        )
                    }

                    LoadStatus.LOADING -> {
                        arbitrageScreenUiState.value = arbitrageScreenUiState.value.copy(
                            isLoading = true
                        )
                    }

                    else -> {
                        arbitrageScreenUiState.value = arbitrageScreenUiState.value.copy(
                            isLoading = false
                        )
                    }
                }

                val filteredExchangePairs = filteredExchangePairsSnapshot.pairs

                val firstSortedFilteredExchangePairs = when (sortingOrder) {
                    SortingOrder.IncreasingStabilityRate24h, SortingOrder.IncreasingStabilityRate2d, SortingOrder.IncreasingStabilityRate3d,
                    SortingOrder.IncreasingStabilityRate7d, SortingOrder.IncreasingStabilityRate14d -> {
                        filteredExchangePairs.sortedBy {
                            it.fundingFeeSpreadOrNull() ?: 0.0f
                        }
                    }

                    SortingOrder.DescendingStabilityRate24h, SortingOrder.DescendingStabilityRate2d, SortingOrder.DescendingStabilityRate3d, SortingOrder.DescendingStabilityRate7d, SortingOrder.DescendingStabilityRate14d -> {
                        filteredExchangePairs.sortedByDescending {
                            it.fundingFeeSpreadOrNull() ?: 0.0f
                        }
                    }

                    else -> filteredExchangePairs
                }

                val sortedFilteredExchangePairs = when (sortingOrder) {
                    SortingOrder.IncreasingFundingTime -> {
                        firstSortedFilteredExchangePairs.sortedByDescending {
                            min(
                                it.exchangeOne.fundingTimeRateOrNull()
                                    ?: Long.MAX_VALUE,
                                it.exchangeTwo.fundingTimeRateOrNull()
                                    ?: Long.MAX_VALUE
                            )
                        }
                    }

                    SortingOrder.DescendingFundingTime -> {
                        firstSortedFilteredExchangePairs.sortedBy {
                            min(
                                it.exchangeOne.fundingTimeRateOrNull()
                                    ?: Long.MAX_VALUE,
                                it.exchangeTwo.fundingTimeRateOrNull()
                                    ?: Long.MAX_VALUE
                            )
                        }
                    }

                    SortingOrder.IncreasingFunding -> {
                        firstSortedFilteredExchangePairs.sortedBy { it.fundingFeeSpreadOrNull() }
                    }

                    SortingOrder.DescendingFunding -> {
                        firstSortedFilteredExchangePairs.sortedByDescending { it.fundingFeeSpreadOrNull() }
                    }

                    SortingOrder.IncreasingFunding8h -> {
                        firstSortedFilteredExchangePairs.sortedBy { it.predictedFundingFee8hOrNull() }
                    }

                    SortingOrder.DescendingFunding8h -> {
                        firstSortedFilteredExchangePairs.sortedByDescending { it.predictedFundingFee8hOrNull() }
                    }

                    SortingOrder.IncreasingSpread -> {
                        firstSortedFilteredExchangePairs.sortedBy { it.spreadOrNull() }
                    }

                    SortingOrder.DescendingSpread -> {
                        firstSortedFilteredExchangePairs.sortedByDescending { it.spreadOrNull() }
                    }

                    SortingOrder.IncreasingFunding24h -> {
                        firstSortedFilteredExchangePairs.sortedBy {
                            it.fundingFee24hSpread?.fundingFeeSpreadSum
                                ?: 0.0f
                        }
                    }

                    SortingOrder.DescendingFunding24h -> {
                        firstSortedFilteredExchangePairs.sortedByDescending {
                            it.fundingFee24hSpread?.fundingFeeSpreadSum
                                ?: 0.0f
                        }
                    }

                    SortingOrder.IncreasingStabilityRate24h -> {
                        firstSortedFilteredExchangePairs.sortedBy {
                            it.fundingFee24hSpread?.stabilityRate ?: 0.0f
                        }
                    }

                    SortingOrder.DescendingStabilityRate24h -> {
                        firstSortedFilteredExchangePairs.sortedByDescending {
                            it.fundingFee24hSpread?.stabilityRate ?: 0.0f
                        }
                    }

                    SortingOrder.IncreasingFunding2d -> {
                        firstSortedFilteredExchangePairs.sortedBy {
                            it.fundingFee2dSpread?.fundingFeeSpreadSum
                                ?: 0.0f
                        }
                    }

                    SortingOrder.DescendingFunding2d -> {
                        firstSortedFilteredExchangePairs.sortedByDescending {
                            it.fundingFee2dSpread?.fundingFeeSpreadSum
                                ?: 0.0f
                        }
                    }

                    SortingOrder.IncreasingStabilityRate2d -> {
                        firstSortedFilteredExchangePairs.sortedBy {
                            it.fundingFee2dSpread?.stabilityRate ?: 0.0f
                        }
                    }

                    SortingOrder.DescendingStabilityRate2d -> {
                        firstSortedFilteredExchangePairs.sortedByDescending {
                            it.fundingFee2dSpread?.stabilityRate ?: 0.0f
                        }
                    }

                    SortingOrder.IncreasingFunding3d -> {
                        firstSortedFilteredExchangePairs.sortedBy {
                            it.fundingFee3dSpread?.fundingFeeSpreadSum
                                ?: 0.0f
                        }
                    }

                    SortingOrder.DescendingFunding3d -> {
                        firstSortedFilteredExchangePairs.sortedByDescending {
                            it.fundingFee3dSpread?.fundingFeeSpreadSum
                                ?: 0.0f
                        }
                    }

                    SortingOrder.IncreasingStabilityRate3d -> {
                        firstSortedFilteredExchangePairs.sortedBy {
                            it.fundingFee3dSpread?.stabilityRate ?: 0.0f
                        }
                    }

                    SortingOrder.DescendingStabilityRate3d -> {
                        firstSortedFilteredExchangePairs.sortedByDescending {
                            it.fundingFee3dSpread?.stabilityRate ?: 0.0f
                        }
                    }

                    SortingOrder.IncreasingFunding7d -> {
                        firstSortedFilteredExchangePairs.sortedBy {
                            it.fundingFee7dSpread?.fundingFeeSpreadSum
                                ?: 0.0f
                        }
                    }

                    SortingOrder.DescendingFunding7d -> {
                        firstSortedFilteredExchangePairs.sortedByDescending {
                            it.fundingFee7dSpread?.fundingFeeSpreadSum
                                ?: 0.0f
                        }
                    }

                    SortingOrder.IncreasingStabilityRate7d -> {
                        firstSortedFilteredExchangePairs.sortedBy {
                            it.fundingFee7dSpread?.stabilityRate ?: 0.0f
                        }
                    }

                    SortingOrder.DescendingStabilityRate7d -> {
                        firstSortedFilteredExchangePairs.sortedByDescending {
                            it.fundingFee7dSpread?.stabilityRate ?: 0.0f
                        }
                    }

                    SortingOrder.IncreasingFunding14d -> {
                        firstSortedFilteredExchangePairs.sortedBy {
                            it.fundingFee14dSpread?.fundingFeeSpreadSum
                                ?: 0.0f
                        }
                    }

                    SortingOrder.DescendingFunding14d -> {
                        firstSortedFilteredExchangePairs.sortedByDescending {
                            it.fundingFee14dSpread?.fundingFeeSpreadSum
                                ?: 0.0f
                        }
                    }

                    SortingOrder.IncreasingStabilityRate14d -> {
                        firstSortedFilteredExchangePairs.sortedBy {
                            it.fundingFee14dSpread?.stabilityRate ?: 0.0f
                        }
                    }

                    SortingOrder.DescendingStabilityRate14d -> {
                        firstSortedFilteredExchangePairs.sortedByDescending {
                            it.fundingFee14dSpread?.stabilityRate ?: 0.0f
                        }
                    }
                }

                val convertedSortedExchangePairList = sortedFilteredExchangePairs
                    .map { exchangePair ->
                        convertExchangePair(
                            exchangePair,
                            pinnedExchangePairs,
                            alarmList
                        )
                    }
                val pinnedExchangePairsList =
                    convertedSortedExchangePairList.filter { exchangePair ->
                        exchangePair.data?.pinnedUiState?.isPinned == true
                    }
                val unPinnedExchangePairsList =
                    convertedSortedExchangePairList.filter { exchangePair ->
                        exchangePair.data?.pinnedUiState?.isPinned == false
                    }
                val isSearchActive = arbitrageScreenUiState.value.isSearchActive
                val searchText = arbitrageScreenUiState.value.searchText.uppercase()

                val exactUnpinnedMatches = if (isSearchActive && searchText.isNotEmpty()) {
                    unPinnedExchangePairsList.filter { exchangePair ->
                        exchangePair.data?.token == searchText
                    }
                } else {
                    emptyList()
                }
                val notExactUnpinnedMatches = unPinnedExchangePairsList.filter { exchangePair ->
                    exchangePair.data?.token != searchText
                }

                (pinnedExchangePairsList + exactUnpinnedMatches + notExactUnpinnedMatches)
            }.collect { exchangePairList ->
                arbitrageScreenUiState.value = arbitrageScreenUiState.value.copy(
                    exchangePairs = exchangePairList
                )
            }
        }
    }

    fun runFetching() {
        fetchJob = viewModelScope.launch(Dispatchers.Default) {
            backgroundWorkFetchScheduler.cancelBackgroundFundingSync()
            ExchangeName.entries.forEach {
                launch {
                    fetchRepetitiveExchangeUseCase(
                        it,
                        10_000,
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
    }

    fun scheduleBackgroundFetching() {
        backgroundWorkFetchScheduler.scheduleBackgroundFundingSync()
    }

    override fun onCleared() {
        scheduleBackgroundFetching()
        super.onCleared()
    }

    private fun convertExchangePair(
        exchangePair: ExchangePair,
        pinnedExchangePairs: List<PinnedExchangePair>,
        alarmList: List<AlarmCondition>
    ): UiState<ExchangePairUiState> {
        return when (exchangePair.status) {
            LoadStatus.ERROR -> UiState.Error(
                message = exchangePair.statusError?.message ?: "Unknown error"
            )

            LoadStatus.LOADING -> UiState.Loading(
                mapExchangePairToUi(exchangePair, pinnedExchangePairs, alarmList)
            )

            else -> UiState.Success(
                mapExchangePairToUi(exchangePair, pinnedExchangePairs, alarmList)
            )
        }
    }

    private fun convertExchange(exchange: Exchange, positionType: PositionType): ExchangeUiState {
        return ExchangeUiState(
            exchange = exchange.exchangeName.name,
            exchangeName = exchange.exchangeName,
            positionType = positionType,
            fundingFee = when (exchange.fundingFeeStatus) {
                LoadStatus.ERROR -> {
                    UiState.Error(exchange.fundingFeeError?.message ?: "Unknown error")
                }

                LoadStatus.LOADING -> {
                    UiState.Loading(
                        exchange.fundingFeeOrNull()?.times(100)?.toString()?.plus("%") ?: ""
                    )
                }

                else -> {
                    UiState.Success(
                        exchange.fundingFeeOrNull()!!.times(100).roundTo(2).toString().plus("%")
                    )
                }
            },
            fundingTimeRate = when (exchange.fundingTimeRateStatus) {
                LoadStatus.SUCCESS -> UiState.Success(
                    "${
                        exchange.fundingTimeRateOrNull()?.div(3600000)
                    }h"
                )

                LoadStatus.ERROR -> UiState.Error(
                    exchange.fundingTimeRateError?.message ?: "Unknown error"
                )

                else -> {
                    val loadingData = exchange.fundingTimeRateOrNull()
                    if (loadingData == null) {
                        UiState.Loading("")
                    } else {
                        UiState.Loading("${loadingData.div(3600000)}h")
                    }
                }
            },
            fundingClock = run {
                fun getFormatedTime(clock: Long): String {

                    val currentTime = System.currentTimeMillis()

                    val totalSeconds = abs((currentTime - clock) / 1000)

                    val minus = if (totalSeconds < 0) "-" else ""
                    val hours = totalSeconds / 3600
                    val minutes = (totalSeconds % 3600) / 60
                    val seconds = totalSeconds % 60

                    return String.format(
                        Locale.getDefault(),
                        "%s%02d:%02d:%02d",
                        minus,
                        hours,
                        minutes,
                        seconds
                    )
                }
                when (exchange.fundingClockStatus) {
                    LoadStatus.SUCCESS -> {
                        UiState.Success(
                            getFormatedTime(exchange.fundingClockOrNull()!!)
                        )
                    }

                    LoadStatus.ERROR -> UiState.Error(
                        exchange.fundingClockError?.message ?: "Unknown error"
                    )

                    else -> {
                        val clockData = exchange.fundingClockOrNull()
                        val data = if (clockData == null) {
                            ""
                        } else {
                            getFormatedTime(clockData)
                        }
                        UiState.Loading(data)
                    }
                }
            },
            limit = when (positionType) {
                PositionType.Short -> processLimitResult(
                    exchange.limitShort,
                    exchange.limitShortStatus,
                    exchange.limitShortError
                )

                PositionType.Long -> processLimitResult(
                    exchange.limitLong,
                    exchange.limitLongStatus,
                    exchange.limitLongError
                )
            },
            fundingFee24h = processFundingHistoryResult(
                exchange.fundingFee24h,
                exchange.fundingFee24hStatus
            ),
            fundingFee2d = processFundingHistoryResult(
                exchange.fundingFee2d,
                exchange.fundingFee2dStatus
            ),
            fundingFee3d = processFundingHistoryResult(
                exchange.fundingFee3d,
                exchange.fundingFee3dStatus
            ),
            fundingFee7d = processFundingHistoryResult(
                exchange.fundingFee7d,
                exchange.fundingFee7dStatus
            ),
            fundingFee14d = processFundingHistoryResult(
                exchange.fundingFee14d,
                exchange.fundingFee14dStatus
            )
        )
    }

    fun onSortingOrderChanged(sortingOrder: SortingOrder) {
        arbitrageScreenUiState.value = arbitrageScreenUiState.value.copy(
            sortingOrder = sortingOrder
        )
    }

    private fun mapExchangePairToUi(
        exchangePair: ExchangePair,
        pinnedExchangePairs: List<PinnedExchangePair>,
        alarmList: List<AlarmCondition>
    ): ExchangePairUiState {
        return ExchangePairUiState(
            token = exchangePair.tokenName,
            pinnedUiState = getPinnedUiState(exchangePair, pinnedExchangePairs),
//            isAlarmSet = isAlarmSetForPair(exchangePair, alarmList),
            exchangeUiState1 = convertExchange(
                exchangePair.exchangeOne,
                exchangePair.exchangeOnePositionType
            ),
            exchangeUiState2 = convertExchange(
                exchangePair.exchangeTwo,
                exchangePair.exchangeTwoPositionType
            ),
            fundingFeeSpread = convertFundingSpread(
                exchangePair.fundingFeeSpread,
                exchangePair.fundingFeeSpreadStatus,
                exchangePair.fundingFeeSpreadError
            ),
            fundingFeeSpreadColor = exchangePair.fundingFeeSpreadOrNull()?.let {
                getSpreadColor(it, -0.003f..0.003f)
            } ?: Color.Unspecified,
            predictedFundingFee8h = convertFundingSpread(
                exchangePair.predictedFundingFee8h,
                exchangePair.predictedFundingFee8hStatus,
                exchangePair.predictedFundingFee8hError
            ),
            predictedFundingFee8hColor = exchangePair.predictedFundingFee8hOrNull()?.let {
                getSpreadColor(it, -0.003f..0.003f)
            } ?: Color.Unspecified,
            spread = convertFundingSpread(
                exchangePair.spread,
                exchangePair.spreadStatus,
                exchangePair.spreadError
            ),
            spreadColor = getSpreadColor(exchangePair.spreadOrNull() ?: 0f, -0.002f..0.002f),
            fundingFeeSpread24h = convertFundingFeeSpreadSum(
                exchangePair.fundingFee24hSpread,
                exchangePair.fundingFee24hSpreadStatus,
                exchangePair.fundingFee24hSpreadError
            ),
            fundingFeeSpread24hStabilityRate = convertFundingFeeStabilityRate(
                exchangePair.fundingFee24hSpread,
                exchangePair.fundingFee24hSpreadStatus,
                exchangePair.fundingFee24hSpreadError
            ),
            fundingFeeSpread2d = convertFundingFeeSpreadSum(
                exchangePair.fundingFee2dSpread,
                exchangePair.fundingFee2dSpreadStatus,
                exchangePair.fundingFee2dSpreadError
            ),
            fundingFeeSpread2dStabilityRate = convertFundingFeeStabilityRate(
                exchangePair.fundingFee2dSpread,
                exchangePair.fundingFee2dSpreadStatus,
                exchangePair.fundingFee2dSpreadError
            ),
            fundingFeeSpread3d = convertFundingFeeSpreadSum(
                exchangePair.fundingFee3dSpread,
                exchangePair.fundingFee3dSpreadStatus,
                exchangePair.fundingFee3dSpreadError
            ),
            fundingFeeSpread3dStabilityRate = convertFundingFeeStabilityRate(
                exchangePair.fundingFee3dSpread,
                exchangePair.fundingFee3dSpreadStatus,
                exchangePair.fundingFee3dSpreadError
            ),
            fundingFeeSpread7d = convertFundingFeeSpreadSum(
                exchangePair.fundingFee7dSpread,
                exchangePair.fundingFee7dSpreadStatus,
                exchangePair.fundingFee7dSpreadError
            ),
            fundingFeeSpread7dStabilityRate = convertFundingFeeStabilityRate(
                exchangePair.fundingFee7dSpread,
                exchangePair.fundingFee7dSpreadStatus,
                exchangePair.fundingFee7dSpreadError
            ),
            fundingFeeSpread14d = convertFundingFeeSpreadSum(
                exchangePair.fundingFee14dSpread,
                exchangePair.fundingFee14dSpreadStatus,
                exchangePair.fundingFee14dSpreadError
            ),
            fundingFeeSpread14dStabilityRate = convertFundingFeeStabilityRate(
                exchangePair.fundingFee14dSpread,
                exchangePair.fundingFee14dSpreadStatus,
                exchangePair.fundingFee14dSpreadError
            ),
        )
    }

    private fun getPinnedUiState(
        exchangePair: ExchangePair,
        pinnedExchangePairs: List<PinnedExchangePair>
    ): PinnedUiState {
        if (pinnedExchangePairs.isEmpty()) {
            return PinnedUiState(
                pinId = null,
                isPinned = false
            )
        }
        val pinnedExchangePair = pinnedExchangePairs.find { pinnedExchangePair ->
            exchangePair.tokenName == pinnedExchangePair.token &&
                    exchangePair.exchangeOne.exchangeName == pinnedExchangePair.exchangeName1 &&
                    exchangePair.exchangeTwo.exchangeName == pinnedExchangePair.exchangeName2 &&
                    exchangePair.exchangeOnePositionType == pinnedExchangePair.positionTypeExchange1 &&
                    exchangePair.exchangeTwoPositionType == pinnedExchangePair.positionTypeExchange2
        }
        return if (pinnedExchangePair != null) {
            PinnedUiState(
                pinId = pinnedExchangePair.id,
                isPinned = true
            )
        } else {
            PinnedUiState(
                pinId = null,
                isPinned = false
            )
        }
    }

    private fun isAlarmSetForPair(
        exchangePair: ExchangePair,
        alarmList: List<AlarmCondition>
    ): Boolean {
        return false
//        return if (alarmList.isEmpty()) {
//            false
//        } else {
//            alarmList.any { alarm ->
//                val tokenCondition = when (alarm.tokens) {
//                    is TokenAlarmCondition.Any -> true
//                    is TokenAlarmCondition.Tokens -> {
//                        alarm.tokens.included.contains(exchangePair.tokenName) &&
//                                alarm.tokens.excluded.contains(exchangePair.tokenName).not()
//                    }
//                }
//                val exchangeCondition = alarm.exchanges.contains(exchangePair.exchangeOne.exchangeName) && alarm.exchanges.contains(exchangePair.exchangeTwo.exchangeName)
//
//
//                tokenCondition && exchangeCondition
//            }
//        }
    }

    private fun convertFundingSpread(
        value: Float,
        status: Byte,
        error: Throwable?
    ): UiState<String> {
        val spread = value.takeUnless { it.isNaN() }
        val formatted = if (spread == null) {
            ""
        } else {
            spread.times(100).roundTo(2).toString().plus("%")
        }
        return when (status) {
            LoadStatus.ERROR -> UiState.Error(error?.message ?: "Unknown error")
            LoadStatus.LOADING -> UiState.Loading(formatted)
            else -> UiState.Success(formatted)
        }
    }

    private fun convertFundingFeeSpreadSum(
        value: FundingHistorySpread?,
        status: Byte,
        error: Throwable?
    ): String {
        return when (status) {
            LoadStatus.ERROR -> error?.message ?: "Unknown error"
            else -> if (value == null) {
                ""
            } else {
                value.fundingFeeSpreadSum.times(100).roundTo(2).toString().plus("%")
            }
        }
    }

    private fun convertFundingFeeStabilityRate(
        value: FundingHistorySpread?,
        status: Byte,
        error: Throwable?
    ): UiState<String> {
        return when (status) {
            LoadStatus.ERROR -> UiState.Error(error?.message ?: "Unknown error")
            LoadStatus.LOADING -> {
                val stabilityRate = value?.stabilityRate
                if (stabilityRate == null) {
                    UiState.Loading("")
                } else {
                    UiState.Loading(stabilityRate.roundTo(2).toString())
                }
            }

            else -> UiState.Success(value?.stabilityRate?.roundTo(2)?.toString() ?: "")
        }
    }

    private fun getSpreadColor(value: Float, range: ClosedFloatingPointRange<Float>): Color {
        val clamped = value.coerceIn(range)
        val normalized = (clamped - range.start) / (range.endInclusive - range.start)
        val green = normalized
        val red = (1.0f - normalized)
        return Color(red, green, 0f)
    }

    private fun processLimitResult(
        value: Double,
        status: Byte,
        error: Throwable?
    ): UiState<String> {
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }

        fun formatValue(value: Double?, valueIfNull: String): String {
            return if (value != null) {
                formatter.format(value) + "$"
            } else {
                valueIfNull
            }
        }

        val limitValue: Double? = value.takeUnless { it.isNaN() }
        return when (status) {
            LoadStatus.SUCCESS -> UiState.Success(formatValue(limitValue, "-"))
            LoadStatus.ERROR -> UiState.Error(error?.message ?: "Unknown error")
            else -> UiState.Loading(formatValue(limitValue, ""))
        }
    }

    private fun processFundingHistoryResult(
        value: FundingPeriodHistory?,
        status: Byte
    ): UiState<String> {
        return when (status) {
            LoadStatus.LOADING -> {
                if (value == null) {
                    UiState.Loading("")
                } else {
                    UiState.Loading(
                        value.fundingFeeSum.times(100).roundTo(2).toString()
                            .plus("%")
                    )
                }
            }

            else -> {
                if (value == null) {
                    UiState.Success(
                        ""
                    )
                } else {
                    UiState.Success(
                        value.fundingFeeSum.times(100).roundTo(2).toString()
                            .plus("%")
                    )
                }
            }
        }
    }

    fun onSearchTextChanged(text: String) {
        arbitrageScreenUiState.value = arbitrageScreenUiState.value.copy(
            searchText = text,
            isSearchActive = true
        )
    }

    fun onSearchClicked() {
        arbitrageScreenUiState.value = arbitrageScreenUiState.value.copy(
            isSearchActive = true
        )
    }

    fun onCloseSearchClicked() {
        arbitrageScreenUiState.value = arbitrageScreenUiState.value.copy(
            searchText = "",
            isSearchActive = false
        )
    }

    fun onPinClicked(exchangePairUiState: ExchangePairUiState) {
        viewModelScope.launch {
            if (exchangePairUiState.pinnedUiState.isPinned) {
                exchangePairUiState.pinnedUiState.pinId?.let {
                    pinnedExchangePairsRepository.removePinnedExchangePair(
                        it
                    )
                }
            } else {
                pinnedExchangePairsRepository.addPinnedExchangePair(
                    token = exchangePairUiState.token,
                    exchangeName1 = exchangePairUiState.exchangeUiState1.exchangeName,
                    exchangeName2 = exchangePairUiState.exchangeUiState2.exchangeName,
                    positionTypeExchange1 = exchangePairUiState.exchangeUiState1.positionType,
                    positionTypeExchange2 = exchangePairUiState.exchangeUiState2.positionType
                )
            }
        }
    }
}