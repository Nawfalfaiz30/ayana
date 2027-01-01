package io.github.grapedjuice.ytmrs.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Live telemetry of the active PCM audio path inside [SoundAudioProcessor]. */
data class AudioPipelineInfo(
    val sampleRate: Int = 0,
    val isFloat: Boolean = false,
    val channels: Int = 0,
) {
    val bitLabel: String get() = if (isFloat) "32-bit Float PCM" else "32-bit Float DSP · 16-bit PCM"
    val khzLabel: String? get() = sampleRate.takeIf { it > 0 }?.let { r ->
        if (r % 1000 == 0) "${r / 1000} kHz" else "${r / 1000.0} kHz"
    }
}

/** Exposes the active decoded PCM format so UI surfaces (SoundSheet / Desk Stand) can show honest output telemetry. */
object AudioPipelineStatus {
    private val _info = MutableStateFlow(AudioPipelineInfo())
    val info: StateFlow<AudioPipelineInfo> = _info.asStateFlow()

    internal fun update(sampleRate: Int, isFloat: Boolean, channels: Int) {
        val next = AudioPipelineInfo(sampleRate, isFloat, channels)
        if (_info.value != next) _info.value = next
    }

    internal fun clear() {
        val empty = AudioPipelineInfo()
        if (_info.value != empty) _info.value = empty
    }
}

/** What the sound goes through between the decoder and the speaker. */
@OptIn(UnstableApi::class)
internal object AudioChain {
    /**
     * The app's sound processors, in the order the music goes through them, ahead of the
     * player's own silence skipping and speed change. A processor stays in the chain while its
     * effect is off (changing the chain cuts the sound) and passes the music through untouched.
     */
    fun processors(services: YtmServices): Array<AudioProcessor> = arrayOf(
        SoundAudioProcessor(services.soundPrefs.params),
    )

    /**
     * The player's renderers, keeping Media3's [enableFloatOutput] flag intact so [DefaultAudioSink]
     * always routes decoded PCM through [SoundAudioProcessor] (Media3 skips [AudioProcessorChain]
     * when float output is forced on high-resolution PCM streams). Internal DSP math still runs in
     * 32-bit floating point with TPDF dither inside [SoundChain].
     */
    fun renderers(context: Context, services: YtmServices): DefaultRenderersFactory {
        val chain = processors(services)
        return object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(context: Context, enableFloatOutput: Boolean, enableAudioTrackPlaybackParams: Boolean): AudioSink =
                DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(chain)
                    .build()
        }
    }
}
