package dev.poliakov.arbitrage.app.data.api.models.mexc

import kotlinx.serialization.Serializable

@Serializable
data class MexcFundingHistoryResponse(
    val success: Boolean,
    val data: FundingHistoryData? = null
) {

    @Serializable
    data class FundingHistoryData(
        val pageSize: Int,
        val totalCount: Int,
        val totalPage: Int,
        val currentPage: Int,
        val resultList: List<FundingItem>
    )

    @Serializable
    data class FundingItem(
        val fundingRate: Float,
        val settleTime: Long,
        val collectCycle: Int
    )
}
