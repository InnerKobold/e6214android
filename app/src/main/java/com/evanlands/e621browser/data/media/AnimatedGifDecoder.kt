package com.evanlands.e621browser.data.media

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DecodeResult
import coil3.decode.Decoder
import coil3.decode.ImageSource
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.ByteString.Companion.encodeUtf8
import java.nio.ByteBuffer

class AnimatedGifDecoder(
    private val source: ImageSource
) : Decoder {

    override suspend fun decode(): DecodeResult = withContext(Dispatchers.IO) {
        val bytes = source.source().use { it.readByteArray() }
        val imgSource = ImageDecoder.createSource(ByteBuffer.wrap(bytes))
        val drawable = ImageDecoder.decodeDrawable(imgSource)
        if (drawable is AnimatedImageDrawable) {
            drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
            drawable.start()
        }
        DecodeResult(
            image = drawable.asImage(),
            isSampled = false
        )
    }

    class Factory : Decoder.Factory {
        private val gif87a = "GIF87a".encodeUtf8()
        private val gif89a = "GIF89a".encodeUtf8()

        override fun create(
            result: SourceFetchResult,
            options: Options,
            imageLoader: ImageLoader
        ): Decoder? {
            val buffered = result.source.source()
            if (buffered.rangeEquals(0, gif89a) || buffered.rangeEquals(0, gif87a)) {
                return AnimatedGifDecoder(result.source)
            }
            return null
        }
    }
}
