package com.raf446.zetplayer.player

import android.media.audiofx.Equalizer

/** Safe wrapper because vendor audio effect implementations vary between devices. */
class SafeEqualizer {
    private var equalizer: Equalizer? = null

    val isAvailable: Boolean get() = equalizer != null

    fun bind(audioSessionId: Int): EqualizerState = safely {
        release()
        if (audioSessionId <= 0) return@safely EqualizerState.Unavailable
        val effect = Equalizer(0, audioSessionId)
        equalizer = effect
        val range = effect.bandLevelRange
        val presets = (0 until effect.numberOfPresets.toInt()).map { effect.getPresetName(it.toShort()) }
        EqualizerState.Available(
            presets = presets,
            bandGainsMb = readFiveBandGains(effect),
            minGainMb = range[0].toInt(),
            maxGainMb = range[1].toInt()
        )
    } ?: EqualizerState.Unavailable

    fun usePreset(index: Int): EqualizerState = safely {
        val effect = equalizer ?: return@safely EqualizerState.Unavailable
        if (index !in 0 until effect.numberOfPresets.toInt()) return@safely snapshot(effect)
        effect.usePreset(index.toShort())
        snapshot(effect)
    } ?: EqualizerState.Unavailable

    /** Gains are millibels, and are mapped to the device bands nearest 60, 250, 1000, 4000 and 12000 Hz. */
    fun setFiveBandGain(index: Int, gainMb: Int): EqualizerState = safely {
        val effect = equalizer ?: return@safely EqualizerState.Unavailable
        if (index !in FIVE_BAND_FREQUENCIES_HZ.indices) return@safely snapshot(effect)
        val range = effect.bandLevelRange
        val boundedGain = gainMb.coerceIn(range[0].toInt(), range[1].toInt()).toShort()
        effect.setBandLevel(effect.getBand(FIVE_BAND_FREQUENCIES_HZ[index] * 1_000).toShort(), boundedGain)
        snapshot(effect)
    } ?: EqualizerState.Unavailable

    fun setEnabled(enabled: Boolean): EqualizerState = safely {
        val effect = equalizer ?: return@safely EqualizerState.Unavailable
        effect.enabled = enabled
        snapshot(effect)
    } ?: EqualizerState.Unavailable

    fun release() {
        runCatching { equalizer?.release() }
        equalizer = null
    }

    private fun snapshot(effect: Equalizer): EqualizerState.Available {
        val range = effect.bandLevelRange
        return EqualizerState.Available(
            presets = (0 until effect.numberOfPresets.toInt()).map { effect.getPresetName(it.toShort()) },
            bandGainsMb = readFiveBandGains(effect),
            minGainMb = range[0].toInt(),
            maxGainMb = range[1].toInt(),
            selectedPreset = effect.currentPreset.toInt().takeIf { it >= 0 }
        )
    }

    private fun readFiveBandGains(effect: Equalizer): List<Int> = FIVE_BAND_FREQUENCIES_HZ.map { frequency ->
        effect.getBandLevel(effect.getBand(frequency * 1_000).toShort()).toInt()
    }

    private inline fun <T> safely(block: () -> T): T? = try {
        block()
    } catch (_: RuntimeException) {
        release()
        null
    } catch (_: LinkageError) {
        release()
        null
    }

    sealed interface EqualizerState {
        data object Unavailable : EqualizerState
        data class Available(
            val presets: List<String>,
            val bandGainsMb: List<Int>,
            val minGainMb: Int,
            val maxGainMb: Int,
            val selectedPreset: Int? = null
        ) : EqualizerState
    }

    private companion object {
        val FIVE_BAND_FREQUENCIES_HZ = intArrayOf(60, 250, 1_000, 4_000, 12_000)
    }
}
