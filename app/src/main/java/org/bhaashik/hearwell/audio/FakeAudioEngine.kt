package org.bhaashik.hearwell.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.bhaashik.hearwell.model.HearingProfile

enum class AudioCaptureState {
    IDLE,
    NEEDS_PERMISSION,
    READY,
    CAPTURING,
    ERROR,
}

enum class AudioEngineMode {
    OFF,
    MONITOR,
    AMPLIFY,
}

interface AudioEngine {
    val state: StateFlow<AudioEngineState>

    fun updateMicrophonePermission(isGranted: Boolean)

    fun configure(profile: HearingProfile)

    fun toggle(profile: HearingProfile)

    fun cycleMode(profile: HearingProfile)

    fun release()
}

data class AudioEngineState(
    val isRunning: Boolean = false,
    val mode: AudioEngineMode = AudioEngineMode.OFF,
    val captureState: AudioCaptureState = AudioCaptureState.NEEDS_PERMISSION,
    val microphonePermissionGranted: Boolean = false,
    val presetLabel: String = "Quiet conversation",
    val routeLabel: String = "Wired headset recommended",
    val latencyMs: Int = 0,
    val inputLevelPercent: Int = 0,
    val outputLevelPercent: Int = 0,
    val statusText: String = "Microphone permission is required before listening can start.",
)

class FakeAudioEngine : AudioEngine {
    private val mutableState = MutableStateFlow(AudioEngineState())
    override val state: StateFlow<AudioEngineState> = mutableState.asStateFlow()

    override fun updateMicrophonePermission(isGranted: Boolean) {
        mutableState.value = if (!isGranted) {
            AudioEngineState()
        } else if (mutableState.value.isRunning) {
            mutableState.value.copy(
                microphonePermissionGranted = true,
                captureState = AudioCaptureState.CAPTURING,
                inputLevelPercent = 42,
                outputLevelPercent = if (mutableState.value.mode == AudioEngineMode.MONITOR) 35 else 56,
            )
        } else {
            mutableState.value.copy(
                microphonePermissionGranted = true,
                captureState = AudioCaptureState.READY,
                statusText = "Microphone ready. Start the engine to preview or amplify speech.",
            )
        }
    }

    override fun configure(profile: HearingProfile) {
        if (!mutableState.value.isRunning) return
        mutableState.value = stateFor(profile = profile, mode = mutableState.value.mode)
    }

    override fun toggle(profile: HearingProfile) {
        if (!mutableState.value.microphonePermissionGranted) {
            mutableState.value = AudioEngineState()
            return
        }
        mutableState.value = if (mutableState.value.isRunning) {
            AudioEngineState(
                captureState = AudioCaptureState.READY,
                microphonePermissionGranted = true,
                routeLabel = "Wired headset recommended",
                statusText = "Microphone ready. Start the engine to preview or amplify speech.",
            )
        } else {
            stateFor(
                profile = profile,
                mode = AudioEngineMode.MONITOR,
            )
        }
    }

    override fun cycleMode(profile: HearingProfile) {
        if (!mutableState.value.microphonePermissionGranted) {
            mutableState.value = AudioEngineState()
            return
        }
        if (!mutableState.value.isRunning) {
            toggle(profile)
            return
        }

        val nextMode = when (mutableState.value.mode) {
            AudioEngineMode.OFF -> AudioEngineMode.MONITOR
            AudioEngineMode.MONITOR -> AudioEngineMode.AMPLIFY
            AudioEngineMode.AMPLIFY -> AudioEngineMode.MONITOR
        }
        mutableState.value = stateFor(profile = profile, mode = nextMode)
    }

    private fun stateFor(
        profile: HearingProfile,
        mode: AudioEngineMode,
    ): AudioEngineState {
        val boost = profile.selfTestResult?.recommendedBoostDb ?: 4
        val statusText = when (mode) {
            AudioEngineMode.OFF -> "Engine idle until listening starts."
            AudioEngineMode.MONITOR -> "Previewing live microphone input with conservative gain."
            AudioEngineMode.AMPLIFY -> "Running simulated speech-first amplification at about +${boost} dB."
        }

        return AudioEngineState(
            isRunning = mode != AudioEngineMode.OFF,
            mode = mode,
            captureState = if (mode == AudioEngineMode.OFF) AudioCaptureState.READY else AudioCaptureState.CAPTURING,
            microphonePermissionGranted = true,
            presetLabel = audioPresetLabel(profile),
            routeLabel = "Wired headset recommended",
            latencyMs = if (mode == AudioEngineMode.MONITOR) 36 else 52,
            inputLevelPercent = 42,
            outputLevelPercent = if (mode == AudioEngineMode.MONITOR) 35 else 56,
            statusText = statusText,
        )
    }

    override fun release() = Unit
}

internal fun audioPresetLabel(profile: HearingProfile): String = when (profile.preferredMode) {
    org.bhaashik.hearwell.model.ControlMode.BASIC -> "Speech assist"
    org.bhaashik.hearwell.model.ControlMode.ADVANCED -> "Adaptive clarity"
    org.bhaashik.hearwell.model.ControlMode.EXPERT -> "Manual tuning"
}
