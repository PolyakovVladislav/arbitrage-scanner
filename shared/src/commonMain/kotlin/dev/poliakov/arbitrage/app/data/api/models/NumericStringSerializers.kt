package dev.poliakov.arbitrage.app.data.api.models

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.nullable
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

object DoubleAsString : KSerializer<Double> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("dev.poliakov.DoubleAsString", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): Double = decoder.decodeString().toDouble()

    override fun serialize(encoder: Encoder, value: Double) = encoder.encodeString(value.toString())
}

object FloatAsString : KSerializer<Float> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("dev.poliakov.FloatAsString", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): Float = decoder.decodeString().toFloat()

    override fun serialize(encoder: Encoder, value: Float) = encoder.encodeString(value.toString())
}

object LongAsString : KSerializer<Long> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("dev.poliakov.LongAsString", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): Long = decoder.decodeString().toLong()

    override fun serialize(encoder: Encoder, value: Long) = encoder.encodeString(value.toString())
}

object NullableLongAsString : KSerializer<Long?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor(
            "dev.poliakov.NullableLongAsString",
            PrimitiveKind.STRING
        ).nullable

    override fun deserialize(decoder: Decoder): Long? =
        if (decoder.decodeNotNullMark()) decoder.decodeString()
            .toLongOrNull() else decoder.decodeNull()

    override fun serialize(encoder: Encoder, value: Long?) {
        if (value == null) encoder.encodeNull() else encoder.encodeString(value.toString())
    }
}

object NullableFloatAsString : KSerializer<Float?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor(
            "dev.poliakov.NullableFloatAsString",
            PrimitiveKind.STRING
        ).nullable

    override fun deserialize(decoder: Decoder): Float? =
        if (decoder.decodeNotNullMark()) decoder.decodeString()
            .toFloatOrNull() else decoder.decodeNull()

    override fun serialize(encoder: Encoder, value: Float?) {
        if (value == null) encoder.encodeNull() else encoder.encodeString(value.toString())
    }
}

object NullableDoubleAsString : KSerializer<Double?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor(
            "dev.poliakov.NullableDoubleAsString",
            PrimitiveKind.STRING
        ).nullable

    override fun deserialize(decoder: Decoder): Double? =
        if (decoder.decodeNotNullMark()) decoder.decodeString()
            .toDoubleOrNull() else decoder.decodeNull()

    override fun serialize(encoder: Encoder, value: Double?) {
        if (value == null) encoder.encodeNull() else encoder.encodeString(value.toString())
    }
}
