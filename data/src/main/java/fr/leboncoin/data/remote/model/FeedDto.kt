package fr.leboncoin.data.remote.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement

/** The whole feed. Tracks that cannot be read are counted and left out, so that they do not block the others. */
@Serializable(with = FeedSerializer::class)
internal data class FeedDto(val tracks: List<TrackDto>, val brokenCount: Int = 0)

internal object FeedSerializer : KSerializer<FeedDto> {

    private val elements = ListSerializer(JsonElement.serializer())

    override val descriptor = elements.descriptor

    override fun deserialize(decoder: Decoder): FeedDto {
        val json = (decoder as JsonDecoder).json
        val feed = decoder.decodeSerializableValue(elements)
        val tracks = feed.mapNotNull { element ->
            try {
                json.decodeFromJsonElement(TrackDto.serializer(), element)
            } catch (_: IllegalArgumentException) {
                null
            }
        }
        return FeedDto(tracks, brokenCount = feed.size - tracks.size)
    }

    override fun serialize(encoder: Encoder, value: FeedDto) =
        throw UnsupportedOperationException("The app only reads the feed")
}
