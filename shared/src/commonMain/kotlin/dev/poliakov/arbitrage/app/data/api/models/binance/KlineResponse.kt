package dev.poliakov.arbitrage.app.data.api.models.binance

import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

data class KlineResponse(
    val openTime: Long,
    val open: Double
) {

    object KlineResponseListSerializer : KSerializer<List<KlineResponse>> {

        private val elementSerializer = ListSerializer(JsonArray.serializer())

        override val descriptor: SerialDescriptor = elementSerializer.descriptor

        override fun deserialize(decoder: Decoder): List<KlineResponse> {
            val jsonArray = (decoder as JsonDecoder).decodeJsonElement().jsonArray
            return jsonArray.map { arr ->
                val a = arr.jsonArray
                KlineResponse(
                    openTime = a[0].jsonPrimitive.long,
                    open = a[1].jsonPrimitive.content.toDouble()
                )
            }
        }

        override fun serialize(encoder: Encoder, value: List<KlineResponse>) {
            val jsonArray = JsonArray(value.map {
                JsonArray(
                    listOf(
                        JsonPrimitive(it.openTime),
                        JsonPrimitive(it.open.toString())
                    )
                )
            })
            (encoder as JsonEncoder).encodeJsonElement(jsonArray)
        }
    }
}
