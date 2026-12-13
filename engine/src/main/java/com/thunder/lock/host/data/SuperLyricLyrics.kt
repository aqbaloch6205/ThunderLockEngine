package com.thunder.lock.host.data

import com.thunder.lock.domain.model.Lyrics
import com.thunder.lock.domain.model.PlaybackClock

/** SuperLyric bridge, switched off in the dex build (see [LyriconLyrics]). */
internal object SuperLyricLyrics {
    val lyrics: Lyrics? = null
    val clock: PlaybackClock? = null

    @Suppress("UNUSED_PARAMETER")
    fun start(onChange: () -> Unit) = Unit
}
