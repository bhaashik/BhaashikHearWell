package org.bhaashik.hearwell.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.bhaashik.hearwell.model.HearingProfile
import org.bhaashik.hearwell.model.RouteClass
import org.bhaashik.hearwell.model.TestBand
import org.bhaashik.hearwell.model.TransducerType

class AndroidAudioEngine(
    private val context: Context,
) : AudioEngine {
    private data class RoutePolicy(
        val routeClass: RouteClass,
        val routeLabel: String,
        val policyLabel: String,
        val liveAssistAllowed: Boolean,
        val monitorAllowed: Boolean,
        val amplifyAllowed: Boolean,
        val monitorPolicyLabel: String,
        val amplifyPolicyLabel: String,
    )

    private val mutableState = MutableStateFlow(AudioEngineState())
    override val state: StateFlow<AudioEngineState> = mutableState.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val nativeBridge = NativeAudioBridge()
    private var pollJob: Job? = null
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
            routeClass = currentRoutePolicy().routeClass,
            routeLabel = currentRoutePolicy().routeLabel,
            routePolicyLabel = currentRoutePolicy().policyLabel,
            liveAssistAllowed = currentRoutePolicy().liveAssistAllowed,
            monitorAllowed = currentRoutePolicy().monitorAllowed,
            amplifyAllowed = currentRoutePolicy().amplifyAllowed,
            monitorPolicyLabel = currentRoutePolicy().monitorPolicyLabel,
            amplifyPolicyLabel = currentRoutePolicy().amplifyPolicyLabel,
            statusText = if (mutableState.value.isRunning) {
                mutableState.value.statusText
            } else {
                "Microphone ready. Start the native low-latency engine to preview or amplify speech."
            },
        )
    }

    override fun configure(profile: HearingProfile) {
        currentProfile = profile
        if (!mutableState.value.isRunning) return

        nativeBridge.setMode(
            currentMode,
            bandGainProfile(profile),
            compressionThreshold(profile),
            compressionRatio(profile),
            limiterCeiling(profile),
        )
        refreshState(profile)
    }

    override fun start(
        profile: HearingProfile,
        mode: AudioEngineMode,
    ) {
        currentProfile = profile
        if (!mutableState.value.microphonePermissionGranted) {
            mutableState.value = AudioEngineState()
            return
        }
        val routePolicy = currentRoutePolicy()
        val allowed = when (mode) {
            AudioEngineMode.MONITOR -> routePolicy.monitorAllowed
            AudioEngineMode.AMPLIFY -> routePolicy.amplifyAllowed
            AudioEngineMode.OFF -> false
        }
        if (!allowed) {
            mutableState.value = AudioEngineState(
                captureState = AudioCaptureState.READY,
                microphonePermissionGranted = true,
                routeClass = routePolicy.routeClass,
                routeLabel = routePolicy.routeLabel,
                routePolicyLabel = routePolicy.policyLabel,
                liveAssistAllowed = routePolicy.liveAssistAllowed,
                monitorAllowed = routePolicy.monitorAllowed,
                amplifyAllowed = routePolicy.amplifyAllowed,
                monitorPolicyLabel = routePolicy.monitorPolicyLabel,
                amplifyPolicyLabel = routePolicy.amplifyPolicyLabel,
                backendLabel = "Oboe",
                statusText = when (mode) {
                    AudioEngineMode.MONITOR -> "Monitoring is blocked on this route. Move to a route validated for live microphone monitoring."
                    AudioEngineMode.AMPLIFY -> "Amplified live assist is blocked on this route. Use wired or USB output for realtime environmental hearing assistance."
                    AudioEngineMode.OFF -> "Engine is off."
                },
            )
            return
        }
        startPipeline(profile, mode)
    }

    override fun stop() {
        val routePolicy = currentRoutePolicy()
        stopPipeline()
        mutableState.value = mutableState.value.copy(
            isRunning = false,
            mode = AudioEngineMode.OFF,
            captureState = if (mutableState.value.microphonePermissionGranted) AudioCaptureState.READY else AudioCaptureState.NEEDS_PERMISSION,
            routeClass = routePolicy.routeClass,
            routeLabel = routePolicy.routeLabel,
            routePolicyLabel = routePolicy.policyLabel,
            liveAssistAllowed = routePolicy.liveAssistAllowed,
            monitorAllowed = routePolicy.monitorAllowed,
            amplifyAllowed = routePolicy.amplifyAllowed,
            monitorPolicyLabel = routePolicy.monitorPolicyLabel,
            amplifyPolicyLabel = routePolicy.amplifyPolicyLabel,
            inputLevelPercent = 0,
            outputLevelPercent = 0,
            latencyMs = 0,
            sampleRateHz = 0,
            framesPerBurst = 0,
            xRunCount = 0,
            statusText = if (mutableState.value.microphonePermissionGranted) {
                "Microphone ready. Start the native low-latency engine to preview or amplify speech."
            } else {
                "Microphone permission is required before listening can start."
            },
        )
    }

    override fun toggle(profile: HearingProfile) {
        currentProfile = profile
        if (!mutableState.value.microphonePermissionGranted) {
            mutableState.value = AudioEngineState()
            return
        }
        val routePolicy = currentRoutePolicy()

        if (mutableState.value.isRunning) {
            stop()
        } else {
            start(profile, AudioEngineMode.MONITOR)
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
        nativeBridge.setMode(
            nextMode,
            bandGainProfile(profile),
            compressionThreshold(profile),
            compressionRatio(profile),
            limiterCeiling(profile),
        )
        refreshState(profile)
    }

    override fun release() {
        stopPipeline()
        nativeBridge.release()
        scope.cancel()
    }

    private fun startPipeline(
        profile: HearingProfile,
        mode: AudioEngineMode,
    ) {
        stopPipeline()
        if (!nativeBridge.isValid()) {
            mutableState.value = errorState("Native audio engine failed to initialize.")
            return
        }

        currentMode = mode
        val started = nativeBridge.start(
            mode,
            bandGainProfile(profile),
            compressionThreshold(profile),
            compressionRatio(profile),
            limiterCeiling(profile),
        )
        if (!started) {
            mutableState.value = errorState("The Oboe engine could not start. Another app may already own the microphone or route.")
            return
        }

        refreshState(profile)
        pollJob = scope.launch {
            while (isActive) {
                refreshState(currentProfile ?: profile)
                delay(120)
            }
        }
    }

    private fun stopPipeline() {
        pollJob?.cancel()
        pollJob = null
        nativeBridge.stop()
        currentMode = AudioEngineMode.OFF
    }

    private fun refreshState(profile: HearingProfile) {
        val snapshot = nativeBridge.snapshot()
        if (snapshot == null) {
            mutableState.value = errorState("Native audio engine did not return diagnostics.")
            return
        }

        val captureState = when {
            !mutableState.value.microphonePermissionGranted -> AudioCaptureState.NEEDS_PERMISSION
            snapshot.statusCode < 0 -> AudioCaptureState.ERROR
            snapshot.running -> AudioCaptureState.CAPTURING
            snapshot.initialized -> AudioCaptureState.READY
            else -> AudioCaptureState.ERROR
        }
        val routePolicy = currentRoutePolicy()
        mutableState.value = AudioEngineState(
            isRunning = snapshot.running,
            mode = if (snapshot.running) currentMode else AudioEngineMode.OFF,
            captureState = captureState,
            microphonePermissionGranted = mutableState.value.microphonePermissionGranted,
            presetLabel = audioPresetLabel(profile),
            routeClass = routePolicy.routeClass,
            routeLabel = routePolicy.routeLabel,
            routePolicyLabel = routePolicy.policyLabel,
            liveAssistAllowed = routePolicy.liveAssistAllowed,
            monitorAllowed = routePolicy.monitorAllowed,
            amplifyAllowed = routePolicy.amplifyAllowed,
            monitorPolicyLabel = routePolicy.monitorPolicyLabel,
            amplifyPolicyLabel = routePolicy.amplifyPolicyLabel,
            backendLabel = snapshot.backendLabel,
            latencyMs = snapshot.latencyMs,
            sampleRateHz = snapshot.sampleRateHz,
            framesPerBurst = snapshot.framesPerBurst,
            xRunCount = snapshot.xRunCount,
            inputLevelPercent = snapshot.inputLevelPercent,
            outputLevelPercent = snapshot.outputLevelPercent,
            statusText = statusFor(currentMode, profile, routePolicy, snapshot.statusMessage),
        )
    }

    private fun statusFor(
        mode: AudioEngineMode,
        profile: HearingProfile,
        routePolicy: RoutePolicy,
        nativeStatus: String,
    ): String {
        val baseText = when (mode) {
            AudioEngineMode.OFF -> "Engine idle until listening starts."
            AudioEngineMode.MONITOR -> "Running native low-latency monitor mode through ${routePolicy.routeLabel}."
            AudioEngineMode.AMPLIFY -> {
                "Running native low-latency amplification with multiband gain, WDRC at ${"%.1f".format(compressionRatio(profile))}:1, and a comfort-aware output ceiling near ${"%.0f".format(limiterCeiling(profile) * 100)}% through ${routePolicy.routeLabel}."
            }
        }
        val policyText = if (routePolicy.liveAssistAllowed) routePolicy.policyLabel else " ${routePolicy.policyLabel}"
        val withPolicy = if (nativeStatus.isBlank()) "$baseText $policyText" else "$baseText $nativeStatus $policyText"
        return withPolicy.trim()
    }

    private fun bandGainProfile(profile: HearingProfile): FloatArray {
        val result = profile.selfTestResult
        val speechBias = ((result?.speechFocus ?: 50) - 50) / 50f
        val low = (result?.bandBoostDb(TestBand.LOW_500) ?: 3).toFloat().coerceIn(0f, 12f)
        val mid = (result?.bandBoostDb(TestBand.MID_1000) ?: 4).toFloat().coerceIn(0f, 12f)
        val presence = ((result?.bandBoostDb(TestBand.PRESENCE_2000) ?: 5) + (speechBias * 1.5f)).coerceIn(0f, 12f)
        val speech = ((result?.bandBoostDb(TestBand.SPEECH_4000) ?: 6) + (speechBias * 2f)).coerceIn(0f, 12f)
        return floatArrayOf(low, mid, presence, speech)
    }

    private fun limiterCeiling(profile: HearingProfile): Float {
        val result = profile.selfTestResult ?: return 0.78f
        val comfortNormalized = (result.calibration.comfortLevel / 100f).coerceIn(0f, 1f)
        val transducerAllowance = when (result.transducerType) {
            TransducerType.WIRED_EARPHONES -> 0.06f
            TransducerType.WIRED_HEADPHONES -> 0.08f
            TransducerType.BLUETOOTH_EARPHONES -> 0.03f
            TransducerType.PHONE_SPEAKER -> 0.0f
            TransducerType.OTHER -> 0.04f
        }
        return (0.52f + (comfortNormalized * 0.26f) + transducerAllowance).coerceIn(0.55f, 0.86f)
    }

    private fun compressionThreshold(profile: HearingProfile): Float {
        val result = profile.selfTestResult ?: return 0.24f
        val comfortNormalized = (result.calibration.comfortLevel / 100f).coerceIn(0f, 1f)
        val speechBias = ((result.speechFocus - 50) / 50f).coerceIn(-1f, 1f)
        return (0.18f + (comfortNormalized * 0.12f) - (speechBias * 0.03f)).coerceIn(0.14f, 0.34f)
    }

    private fun compressionRatio(profile: HearingProfile): Float {
        val result = profile.selfTestResult ?: return 2.2f
        val averageBoost = (
            result.bandBoostDb(TestBand.LOW_500) +
                result.bandBoostDb(TestBand.MID_1000) +
                result.bandBoostDb(TestBand.PRESENCE_2000) +
                result.bandBoostDb(TestBand.SPEECH_4000)
            ) / 4f
        val speechBias = ((result.speechFocus - 50) / 50f).coerceIn(-1f, 1f)
        return (1.8f + (averageBoost / 8f) + (speechBias * 0.35f)).coerceIn(1.8f, 3.2f)
    }

    private fun currentRoutePolicy(): RoutePolicy {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        outputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_USB_HEADSET }?.let {
            return RoutePolicy(
                RouteClass.USB_HEADSET,
                "USB headset",
                "USB routes support both monitoring and amplified live assist.",
                true,
                true,
                true,
                "USB routes are suitable for live microphone monitoring.",
                "USB routes are suitable for amplified live assist.",
            )
        }
        outputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_ACCESSORY }?.let {
            return RoutePolicy(
                RouteClass.USB_DAC,
                "USB DAC",
                "USB DAC routes support both monitoring and amplified live assist.",
                true,
                true,
                true,
                "USB DAC routes are suitable for live microphone monitoring.",
                "USB DAC routes are suitable for amplified live assist.",
            )
        }
        outputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET || it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES }?.let {
            return RoutePolicy(
                RouteClass.WIRED,
                "Wired headset",
                "Wired routes support both monitoring and amplified live assist.",
                true,
                true,
                true,
                "Wired routes are suitable for live microphone monitoring.",
                "Wired routes are suitable for amplified live assist.",
            )
        }
        outputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLE_HEADSET }?.let {
            return RoutePolicy(
                RouteClass.BLUETOOTH_LE_HEADSET,
                "Bluetooth LE headset",
                "Bluetooth LE route may be acceptable for monitoring, but amplified live assist should stay conservative until validated.",
                false,
                true,
                false,
                "Bluetooth LE monitoring may work on validated hardware.",
                "Amplified live assist should stay off until the LE route is validated for low-latency use.",
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && outputs.any { it.type == AudioDeviceInfo.TYPE_BLE_BROADCAST }) {
            return RoutePolicy(
                RouteClass.BLUETOOTH_LE_BROADCAST,
                "Bluetooth LE broadcast",
                "Bluetooth LE broadcast is treated as playback-only until validated.",
                false,
                false,
                false,
                "Bluetooth LE broadcast is not used for live microphone monitoring.",
                "Bluetooth LE broadcast is not used for amplified live assist.",
            )
        }
        outputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO }?.let {
            return RoutePolicy(
                RouteClass.BLUETOOTH_CLASSIC,
                "Bluetooth headset",
                "Classic Bluetooth is fine for calls and media, but live assist is blocked due to latency.",
                false,
                false,
                false,
                "Classic Bluetooth is not recommended for live microphone monitoring.",
                "Classic Bluetooth is not recommended for amplified live assist.",
            )
        }
        if (outputs.any { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }) {
            return RoutePolicy(
                RouteClass.BUILT_IN_SPEAKER,
                "Built-in speaker",
                "Built-in speaker can be used for fallback monitoring, but not for amplified live assist.",
                false,
                true,
                false,
                "Built-in speaker monitoring is allowed only as a fallback.",
                "Built-in speaker is not suitable for amplified live assist.",
            )
        }
        return RoutePolicy(
            RouteClass.UNKNOWN,
            "Unknown output route",
            "Route could not be classified. Wired output is still recommended.",
            false,
            false,
            false,
            "Unknown routes are not used for live monitoring until classified.",
            "Unknown routes are not used for amplified live assist until classified.",
        )
    }

    private fun errorState(message: String): AudioEngineState =
        AudioEngineState(
            captureState = AudioCaptureState.ERROR,
            microphonePermissionGranted = mutableState.value.microphonePermissionGranted,
            routeClass = currentRoutePolicy().routeClass,
            routeLabel = currentRoutePolicy().routeLabel,
            routePolicyLabel = currentRoutePolicy().policyLabel,
            liveAssistAllowed = currentRoutePolicy().liveAssistAllowed,
            monitorAllowed = currentRoutePolicy().monitorAllowed,
            amplifyAllowed = currentRoutePolicy().amplifyAllowed,
            monitorPolicyLabel = currentRoutePolicy().monitorPolicyLabel,
            amplifyPolicyLabel = currentRoutePolicy().amplifyPolicyLabel,
            backendLabel = "Oboe",
            statusText = message,
        )
}
