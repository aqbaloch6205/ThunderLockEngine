package com.thunder.lock.host.data

import android.content.Context
import com.thunder.lock.domain.model.Lyrics
import com.thunder.lock.domain.model.PlaybackClock

/**
 * Lyricon bridge, switched off in the dex build. The Lyricon client library would have to be
 * bundled into framework.jar (it drags in androidx), which is what crash-looped SystemUI.
 * LyricsHub keeps working: it falls through to pinned / online lyrics.
 */
internal object LyriconLyrics {
    val lyrics: Lyrics? = null
    val clock: PlaybackClock? = null

    @Suppress("UNUSED_PARAMETER")
    fun start(context: Context, onChange: () -> Unit) = Unit
}
