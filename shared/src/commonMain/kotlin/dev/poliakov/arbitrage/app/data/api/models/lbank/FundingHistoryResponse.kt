package dev.poliakov.arbitrage.app.data.api.models.lbank

import dev.poliakov.arbitrage.app.data.api.models.FloatAsString
import kotlinx.serialization.Serializable

@Serializable
data class FundingHistoryResponse(
    val dataWrapper: DataWrapper,
    val msg: String,
    val status: Int
) {

    @Serializable
    data class DataWrapper(
        val totalPages: Int,
        val hasNext: Boolean,
        val page: PageInfo,
        val totalCount: Int,
        val resultList: List<FundingEntry>
    )

    @Serializable
    data class PageInfo(
        val pageNo: Int,
        val pageSize: Int
    )

    @Serializable
    data class FundingEntry(
        val fundingIntervalHours: Int,
        val fundingTime: Long,
        @Serializable(with = FloatAsString::class)
        val fundingRate: Float
    )
}
