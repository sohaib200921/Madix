package com.madixnexus.android.core

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * جملة جاهزة من الخادم (تنبيه، سجل، سبب عطل): تصل وأرقامها ورموزها بترتيبها الصحيح في السطر العربي.
 * للعرض وحده: لا يأخذها حقل يُعدَّل ويعود إلى الخادم، ولا نص يُقارَن أو يُنسخ أمراً.
 */
typealias Prose = @Serializable(ProseText::class) String

object ProseText : KSerializer<String> {
    override val descriptor = PrimitiveSerialDescriptor("com.madixnexus.android.core.Prose", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: String) = encoder.encodeString(value)

    override fun deserialize(decoder: Decoder): String = Fmt.prose(decoder.decodeString())
}
