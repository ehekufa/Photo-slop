package com.photoslop.app.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.photoslop.app.R
import com.photoslop.app.model.ToolType

/**
 * Short looping stroke textures for the four drawing tools.
 *
 * Exactly one stream is audible at a time: starting a stroke stops the
 * previous loop, lifting the finger stops the current one. Everything is
 * loaded into a small [SoundPool] once, so there is no disk access while
 * the finger is on the canvas.
 */
class StrokeSounds(context: Context) {

    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val sampleIds = mutableMapOf<ToolType, Int>()
    private val pending = mutableSetOf<Int>()
    private var loadedSamples = 0
    private var activeStream = 0

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0 && sampleId in pending) {
                pending.remove(sampleId)
                loadedSamples++
            }
        }
        load(context, ToolType.PEN, R.raw.sound_pen)
        load(context, ToolType.PENCIL, R.raw.sound_pencil)
        load(context, ToolType.MARKER, R.raw.sound_marker)
        load(context, ToolType.ERASER, R.raw.sound_eraser)
    }

    private fun load(context: Context, tool: ToolType, resId: Int) {
        val id = pool.load(context.applicationContext, resId, 1)
        sampleIds[tool] = id
        pending += id
    }

    private fun sampleFor(tool: ToolType): Int? {
        val direct = sampleIds[tool]
        if (direct != null) return direct
        return when (tool) {
            ToolType.ERASER -> sampleIds[ToolType.ERASER]
            ToolType.PENCIL -> sampleIds[ToolType.PENCIL]
            ToolType.MARKER -> sampleIds[ToolType.MARKER]
            else -> sampleIds[ToolType.PEN]
        }
    }

    /** Starts the loop for [tool]; does nothing until the samples are loaded. */
    fun start(tool: ToolType) {
        if (loadedSamples == 0) return
        stop()
        val sample = sampleFor(tool) ?: return
        if (sample in pending) return
        activeStream = pool.play(sample, 0.85f, 0.85f, 1, -1, 1f)
    }

    /** Stops whichever loop is currently audible. */
    fun stop() {
        if (activeStream != 0) {
            pool.stop(activeStream)
            activeStream = 0
        }
    }

    fun release() {
        stop()
        pool.release()
    }
}
