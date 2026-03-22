package org.bhaashik.hearwell.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.bhaashik.hearwell.model.TestBand
import org.bhaashik.hearwell.model.HearingProfile
import kotlin.math.pow
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

class AndroidAudioEngine : AudioEngine {
    private val mutableState = MutableStateFlow(AudioEngineState())
    override val state: StateFlow<AudioEngineState> = mutableState.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var engineJob: Job? = null
    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var currentProfile: HearingProfile? = null
    private var currentMode: AudioEngineMode = AudioEngineMode.OFF

    override fun updateMicrophonePermission(isGranted: Boolean) {
        if (!isGranted) {
            stopPipeline()
            mutableState.value = AudioEngineState()
            return
        }

        mutableState.value = mutableState.value.copy(
            microphonePermissionGranted = true,
            captureState = if (mutableState.value.isRunning) AudioCaptureState.CAPTURING else AudioCaptureState.READY,
            statusText = if (mutableState.value.isRunning) {
                mutableState.value.statusText
            } else {
                "Microphone ready. Start the engine to open live monitor or amplification."
            },
        )
    }

    override fun configure(profile: HearingProfile) {
        currentProfile = profile
        if (!mutableState.value.isRunning) return
        mutableState.value = mutableState.value.copy(
            presetLabel = audioPresetLabel(profile),
            statusText = statusFor(currentMode, profile),
        )
    }

    override fun toggle(profile: HearingProfile) {
        currentProfile = profile
        if (!mutableState.value.microphonePermissionGranted) {
            mutableState.value = AudioEngineState()
            return
        }

        if (mutableState.value.isRunning) {
            stopPipeline()
            mutableState.value = mutableState.value.copy(
                isRunning = false,
                mode = AudioEngineMode.OFF,
                captureState = AudioCaptureState.READY,
                inputLevelPercent = 0,
                outputLevelPercent = 0,
                latencyMs = 0,
                statusText = "Microphone ready. Start the engine to open live monitor or amplification.",
            )
        } else {
            startPipeline(
                profile = profile,
                mode = AudioEngineMode.MONITOR,
            )
        }
    }

    override fun cycleMode(profile: HearingProfile) {
        currentProfile = profile
        if (!mutableState.value.microphonePermissionGranted) {
            mutableState.value = AudioEngineState()
            return
        }

        if (!mutableState.value.isRunning) {
            startPipeline(profile, AudioEngineMode.MONITOR)
            return
        }

        val nextMode = when (currentMode) {
            AudioEngineMode.OFF -> AudioEngineMode.MONITOR
            AudioEngineMode.MONITOR -> AudioEngineMode.AMPLIFY
            AudioEngineMode.AMPLIFY -> AudioEngineMode.MONITOR
        }
        currentMode = nextMode
        mutableState.value = mutableState.value.copy(
            mode = nextMode,
            presetLabel = audioPresetLabel(profile),
            statusText = statusFor(nextMode, profile),
        )
    }

    override fun release() {
        stopPipeline()
        scope.cancel()
    }

    private fun startPipeline(
        profile: HearingProfile,
        mode: AudioEngineMode,
    ) {
        stopPipeline()

        val sampleRate = 16_000
        val channelIn = AudioFormat.CHANNEL_IN_MONO
        val channelOut = AudioFormat.CHANNEL_OUT_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT

        val recordBuffer = AudioRecord.getMinBufferSize(sampleRate, channelIn, encoding)
        val trackBuffer = AudioTrack.getMinBufferSize(sampleRate, channelOut, encoding)
        if (recordBuffer <= 0 || trackBuffer <= 0) {
            mutableState.value = errorState("Audio device did not expose a valid PCM buffer size.")
            return
        }

        val bufferSize = max(recordBuffer, trackBuffer).coerceAtLeast(2048)

        val record = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            channelIn,
            encoding,
            bufferSize,
        )
        val track = AudioTrack(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build(),
            AudioFormat.Builder()
                .setEncoding(encoding)
                .setSampleRate(sampleRate)
                .setChannelMask(channelOut)
                .build(),
            bufferSize,
            AudioTrack.MODE_STREAM,
            AudioManager.AUDIO_SESSION_ID_GENERATE,
        )

        if (record.state != AudioRecord.STATE_INITIALIZED || track.state != AudioTrack.STATE_INITIALIZED) {
            record.release()
            track.release()
            mutableState.value = errorState("Unable to initialize microphone or output path on this device.")
            return
        }

        audioRecord = record
        audioTrack = track
        currentMode = mode

        try {
            record.startRecording()
            track.play()
        } catch (_: IllegalStateException) {
            stopPipeline()
            mutableState.value = errorState("The audio path could not start. Another app may already be using the microphone.")
            return
        }

        mutableState.value = AudioEngineState(
            isRunning = true,
            mode = mode,
            captureState = AudioCaptureState.CAPTURING,
            microphonePermissionGranted = true,
            presetLabel = audioPresetLabel(profile),
            routeLabel = "Live monitor path",
            latencyMs = ((bufferSize * 1000L) / sampleRate).toInt(),
            inputLevelPercent = 0,
            outputLevelPercent = 0,
            statusText = statusFor(mode, profile),
        )

        engineJob = scope.launch {
            val inputBuffer = ShortArray(bufferSize / 2)
            var lastInput = 0
            var lastOutput = 0

            while (isActive) {
                val read = record.read(inputBuffer, 0, inputBuffer.size)
                if (read <= 0) {
                    mutableState.value = errorState("Microphone read failed. Stop and retry the engine.")
                    break
                }

                val inputLevel = calculateLevelPercent(inputBuffer, read)
                val gain = if (currentMode == AudioEngineMode.AMPLIFY) {
                    gainMultiplier(currentProfile ?: profile)
                } else {
                    1f
                }
                applyGainInPlace(inputBuffer, read, gain)
                val outputLevel = calculateLevelPercent(inputBuffer, read)
                track.write(inputBuffer, 0, read)

                if (abs(lastInput - inputLevel) >= 2 || abs(lastOutput - outputLevel) >= 2) {
                    lastInput = inputLevel
                    lastOutput = outputLevel
                    mutableState.value = mutableState.value.copy(
                        isRunning = true,
                        mode = currentMode,
                        captureState = AudioCaptureState.CAPTURING,
                        microphonePermissionGranted = true,
                        presetLabel = audioPresetLabel(currentProfile ?: profile),
                        routeLabel = if (currentMode == AudioEngineMode.MONITOR) {
                            "Direct monitor"
                        } else {
                            "Speech-weighted monitor"
                        },
                        inputLevelPercent = inputLevel,
                        outputLevelPercent = outputLevel,
                        statusText = statusFor(currentMode, currentProfile ?: profile),
                    )
                }
            }
        }
    }

    private fun stopPipeline() {
        engineJob?.cancel()
        engineJob = null

        audioRecord?.runCatching {
            stop()
            release()
        }
        audioTrack?.runCatching {
            pause()
            flush()
            stop()
            release()
        }
        audioRecord = null
        audioTrack = null
        currentMode = AudioEngineMode.OFF
    }

    private fun statusFor(
        mode: AudioEngineMode,
        profile: HearingProfile,
    ): String = when (mode) {
        AudioEngineMode.OFF -> "Engine idle until listening starts."
        AudioEngineMode.MONITOR -> "Capturing live microphone audio and routing it directly for monitoring."
        AudioEngineMode.AMPLIFY -> {
            val boost = profile.selfTestResult?.bandBoostDb(TestBand.SPEECH_4000) ?: 4
            "Capturing live microphone audio and applying a speech-band-weighted gain stage at about +${boost} dB."
        }
    }

    private fun gainMultiplier(profile: HearingProfile): Float {
        val low = profile.selfTestResult?.bandBoostDb(TestBand.LOW_500) ?: 3
        val mid = profile.selfTestResult?.bandBoostDb(TestBand.MID_1000) ?: 4
        val presence = profile.selfTestResult?.bandBoostDb(TestBand.PRESENCE_2000) ?: 5
        val speech = profile.selfTestResult?.bandBoostDb(TestBand.SPEECH_4000) ?: 6
        val boostDb = ((low * 0.15f) + (mid * 0.25f) + (presence * 0.3f) + (speech * 0.3f))
        return 10.0.pow((boostDb / 20f).toDouble()).toFloat().coerceAtMost(3.2f)
    }

    private fun applyGainInPlace(
        buffer: ShortArray,
        length: Int,
        gain: Float,
    ) {
        for (index in 0 until length) {
            val value = (buffer[index] * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buffer[index] = value.toShort()
        }
    }

    private fun calculateLevelPercent(
        buffer: ShortArray,
        length: Int,
    ): Int {
        if (length <= 0) return 0

        var sumSquares = 0.0
        for (index in 0 until length) {
            val normalized = buffer[index] / Short.MAX_VALUE.toDouble()
            sumSquares += normalized * normalized
        }
        val rms = sqrt(sumSquares / length).coerceAtLeast(1.0e-6)
        val db = 20.0 * log10(rms)
        return (((db + 60.0) / 60.0) * 100.0).toInt().coerceIn(0, 100)
    }

    private fun errorState(message: String): AudioEngineState =
        AudioEngineState(
            captureState = AudioCaptureState.ERROR,
            microphonePermissionGranted = mutableState.value.microphonePermissionGranted,
            routeLabel = "No active route",
            statusText = message,
        )
}
