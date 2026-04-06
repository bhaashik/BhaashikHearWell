package org.bhaashik.hearwell.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bhaashik.hearwell.model.TestBand
import kotlin.math.PI
import kotlin.math.sin

enum class ToneEar {
    LEFT,
    RIGHT,
}

data class TonePlaybackState(
    val isPlaying: Boolean = false,
    val statusText: String = "Use wired earphones and play the reference tone for the current step.",
)

class SelfTestTonePlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutableState = MutableStateFlow(TonePlaybackState())
    val state: StateFlow<TonePlaybackState> = mutableState.asStateFlow()

    private var currentTrack: AudioTrack? = null

    fun play(
        band: TestBand,
        ear: ToneEar,
        comfortLevel: Float,
    ) {
        stop()

        val sampleRate = 48_000
        val durationMs = 900
        val amplitude = comfortAmplitude(comfortLevel)
        val frameCount = (sampleRate * durationMs) / 1000
        val stereoSamples = ShortArray(frameCount * 2)
        val rampFrames = (sampleRate * 0.03).toInt()
        val frequency = when (band) {
            TestBand.LOW_250 -> 250.0
            TestBand.LOW_500 -> 500.0
            TestBand.MID_1000 -> 1000.0
            TestBand.PRESENCE_2000 -> 2000.0
            TestBand.SPEECH_4000 -> 4000.0
            TestBand.BRILLIANCE_6000 -> 6000.0
        }

        for (frame in 0 until frameCount) {
            val ramp = when {
                frame < rampFrames -> frame / rampFrames.toDouble()
                frame > frameCount - rampFrames -> (frameCount - frame) / rampFrames.toDouble()
                else -> 1.0
            }.coerceIn(0.0, 1.0)
            val sample = (sin(2.0 * PI * frequency * frame / sampleRate) * amplitude * ramp * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()

            val leftIndex = frame * 2
            val rightIndex = leftIndex + 1
            if (ear == ToneEar.LEFT) {
                stereoSamples[leftIndex] = sample
                stereoSamples[rightIndex] = 0
            } else {
                stereoSamples[leftIndex] = 0
                stereoSamples[rightIndex] = sample
            }
        }

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(stereoSamples.size * 2)
            .build()

        if (track.state != AudioTrack.STATE_INITIALIZED) {
            track.release()
            mutableState.value = TonePlaybackState(
                isPlaying = false,
                statusText = "The device could not initialize tone playback for ${band.hzLabel}.",
            )
            return
        }

        currentTrack = track
        mutableState.value = TonePlaybackState(
            isPlaying = true,
            statusText = "Playing ${band.hzLabel} to the ${ear.name.lowercase()} ear at a conservative level.",
        )
        track.write(stereoSamples, 0, stereoSamples.size)
        track.play()

        scope.launch {
            delay(durationMs.toLong() + 120L)
            stop("Played ${band.hzLabel} to the ${ear.name.lowercase()} ear. Adjust the threshold slider based on audibility.")
        }
    }

    fun playCalibrationTone(comfortLevel: Float) {
        stop()

        val sampleRate = 48_000
        val durationMs = 700
        val amplitude = comfortAmplitude(comfortLevel)
        val frameCount = (sampleRate * durationMs) / 1000
        val stereoSamples = ShortArray(frameCount * 2)
        val rampFrames = (sampleRate * 0.03).toInt()
        val frequency = 1000.0

        for (frame in 0 until frameCount) {
            val ramp = when {
                frame < rampFrames -> frame / rampFrames.toDouble()
                frame > frameCount - rampFrames -> (frameCount - frame) / rampFrames.toDouble()
                else -> 1.0
            }.coerceIn(0.0, 1.0)
            val sample = (sin(2.0 * PI * frequency * frame / sampleRate) * amplitude * ramp * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
            val leftIndex = frame * 2
            stereoSamples[leftIndex] = sample
            stereoSamples[leftIndex + 1] = sample
        }

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(stereoSamples.size * 2)
            .build()

        if (track.state != AudioTrack.STATE_INITIALIZED) {
            track.release()
            mutableState.value = TonePlaybackState(
                isPlaying = false,
                statusText = "The device could not initialize comfort calibration playback.",
            )
            return
        }

        currentTrack = track
        mutableState.value = TonePlaybackState(
            isPlaying = true,
            statusText = "Playing a 1 kHz comfort reference tone to both ears. Set the slider to a comfortable but clearly audible level.",
        )
        track.write(stereoSamples, 0, stereoSamples.size)
        track.play()

        scope.launch {
            delay(durationMs.toLong() + 120L)
            stop("Comfort reference played. Adjust the comfort slider to match the loudest clearly comfortable level.")
        }
    }

    fun stop(message: String = "Tone playback stopped.") {
        currentTrack?.let { track ->
            runCatching {
                track.stop()
                track.flush()
                track.release()
            }
        }
        currentTrack = null
        mutableState.value = TonePlaybackState(
            isPlaying = false,
            statusText = message,
        )
    }

    fun release() {
        stop("Tone playback released.")
        scope.cancel()
    }

    private fun comfortAmplitude(comfortLevel: Float): Double =
        (0.04 + (comfortLevel.coerceIn(10f, 70f) / 100f) * 0.22).toDouble()
}
