package org.bhaashik.hearwell.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.bhaashik.hearwell.model.HearingProfile
import org.bhaashik.hearwell.model.RouteClass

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

    fun start(profile: HearingProfile, mode: AudioEngineMode)

    fun stop()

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
    val inputRouteClass: RouteClass = RouteClass.BUILT_IN_MIC,
    val inputRouteLabel: String = "Built-in mic",
    val routeClass: RouteClass = RouteClass.WIRED,
    val routeLabel: String = "Wired headset recommended",
    val routePolicyLabel: String = "Wired and USB routes support live assist best.",
    val liveAssistAllowed: Boolean = true,
    val monitorAllowed: Boolean = true,
    val amplifyAllowed: Boolean = true,
    val monitorPolicyLabel: String = "Wired and USB routes support monitoring best.",
    val amplifyPolicyLabel: String = "Wired and USB routes support live assist best.",
    val backendLabel: String = "Prototype",
    val processingSummary: String = "Prototype chain: 6-band EQ -> WDRC -> limiter",
    val tuningSummary: String = "Threshold 24% full-scale | Ratio 2.2:1 | Ceiling 78% full-scale",
    val latencyMs: Int = 0,
    val sampleRateHz: Int = 0,
    val framesPerBurst: Int = 0,
    val xRunCount: Int = 0,
    val inputLevelPercent: Int = 0,
    val outputLevelPercent: Int = 0,
    val statusText: String = "Microphone permission is required before listening can start.",
)

class FakeAudioEngine(
    private val emulatorMode: Boolean = false,
) : AudioEngine {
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
                statusText = if (emulatorMode) {
                    "Emulator demo mode is ready. Start the engine to simulate monitoring or amplification."
                } else {
                    "Microphone ready. Start the engine to preview or amplify speech."
                },
            )
        }
    }

    override fun configure(profile: HearingProfile) {
        if (!mutableState.value.isRunning) return
        mutableState.value = stateFor(profile = profile, mode = mutableState.value.mode)
    }

    override fun start(
        profile: HearingProfile,
        mode: AudioEngineMode,
    ) {
        if (!mutableState.value.microphonePermissionGranted) {
            mutableState.value = AudioEngineState()
            return
        }
        mutableState.value = stateFor(profile = profile, mode = mode)
    }

    override fun stop() {
        mutableState.value = AudioEngineState(
            captureState = AudioCaptureState.READY,
            microphonePermissionGranted = true,
            inputRouteClass = RouteClass.BUILT_IN_MIC,
            inputRouteLabel = if (emulatorMode) "Emulator demo input" else "Built-in mic",
            routeClass = RouteClass.WIRED,
            routeLabel = "Wired headset recommended",
            routePolicyLabel = "Wired and USB routes support live assist best.",
            monitorAllowed = true,
            amplifyAllowed = true,
            monitorPolicyLabel = "Wired and USB routes support monitoring best.",
            amplifyPolicyLabel = "Wired and USB routes support live assist best.",
            statusText = "Microphone ready. Start the engine to preview or amplify speech.",
        )
    }

    override fun toggle(profile: HearingProfile) {
        if (!mutableState.value.microphonePermissionGranted) {
            mutableState.value = AudioEngineState()
            return
        }
        mutableState.value = if (mutableState.value.isRunning) {
            mutableState.value.copy(
                isRunning = false,
                mode = AudioEngineMode.OFF,
                captureState = AudioCaptureState.READY,
                inputLevelPercent = 0,
                outputLevelPercent = 0,
                latencyMs = 0,
                sampleRateHz = 0,
                framesPerBurst = 0,
                xRunCount = 0,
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
        val processingProfile = audioProcessingProfileFor(profile)
        val statusText = when (mode) {
            AudioEngineMode.OFF -> "Engine idle until listening starts."
            AudioEngineMode.MONITOR -> processingProfile.monitorStatusText
            AudioEngineMode.AMPLIFY -> processingProfile.amplifyStatusText
        }

        return AudioEngineState(
            isRunning = mode != AudioEngineMode.OFF,
            mode = mode,
            captureState = if (mode == AudioEngineMode.OFF) AudioCaptureState.READY else AudioCaptureState.CAPTURING,
            microphonePermissionGranted = true,
            presetLabel = processingProfile.presetLabel,
            inputRouteClass = if (emulatorMode) RouteClass.UNKNOWN else RouteClass.BUILT_IN_MIC,
            inputRouteLabel = if (emulatorMode) "Emulator demo input" else "Built-in mic",
            routeClass = RouteClass.WIRED,
            routeLabel = if (emulatorMode) "Emulator demo route" else "Wired headset recommended",
            routePolicyLabel = if (emulatorMode) {
                "Emulator demo mode simulates a low-latency wired route so the UI and fitting flow can be exercised in an AVD."
            } else {
                "Wired and USB routes support live assist best."
            },
            liveAssistAllowed = true,
            monitorAllowed = true,
            amplifyAllowed = true,
            monitorPolicyLabel = if (emulatorMode) {
                "Emulator demo mode allows simulated monitoring without depending on real capture hardware."
            } else {
                "Wired and USB routes support monitoring best."
            },
            amplifyPolicyLabel = if (emulatorMode) {
                "Emulator demo mode allows simulated amplification without native route validation."
            } else {
                "Wired and USB routes support live assist best."
            },
            backendLabel = if (emulatorMode) "Emulator demo" else "Prototype",
            processingSummary = processingProfile.processingSummary,
            tuningSummary = processingProfile.tuningSummary,
            latencyMs = if (mode == AudioEngineMode.MONITOR) 36 else 52,
            sampleRateHz = 16_000,
            framesPerBurst = 256,
            xRunCount = 0,
            inputLevelPercent = 42,
            outputLevelPercent = if (mode == AudioEngineMode.MONITOR) 35 else 56,
            statusText = statusText,
        )
    }

    override fun release() = Unit
}
