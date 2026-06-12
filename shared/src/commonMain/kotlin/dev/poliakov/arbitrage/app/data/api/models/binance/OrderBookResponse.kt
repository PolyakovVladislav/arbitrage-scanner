package dev.poliakov.arbitrage.app.data.api.models.binance

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable
data class OrderBookResponse(
    val lastUpdateId: Long,
    @SerialName("E")
    val eventTime: Long,
    @SerialName("T")
    val transactionTime: Long,
    @Serializable(with = OrderBookEntryListSerializer::class)
    val bids: List<OrderBookEntry>,
    @Serializable(with = OrderBookEntryListSerializer::class)
    val asks: List<OrderBookEntry>
) {
    data class OrderBookEntry(
        val price: Double,
        val quantity: Double
    )

    object OrderBookEntryListSerializer : KSerializer<List<OrderBookEntry>> {

        private val delegate = ListSerializer(ListSerializer(String.serializer()))

        override val descriptor: SerialDescriptor = delegate.descriptor

        override fun deserialize(decoder: Decoder): List<OrderBookEntry> =
            delegate.deserialize(decoder).map { level ->
                OrderBookEntry(
                    price = level[0].toDouble(),
                    quantity = level[1].toDouble()
                )
            }

        override fun serialize(encoder: Encoder, value: List<OrderBookEntry>) {
            delegate.serialize(
                encoder,
                value.map { listOf(it.price.toString(), it.quantity.toString()) }
            )
        }
    }
}
