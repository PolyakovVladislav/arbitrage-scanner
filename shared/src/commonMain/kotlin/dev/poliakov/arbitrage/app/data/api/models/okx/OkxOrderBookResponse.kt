package dev.poliakov.arbitrage.app.data.api.models.okx

import dev.poliakov.arbitrage.app.data.api.models.NullableLongAsString
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable
data class OkxOrderBookResponse(
    val asks: List<OkxOrderBookEntry> = emptyList(),
    val bids: List<OkxOrderBookEntry> = emptyList(),
    @Serializable(with = NullableLongAsString::class)
    val ts: Long? = null
) {
    @Serializable(with = OkxOrderBookEntry.Serializer::class)
    data class OkxOrderBookEntry(
        val price: Double,
        val size: Double
    ) {
        object Serializer : KSerializer<OkxOrderBookEntry> {
            private val delegate = ListSerializer(String.serializer())

            override val descriptor = delegate.descriptor

            override fun deserialize(decoder: Decoder): OkxOrderBookEntry {
                val level = delegate.deserialize(decoder)
                return OkxOrderBookEntry(
                    price = level[0].toDouble(),
                    size = level[1].toDouble()
                )
            }

            override fun serialize(encoder: Encoder, value: OkxOrderBookEntry) {
                delegate.serialize(
                    encoder,
                    listOf(value.price.toString(), value.size.toString())
                )
            }
        }
    }
}
