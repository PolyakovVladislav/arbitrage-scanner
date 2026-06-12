package dev.poliakov.arbitrage.app.domain.models.exchange.orderBook

class OrderBook(
    bids: List<Order>,
    asks: List<Order>
) {
    val bids: List<Order> = bids.sortedByDescending { it.price }
    val asks: List<Order> = asks.sortedBy { it.price }

    val topBid: Order = this.bids.first()
    val topAsk: Order = this.asks.first()
}