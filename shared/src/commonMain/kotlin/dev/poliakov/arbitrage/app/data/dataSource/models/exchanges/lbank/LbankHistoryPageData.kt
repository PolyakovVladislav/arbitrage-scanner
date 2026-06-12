package dev.poliakov.arbitrage.app.data.dataSource.models.exchanges.lbank

import dev.poliakov.arbitrage.app.domain.models.exchange.funding.FundingHistory

data class LbankHistoryPageData(
    val pageSize: Int,
    val totalCount: Int,
    val totalPage: Int,
    val currentPage: Int,
    val list: List<FundingHistory.Funding>
)
