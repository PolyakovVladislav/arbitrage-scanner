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
data class DepthUpdateResponse(
    // Event time (in milliseconds)
    @SerialName("E")
    val eventTime: Long,

    // Bid levels (price/quantity pairs)
    @SerialName("b")
    @Serializable(with = OrderEntryListSerializer::class)
    val bids: List<OrderEntry>,

    // Ask levels (price/quantity pairs)
    @SerialName("a")
    @Serializable(with = OrderEntryListSerializer::class)
    val asks: List<OrderEntry>
) {
    data class OrderEntry(
        val price: Double,
        val quantity: Double
    )

    object OrderEntryListSerializer : KSerializer<List<OrderEntry>> {

        private val delegate = ListSerializer(ListSerializer(String.serializer()))

        override val descriptor: SerialDescriptor = delegate.descriptor

        override fun deserialize(decoder: Decoder): List<OrderEntry> =
            delegate.deserialize(decoder).map { level ->
                OrderEntry(
                    price = level[0].toDouble(),
                    quantity = level[1].toDouble()
                )
            }

        override fun serialize(encoder: Encoder, value: List<OrderEntry>) {
            delegate.serialize(
                encoder,
                value.map { listOf(it.price.toString(), it.quantity.toString()) }
            )
        }
    }
}
