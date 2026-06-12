package dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.poliakov.arbitrage.app.domain.CacheRepository
import dev.poliakov.arbitrage.app.domain.PinnedExchangePairsRepository
import dev.poliakov.arbitrage.app.domain.models.DataResult
import dev.poliakov.arbitrage.app.domain.models.exchange.Exchange
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangeName
import dev.poliakov.arbitrage.app.domain.models.exchange.ExchangePair
import dev.poliakov.arbitrage.app.domain.models.exchange.Interval
import dev.poliakov.arbitrage.app.domain.models.exchange.LoadStatus
import dev.poliakov.arbitrage.app.domain.models.exchange.PositionType
import dev.poliakov.arbitrage.app.domain.models.exchange.RealtimeSpreadPair
import dev.poliakov.arbitrage.app.domain.models.exchange.RealtimeSpreadSnapshot
import dev.poliakov.arbitrage.app.domain.models.exchange.SingleExchangePairSnapshot
import dev.poliakov.arbitrage.app.domain.models.exchange.SpreadPair
import dev.poliakov.arbitrage.app.domain.models.exchange.amountTrade24OrNull
import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory
import dev.poliakov.arbitrage.app.domain.models.exchange.fundingClockOrNull
import dev.poliakov.arbitrage.app.domain.models.exchange.fundingFeeOrNull
import dev.poliakov.arbitrage.app.domain.models.exchange.fundingTimeRateOrNull
import dev.poliakov.arbitrage.app.domain.models.userPreferences.PinnedExchangePair
import dev.poliakov.arbitrage.app.domain.useCases.FetchRepetitiveTokenUseCase
import dev.poliakov.arbitrage.app.domain.useCases.GetHistorySpreadsUseCase
import dev.poliakov.arbitrage.app.domain.useCases.GetRealtimeSpreadsFlowUseCase
import dev.poliakov.arbitrage.app.domain.useCases.GetSingleExchangePairFlowUseCase
import dev.poliakov.arbitrage.app.domain.useCases.fundingHistory.FetchFundingHistoryUseCase
import dev.poliakov.arbitrage.app.domain.useCases.remoteConfig.IsDemoEnabledUseCase
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models.ChartData
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models.ComparableEntry
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models.ExchangePairUiState
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models.ExchangeUiState
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models.PinnedUiState
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models.PositionTypeUiState
import dev.poliakov.arbitrage.app.ui.screens.exchangePairScreen.models.SpreadsUiState
import dev.poliakov.arbitrage.app.ui.utils.ColoredUiState
import dev.poliakov.arbitrage.app.ui.utils.LoadableScreenState
import dev.poliakov.arbitrage.app.ui.utils.UiState
import dev.poliakov.arbitrage.extensions.getCurrentTimestamp
import dev.poliakov.arbitrage.extensions.roundTo
import dev.poliakov.arbitrage.utils.combineLatest
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

class ExchangePairViewModel(
    private val getSingleExchangePairFlowUseCase: GetSingleExchangePairFlowUseCase,
    private val getRealtimeSpreadsFlowUseCase: GetRealtimeSpreadsFlowUseCase,
    private val geyGetHistorySpreadsUseCase: GetHistorySpreadsUseCase,
    private val cacheRepository: CacheRepository,
    private val fetchRepetitiveTokenUseCase: FetchRepetitiveTokenUseCase,
    private val isDemoEnabledUseCase: IsDemoEnabledUseCase,
    private val fetchFundingHistoryUseCase: FetchFundingHistoryUseCase,
    private val pinnedExchangePairsRepository: PinnedExchangePairsRepository
) : ViewModel() {

    private val tag = "ExchangePairViewModel"

    private var collectorJob: Job? = null
    private var isPositionSwitched = false
    private val isDemoActivated = isDemoEnabledUseCase.invoke().getOrNull() ?: false

    private val _selectedInterval = MutableStateFlow(Interval.ONE_MINUTE)
    val selectedInterval: StateFlow<Interval> = _selectedInterval.asStateFlow()

    private var currentToken: String? = null
    private var currentExchangeOne: ExchangeName? = null
    private var currentPositionTypeOne: PositionType? = null
    private var currentExchangeTwo: ExchangeName? = null
    private var currentPositionTypeTwo: PositionType? = null

    val exchangePairExtendedScreenState: MutableStateFlow<LoadableScreenState<ExchangePairUiState>> =
        MutableStateFlow(
            LoadableScreenState(
                data = null,
                isLoading = true,
                toast = null
            )
        )

    val spreadsScreenState: MutableStateFlow<LoadableScreenState<SpreadsUiState>> =
        MutableStateFlow(
            LoadableScreenState(
                data = null,
                isLoading = true,
                toast = null
            )
        )

    val historySpreadsScreenState: MutableStateFlow<LoadableScreenState<ChartData>> =
        MutableStateFlow(
            LoadableScreenState(
                data = null,
                isLoading = true,
                toast = null
            )
        )

    val historyFundingScreenState: MutableStateFlow<LoadableScreenState<ChartData>> =
        MutableStateFlow(
            LoadableScreenState(
                data = null,
                isLoading = true,
                toast = null
            )
        )

    fun loadExchangePair(
        token: String,
        exchangeNameOne: String,
        positionTypeOne: String,
        exchangeNameTwo: String,
        positionTypeTwo: String
    ) {
        collectorJob?.cancel()
        collectorJob = viewModelScope.launch {
            val internalExchangeNameOne = ExchangeName.valueOf(exchangeNameOne)
            val internalExchangeNameTwo = ExchangeName.valueOf(exchangeNameTwo)
            val internalPositionTypeOne = PositionType.valueOf(positionTypeOne)
            val internalPositionTypeTwo = PositionType.valueOf(positionTypeTwo)

            // Store current parameters for interval switching
            currentToken = token
            currentExchangeOne = internalExchangeNameOne
            currentPositionTypeOne = internalPositionTypeOne
            currentExchangeTwo = internalExchangeNameTwo
            currentPositionTypeTwo = internalPositionTypeTwo

            launch {
                fetchRepetitiveTokenUseCase(
                    token,
                    internalExchangeNameOne,
                    250,
                    1000,
                    tradeVolumeFetchRate = 60_000,
                    15000
                )
            }
            launch {
                fetchRepetitiveTokenUseCase(
                    token,
                    internalExchangeNameTwo,
                    250,
                    fundingTimeRateFetchRate = 1_000,
                    tradeVolumeFetchRate = 60_000,
                    15000
                )
            }
            launch {
                fetchFundingHistoryUseCase(
                    token,
                    listOf(internalExchangeNameOne, internalExchangeNameTwo)
                )
            }

            launch {
                getSingleExchangePairFlowUseCase(
                    token,
                    internalExchangeNameOne,
                    internalPositionTypeOne,
                    internalExchangeNameTwo,
                    internalPositionTypeTwo
                ).collectLatest { result ->
                    exchangePairExtendedScreenState.value = mapToScreenState(result)
                }
            }

            launch {
                getRealtimeSpreadsFlowUseCase(
                    token = token,
                    exchangeOne = internalExchangeNameOne,
                    positionTypeOne = internalPositionTypeOne,
                    exchangeTwo = internalExchangeNameTwo,
                    positionTypeTwo = internalPositionTypeTwo
                ).collectLatest { spreadsResult ->
                    spreadsScreenState.value = mapRealtimeSpreadsToScreenState(spreadsResult)
                }
            }

            launch {
                while (isActive) {
                    loadHistorySpreads(
                        token = token,
                        exchangeOne = internalExchangeNameOne,
                        positionTypeOne = internalPositionTypeOne,
                        exchangeTwo = internalExchangeNameTwo,
                        positionTypeTwo = internalPositionTypeTwo,
                        interval = _selectedInterval.value
                    )
                    delay(60_000)
                }
            }

            launch {
                val fundingHistoryFlowOne = cacheRepository.getFundingHistoryFlow(
                    token = token,
                    exchangeName = internalExchangeNameOne
                )

                val fundingHistoryFlowTwo = cacheRepository.getFundingHistoryFlow(
                    token = token,
                    exchangeName = internalExchangeNameTwo
                )


                combineLatest(
                    fundingHistoryFlowOne,
                    fundingHistoryFlowTwo
                ) { history1, history2 ->
                    mapFundingHistoryToChartData(
                        history1 = history1,
                        history2 = history2,
                        positionTypeOne = internalPositionTypeOne,
                        positionTypeTwo = internalPositionTypeTwo
                    )
                }
                    .collectLatest { chartData ->
                        historyFundingScreenState.value = LoadableScreenState(
                            data = chartData,
                            isLoading = false,
                            toast = null
                        )
                    }
            }

        }
    }

    fun onSwitchPositionClicked(
        token: String,
        exchangeNameOne: String,
        positionTypeOne: String,
        exchangeNameTwo: String,
        positionTypeTwo: String
    ) {
        isPositionSwitched = !isPositionSwitched
        if (isPositionSwitched) {
            loadExchangePair(
                token,
                exchangeNameTwo,
                positionTypeOne,
                exchangeNameOne,
                positionTypeTwo
            )
        } else {
            loadExchangePair(
                token,
                exchangeNameOne,
                positionTypeOne,
                exchangeNameTwo,
                positionTypeTwo
            )
        }
    }

    fun onPinClicked(
        token: String,
        exchangeNameOne: String,
        positionTypeOne: String,
        exchangeNameTwo: String,
        positionTypeTwo: String
    ) {
        viewModelScope.launch {
            val pinnedState = exchangePairExtendedScreenState.value.data?.pinnedUiState
            if (pinnedState != null) {
                if (pinnedState.isPinned) {
                    exchangePairExtendedScreenState.value.copy(
                        data = exchangePairExtendedScreenState.value.data?.copy(
                            pinnedUiState = pinnedState.copy(
                                isPinned = false
                            )
                        )
                    )

                    pinnedExchangePairsRepository.removePinnedExchangePair(
                        pinnedState.pinId!!
                    )
                } else {
                    exchangePairExtendedScreenState.value.copy(
                        data = exchangePairExtendedScreenState.value.data?.copy(
                            pinnedUiState = pinnedState.copy(
                                isPinned = true
                            )
                        )
                    )

                    if (isPositionSwitched) {
                        pinnedExchangePairsRepository.addPinnedExchangePair(
                            token = token,
                            exchangeName1 = ExchangeName.valueOf(exchangeNameTwo),
                            exchangeName2 = ExchangeName.valueOf(exchangeNameOne),
                            positionTypeExchange1 = PositionType.valueOf(positionTypeOne),
                            positionTypeExchange2 = PositionType.valueOf(positionTypeTwo)
                        )
                    } else {
                        pinnedExchangePairsRepository.addPinnedExchangePair(
                            token = token,
                            exchangeName1 = ExchangeName.valueOf(exchangeNameOne),
                            exchangeName2 = ExchangeName.valueOf(exchangeNameTwo),
                            positionTypeExchange1 = PositionType.valueOf(positionTypeOne),
                            positionTypeExchange2 = PositionType.valueOf(positionTypeTwo)
                        )
                    }
                }
            }
        }
    }


    fun onSpreadTabSelected(tabIndex: Int) {
        exchangePairExtendedScreenState.value = exchangePairExtendedScreenState.value.copy(
            data = exchangePairExtendedScreenState.value.data?.copy(selectedTabIndex = tabIndex)
        )
    }

    fun onIntervalSelected(interval: Interval) {
        _selectedInterval.value = interval
        // Reload history spreads with new interval
        viewModelScope.launch {
            val token = currentToken
            val exchangeOne = currentExchangeOne
            val positionTypeOne = currentPositionTypeOne
            val exchangeTwo = currentExchangeTwo
            val positionTypeTwo = currentPositionTypeTwo

            if (token != null && exchangeOne != null && positionTypeOne != null &&
                exchangeTwo != null && positionTypeTwo != null
            ) {
                loadHistorySpreads(
                    token = token,
                    exchangeOne = exchangeOne,
                    positionTypeOne = positionTypeOne,
                    exchangeTwo = exchangeTwo,
                    positionTypeTwo = positionTypeTwo,
                    interval = interval
                )
            }
        }
    }

    fun loadMoreCandles() {
        viewModelScope.launch {
            val token = currentToken
            val exchangeOne = currentExchangeOne
            val positionTypeOne = currentPositionTypeOne
            val exchangeTwo = currentExchangeTwo
            val positionTypeTwo = currentPositionTypeTwo
            val interval = _selectedInterval.value

            if (token != null && exchangeOne != null && positionTypeOne != null &&
                exchangeTwo != null && positionTypeTwo != null
            ) {

                // Get current chart data to find the earliest time
                val currentChartData = historySpreadsScreenState.value.data
                val currentEarliestTime = currentChartData?.let { chartData ->
                    // Find earliest time from green and red entries
                    // x is in minutes, so convert back to timestamp
                    val greenEarliest = chartData.green.minByOrNull { entry -> entry.x }?.let {
                        (it.x * 60_000f + chartData.timeStart).toLong()
                    }
                    val redEarliest = chartData.red.minByOrNull { entry -> entry.x }?.let {
                        (it.x * 60_000f + chartData.timeStart).toLong()
                    }
                    listOfNotNull(greenEarliest, redEarliest).minOrNull() ?: getCurrentTimestamp()
                } ?: getCurrentTimestamp()

                // Calculate new time range: from (currentEarliestTime - 1000 intervals) to current time
                val newEndTime = getCurrentTimestamp()
                val newStartTime = currentEarliestTime - (1000 * interval.timeMillis)

                // Load extended range using invokeWithTimeRange
                var attempt = 0
                suspend fun loadAndSetHistorySpreads(): DataResult<SpreadPair?> {
                    val result = geyGetHistorySpreadsUseCase.invokeWithTimeRange(
                        token = token,
                        exchangeOne = exchangeOne,
                        positionTypeOne = positionTypeOne,
                        exchangeTwo = exchangeTwo,
                        positionTypeTwo = positionTypeTwo,
                        startTime = newStartTime,
                        endTime = newEndTime,
                        interval = interval
                    )

                    if (result is DataResult.Error && attempt <= 2) {
                        attempt += 1
                        return loadAndSetHistorySpreads()
                    } else {
                        return result
                    }
                }

                historySpreadsScreenState.value = mapHistorySpreadsToScreenState(
                    loadAndSetHistorySpreads()
                )
            }
        }
    }

    private suspend fun loadHistorySpreads(
        token: String,
        exchangeOne: ExchangeName,
        positionTypeOne: PositionType,
        exchangeTwo: ExchangeName,
        positionTypeTwo: PositionType,
        interval: Interval
    ) {
        var attempt = 0
        suspend fun loadAndSetHistorySpreads(): DataResult<SpreadPair?> {
            val result = geyGetHistorySpreadsUseCase(
                token = token,
                exchangeOne = exchangeOne,
                positionTypeOne = positionTypeOne,
                exchangeTwo = exchangeTwo,
                positionTypeTwo = positionTypeTwo,
                candleCount = 1000,
                interval = interval
            )

            if (result is DataResult.Error && attempt <= 2) {
                attempt += 1
                return loadAndSetHistorySpreads()
            } else {
                return result
            }
        }

        historySpreadsScreenState.value = mapHistorySpreadsToScreenState(
            loadAndSetHistorySpreads()
        )
    }

    private suspend fun mapToScreenState(
        result: SingleExchangePairSnapshot
    ): LoadableScreenState<ExchangePairUiState> {

        // Demo flag - same as in other screens
        if (!isDemoActivated) {
            return LoadableScreenState(
                data = null,
                isLoading = false,
                toast = "Update to latest version"
            )
        }

        // Get pins once to avoid calling first() in each mapping
        val pinnedExchangePairs: List<PinnedExchangePair> =
            pinnedExchangePairsRepository.flow.first()

        // ===== Local mapping helpers =====

        fun getPinnedUiState(exchangePair: ExchangePair): PinnedUiState {
            if (pinnedExchangePairs.isEmpty()) {
                return PinnedUiState(pinId = null, isPinned = false)
            }

            val pinned = pinnedExchangePairs.find { pinned ->
                exchangePair.tokenName == pinned.token &&
                        exchangePair.exchangeOne.exchangeName == pinned.exchangeName1 &&
                        exchangePair.exchangeTwo.exchangeName == pinned.exchangeName2 &&
                        exchangePair.exchangeOnePositionType == pinned.positionTypeExchange1 &&
                        exchangePair.exchangeTwoPositionType == pinned.positionTypeExchange2
            }

            return if (pinned != null) {
                PinnedUiState(pinId = pinned.id, isPinned = true)
            } else {
                PinnedUiState(pinId = null, isPinned = false)
            }
        }

        fun mapToPositionTypeUiState(positionType: PositionType): PositionTypeUiState {
            val iconShort = Icons.Default.KeyboardArrowDown
            val iconLong = Icons.Default.KeyboardArrowUp
            val colorShort = Color.Red
            val colorLong = Color.Green

            return PositionTypeUiState(
                positionType = positionType,
                imageVector = when (positionType) {
                    PositionType.Long -> iconLong
                    PositionType.Short -> iconShort
                },
                imageVectorTint = when (positionType) {
                    PositionType.Long -> colorLong
                    PositionType.Short -> colorShort
                }
            )
        }

        fun getSpreadColor(value: Float, range: ClosedFloatingPointRange<Float>): Color {
            val clamped = value.coerceIn(range)
            val normalized = (clamped - range.start) / (range.endInclusive - range.start)
            val green = normalized
            val red = 1.0f - normalized
            return Color(red, green, 0f)
        }

        fun convertSpread(
            value: Float,
            status: Byte,
            error: Throwable?,
            range: ClosedFloatingPointRange<Float>
        ): ColoredUiState<String> {
            val spread = value.takeUnless { it.isNaN() }
            return when (status) {
                LoadStatus.ERROR -> ColoredUiState.Error(
                    message = error?.message ?: "Unknown error"
                )

                LoadStatus.LOADING -> {
                    if (spread == null) {
                        ColoredUiState.Loading(
                            data = "",
                            color = Color.Unspecified
                        )
                    } else {
                        val valuePercent = spread.times(100).roundTo(2)
                        ColoredUiState.Loading(
                            data = "$valuePercent%",
                            color = getSpreadColor(valuePercent, range)
                        )
                    }
                }

                else -> {
                    if (spread == null) {
                        ColoredUiState.Success(
                            data = "",
                            color = Color.Unspecified
                        )
                    } else {
                        val valuePercent = spread.times(100).roundTo(2)
                        ColoredUiState.Success(
                            data = "$valuePercent%",
                            color = getSpreadColor(valuePercent, range)
                        )
                    }
                }
            }
        }

        fun formatVolume(value: Double): String {
            return when {
                value >= 1_000_000_000 -> "${(value / 1_000_000_000.0).roundTo(1)}B$"
                value >= 1_000_000 -> "${(value / 1_000_000.0).roundTo(1)}M$"
                value >= 1_000 -> "${(value / 1_000.0).roundTo(0)}K$"
                else -> value.roundTo(0).toString().plus("$")
            }
        }

        fun getVolumeColor(value: Double): Color {
            return when {
                value >= 1_000_000 -> Color.Green
                value >= 500_000 -> Color.Yellow
                else -> Color.Red
            }
        }

        fun processLimitResult(value: Double, status: Byte, error: Throwable?): UiState<String> {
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

        fun mapExchangeToUi(exchange: Exchange, positionType: PositionType): ExchangeUiState {
            val amount24hColored: ColoredUiState<String> = when (exchange.amountTrade24Status) {
                LoadStatus.ERROR -> ColoredUiState.Error(
                    message = exchange.amountTrade24Error?.message ?: "Unknown error"
                )

                LoadStatus.LOADING -> {
                    val value = exchange.amountTrade24OrNull()
                    if (value == null) {
                        ColoredUiState.Loading("", Color.Unspecified)
                    } else {
                        ColoredUiState.Loading(
                            data = formatVolume(value),
                            color = getVolumeColor(value)
                        )
                    }
                }

                else -> {
                    val value = exchange.amountTrade24OrNull()
                    if (value == null) {
                        ColoredUiState.Success("", Color.Unspecified)
                    } else {
                        ColoredUiState.Success(
                            data = formatVolume(value),
                            color = getVolumeColor(value)
                        )
                    }
                }
            }

            val fundingFeeStr: String = when (exchange.fundingFeeStatus) {
                LoadStatus.ERROR -> ""
                else -> {
                    exchange.fundingFeeOrNull()
                        ?.times(100)
                        ?.roundTo(2)
                        ?.toString()
                        ?.plus("%")
                        ?: ""
                }
            }

            fun getFormattedTime(clock: Long): String {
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

            val fundingTimeRateUi: UiState<String> = when (exchange.fundingTimeRateStatus) {
                LoadStatus.SUCCESS -> UiState.Success(
                    "${
                        exchange.fundingTimeRateOrNull()?.div(
                            3600000
                        )
                    }h"
                )

                LoadStatus.ERROR -> UiState.Error(
                    exchange.fundingTimeRateError?.message ?: "Unknown error"
                )

                else -> {
                    val data = exchange.fundingTimeRateOrNull()
                    if (data == null) {
                        UiState.Loading("")
                    } else {
                        UiState.Loading("${data.div(3600000)}h")
                    }
                }
            }

            val fundingClockUi: UiState<String> = when (exchange.fundingClockStatus) {
                LoadStatus.SUCCESS -> {
                    val time = exchange.fundingClockOrNull()
                    if (time == null) {
                        UiState.Success("")
                    } else {
                        UiState.Success(getFormattedTime(time))
                    }
                }

                LoadStatus.ERROR -> UiState.Error(
                    exchange.fundingClockError?.message ?: "Unknown error"
                )

                else -> {
                    val time = exchange.fundingClockOrNull()
                    if (time == null) {
                        UiState.Loading("")
                    } else {
                        UiState.Loading(getFormattedTime(time))
                    }
                }
            }

            val limitUi: UiState<String> = when (positionType) {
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
            }

            return ExchangeUiState(
                exchangeName = exchange.exchangeName.name,
                positionTypeUiState = mapToPositionTypeUiState(positionType),
                amount24h = amount24hColored,
                fundingFee = fundingFeeStr,
                fundingTimeRate = fundingTimeRateUi,
                fundingClock = fundingClockUi,
                limit = limitUi
            )
        }

        fun mapExchangePairToUi(exchangePair: ExchangePair): ExchangePairUiState {
            val nextFundingFeeSpread = convertSpread(
                value = exchangePair.fundingFeeSpread,
                status = exchangePair.fundingFeeSpreadStatus,
                error = exchangePair.fundingFeeSpreadError,
                range = -0.3f..0.3f
            )
            val predictedFundingFee8h = convertSpread(
                value = exchangePair.predictedFundingFee8h,
                status = exchangePair.predictedFundingFee8hStatus,
                error = exchangePair.predictedFundingFee8hError,
                range = -0.3f..0.3f
            )

            return ExchangePairUiState(
                selectedTabIndex = exchangePairExtendedScreenState.value.data?.selectedTabIndex
                    ?: 0,
                token = exchangePair.tokenName,
                pinnedUiState = getPinnedUiState(exchangePair),
                isAlarmSet = false, // placeholder for now
                exchangeUiState1 = mapExchangeToUi(
                    exchange = exchangePair.exchangeOne,
                    positionType = exchangePair.exchangeOnePositionType
                ),
                exchangeUiState2 = mapExchangeToUi(
                    exchange = exchangePair.exchangeTwo,
                    positionType = exchangePair.exchangeTwoPositionType
                ),
                nextFundingFeeSpread = nextFundingFeeSpread,
                predictedFundingFee8h = predictedFundingFee8h
            )
        }

        return when (result.status) {
            LoadStatus.ERROR -> {
                LoadableScreenState(
                    data = null,
                    isLoading = true,
                    toast = result.error?.message ?: "Unknown error"
                )
            }

            LoadStatus.LOADING -> {
                val uiData = result.pair?.let { mapExchangePairToUi(it) }
                LoadableScreenState(
                    data = uiData,
                    isLoading = true,
                    toast = null
                )
            }

            else -> {
                val uiData = result.pair?.let { mapExchangePairToUi(it) }
                LoadableScreenState(
                    data = uiData,
                    isLoading = false,
                    toast = null
                )
            }
        }
    }

    private fun mapRealtimeSpreadsToScreenState(
        result: RealtimeSpreadSnapshot
    ): LoadableScreenState<SpreadsUiState> {

        if (!isDemoActivated) {
            return LoadableScreenState(
                data = null,
                isLoading = false,
                toast = "Update to latest version"
            )
        }

        fun getColor(value: Float, range: ClosedFloatingPointRange<Float>): Color {
            val clamped = value.coerceIn(range.start, range.endInclusive)
            val normalized = (clamped - range.start) / (range.endInclusive - range.start)
            val green = normalized
            val red = 1.0f - normalized
            return Color(red, green, 0f)
        }

        fun toColoredSpread(
            value: Float?,
            range: ClosedFloatingPointRange<Float>,
            isLoading: Boolean
        ): ColoredUiState<String> {
            val text: String
            val color: Color

            if (value == null) {
                text = ""
                color = Color.Unspecified
            } else {
                val percent = value.times(100f).roundTo(2)
                text = "$percent%"
                color = getColor(percent, range)
            }

            return if (isLoading) {
                ColoredUiState.Loading(text, color)
            } else {
                ColoredUiState.Success(text, color)
            }
        }

        fun toRealtimeChartData(pair: RealtimeSpreadPair): ChartData {
            val openList = pair.openSpread
            val closeList = pair.closeSpread

            val startTime = listOfNotNull(
                openList.firstOrNull()?.timestamp,
                closeList.firstOrNull()?.timestamp
            ).minOrNull() ?: 0L

            val greenEntries = openList.map { spread ->
                ComparableEntry(
                    (spread.timestamp - startTime) / 1000f, // seconds
                    spread.value.times(100f)                 // percentages
                )
            }

            val redEntries = closeList.map { spread ->
                ComparableEntry(
                    (spread.timestamp - startTime) / 1000f,
                    spread.value.times(100f)
                )
            }

            return ChartData(
                timeStart = startTime,
                green = greenEntries,
                red = redEntries
            )
        }

        fun formatPriceOrEmpty(value: Double): String {
            // 0.0 is considered 'no data' → empty
            return if (value == 0.0) {
                ""
            } else {
                value.roundTo(6).toString()
            }
        }

        fun mapPriceResultToUi(value: Double, status: Byte, error: Throwable?): UiState<String> {
            val price = if (value.isNaN()) 0.0 else value
            return when (status) {
                LoadStatus.ERROR -> UiState.Error(error?.message ?: "Unknown error")
                LoadStatus.SUCCESS -> UiState.Success(formatPriceOrEmpty(price))
                else -> UiState.Loading(formatPriceOrEmpty(price))
            }
        }

        fun mapPairToUi(pair: RealtimeSpreadPair, isLoading: Boolean): SpreadsUiState {
            val lastOpen = pair.openSpread.maxByOrNull { it.timestamp }?.value
            val lastClose = pair.closeSpread.maxByOrNull { it.timestamp }?.value

            val openSpreadUi = toColoredSpread(
                value = lastOpen,
                range = -1.0f..1.0f,
                isLoading = isLoading
            )
            val closeSpreadUi = toColoredSpread(
                value = lastClose,
                range = -1.0f..1.0f,
                isLoading = isLoading
            )

            val realtimeChartData = toRealtimeChartData(pair)

            val shortAskUi =
                mapPriceResultToUi(pair.shortAsk, pair.shortAskStatus, pair.shortAskError)
            val shortBidUi =
                mapPriceResultToUi(pair.shortBid, pair.shortBidStatus, pair.shortBidError)
            val longAskUi = mapPriceResultToUi(pair.longAsk, pair.longAskStatus, pair.longAskError)
            val longBidUi = mapPriceResultToUi(pair.longBid, pair.longBidStatus, pair.longBidError)

            return SpreadsUiState(
                openSpread = openSpreadUi,
                closeSpread = closeSpreadUi,
                realtimeSpreadChartData = realtimeChartData,
                shortAsk = shortAskUi,
                shortBid = shortBidUi,
                longAsk = longAskUi,
                longBid = longBidUi
            )
        }

        return when (result.status) {
            LoadStatus.ERROR -> {
                LoadableScreenState(
                    data = null,
                    isLoading = true,
                    toast = result.error?.message ?: "Unknown error"
                )
            }

            LoadStatus.LOADING -> {
                val uiData = result.pair?.let { mapPairToUi(it, isLoading = true) }
                LoadableScreenState(
                    data = uiData,
                    isLoading = true,
                    toast = null
                )
            }

            else -> {
                val uiData = result.pair?.let { mapPairToUi(it, isLoading = false) }
                LoadableScreenState(
                    data = uiData,
                    isLoading = false,
                    toast = null
                )
            }
        }
    }


    private fun mapHistorySpreadsToScreenState(
        result: DataResult<SpreadPair?>
    ): LoadableScreenState<ChartData> {

        if (!isDemoActivated) {
            return LoadableScreenState(
                data = null,
                isLoading = false,
                toast = "Update to latest version"
            )
        }

        fun mapPairToChartData(pair: SpreadPair): ChartData {
            val openList = pair.openSpread
            val closeList = pair.closeSpread

            val startTime = listOfNotNull(
                openList.firstOrNull()?.timestamp,
                closeList.firstOrNull()?.timestamp
            ).minOrNull() ?: 0L

            val greenEntries = openList.map { spread ->
                ComparableEntry(
                    (spread.timestamp - startTime) / 60_000f, // minutes
                    spread.value.times(100f)                  // percentages
                )
            }

            val redEntries = closeList.map { spread ->
                ComparableEntry(
                    (spread.timestamp - startTime) / 60_000f,
                    spread.value.times(100f)
                )
            }

            return ChartData(
                timeStart = startTime,
                green = greenEntries,
                red = redEntries
            )
        }

        return when (result) {
            is DataResult.Error -> {
                LoadableScreenState(
                    data = null,
                    isLoading = true,
                    toast = result.extractException().message ?: "Unknown error"
                )
            }

            is DataResult.Loading -> {
                val chartData = result.data?.let { mapPairToChartData(it) }
                LoadableScreenState(
                    data = chartData,
                    isLoading = true,
                    toast = null
                )
            }

            is DataResult.Success -> {
                val chartData = result.data?.let { mapPairToChartData(it) }
                LoadableScreenState(
                    data = chartData,
                    isLoading = false,
                    toast = null
                )
            }
        }
    }

    private fun mapFundingHistoryToChartData(
        history1: FundingHistory?,
        history2: FundingHistory?,
        positionTypeOne: PositionType,
        positionTypeTwo: PositionType
    ): ChartData {

        // FundingHistory.list comes back sorted newest-first (DB query is ORDER BY settleTime DESC,
        // used elsewhere to break early on old entries). MPAndroidChart needs entries ascending by X,
        // so re-sort here rather than relying on the caller's order.
        val list1 = (history1?.list ?: emptyList()).sortedBy { it.settleTime }
        val list2 = (history2?.list ?: emptyList()).sortedBy { it.settleTime }

        val startTime = listOfNotNull(
            list1.firstOrNull()?.settleTime,
            list2.firstOrNull()?.settleTime
        ).minOrNull() ?: 0L

        // Rules:
        // Short → red
        // Long → green

        val greenSource = when {
            positionTypeOne == PositionType.Long -> list1
            positionTypeTwo == PositionType.Long -> list2
            else -> emptyList() // both Short - but this is your domain case
        }

        val redSource = when {
            positionTypeOne == PositionType.Short -> list1
            positionTypeTwo == PositionType.Short -> list2
            else -> emptyList() // both Long
        }

        val greenEntries = greenSource.map { f ->
            ComparableEntry(
                (f.settleTime - startTime) / 60_000f,
                f.rate.times(100f).roundTo(2)
            )
        }

        val redEntries = redSource.map { f ->
            ComparableEntry(
                (f.settleTime - startTime) / 60_000f,
                f.rate.times(100f).roundTo(2)
            )
        }

        return ChartData(
            timeStart = startTime,
            green = greenEntries,
            red = redEntries
        )
    }

}