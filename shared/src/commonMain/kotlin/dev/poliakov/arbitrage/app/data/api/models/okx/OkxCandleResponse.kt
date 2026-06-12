package dev.poliakov.arbitrage.app.data.api.models.okx

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable(with = OkxCandleResponse.Serializer::class)
data class OkxCandleResponse(
    val ts: Long,
    val open: String
) {
    object Serializer : KSerializer<OkxCandleResponse> {
        private val delegate = ListSerializer(String.serializer())

        override val descriptor = delegate.descriptor

        override fun deserialize(decoder: Decoder): OkxCandleResponse {
            val row = delegate.deserialize(decoder)
            return OkxCandleResponse(
                ts = row[0].toLong(),
                open = row[1]
            )
        }

        override fun serialize(encoder: Encoder, value: OkxCandleResponse) {
            delegate.serialize(encoder, listOf(value.ts.toString(), value.open))
        }
    }
}
