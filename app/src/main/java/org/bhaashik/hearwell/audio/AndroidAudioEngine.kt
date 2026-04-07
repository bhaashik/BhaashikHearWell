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
    private data class InputRoute(
        val routeClass: RouteClass,
        val routeLabel: String,
    )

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

        val inputRoute = currentInputRoute()
        val outputRoute = currentRoutePolicy()
        mutableState.value = mutableState.value.copy(
            microphonePermissionGranted = true,
            captureState = if (mutableState.value.isRunning) AudioCaptureState.CAPTURING else AudioCaptureState.READY,
            inputRouteClass = inputRoute.routeClass,
            inputRouteLabel = inputRoute.routeLabel,
            routeClass = outputRoute.routeClass,
            routeLabel = outputRoute.routeLabel,
            routePolicyLabel = outputRoute.policyLabel,
            liveAssistAllowed = outputRoute.liveAssistAllowed,
            monitorAllowed = outputRoute.monitorAllowed,
            amplifyAllowed = outputRoute.amplifyAllowed,
            monitorPolicyLabel = outputRoute.monitorPolicyLabel,
            amplifyPolicyLabel = outputRoute.amplifyPolicyLabel,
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
            audioProcessingProfileFor(profile),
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
        val inputRoute = currentInputRoute()
        val allowed = when (mode) {
            AudioEngineMode.MONITOR -> routePolicy.monitorAllowed
            AudioEngineMode.AMPLIFY -> routePolicy.amplifyAllowed
            AudioEngineMode.OFF -> false
        }
        if (!allowed) {
            mutableState.value = AudioEngineState(
                captureState = AudioCaptureState.READY,
                microphonePermissionGranted = true,
                inputRouteClass = inputRoute.routeClass,
                inputRouteLabel = inputRoute.routeLabel,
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
        val inputRoute = currentInputRoute()
        stopPipeline()
        mutableState.value = mutableState.value.copy(
            isRunning = false,
            mode = AudioEngineMode.OFF,
            captureState = if (mutableState.value.microphonePermissionGranted) AudioCaptureState.READY else AudioCaptureState.NEEDS_PERMISSION,
            inputRouteClass = inputRoute.routeClass,
            inputRouteLabel = inputRoute.routeLabel,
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
            audioProcessingProfileFor(profile),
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
        val processingProfile = audioProcessingProfileFor(profile)
        val started = nativeBridge.start(
            mode,
            processingProfile,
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
        val processingProfile = audioProcessingProfileFor(profile)
        val inputRoute = currentInputRoute()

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
            presetLabel = processingProfile.presetLabel,
            inputRouteClass = inputRoute.routeClass,
            inputRouteLabel = inputRoute.routeLabel,
            routeClass = routePolicy.routeClass,
            routeLabel = routePolicy.routeLabel,
            routePolicyLabel = routePolicy.policyLabel,
            liveAssistAllowed = routePolicy.liveAssistAllowed,
            monitorAllowed = routePolicy.monitorAllowed,
            amplifyAllowed = routePolicy.amplifyAllowed,
            monitorPolicyLabel = routePolicy.monitorPolicyLabel,
            amplifyPolicyLabel = routePolicy.amplifyPolicyLabel,
            backendLabel = snapshot.backendLabel,
            processingSummary = processingProfile.processingSummary,
            tuningSummary = processingProfile.tuningSummary,
            latencyMs = snapshot.latencyMs,
            sampleRateHz = snapshot.sampleRateHz,
            framesPerBurst = snapshot.framesPerBurst,
            xRunCount = snapshot.xRunCount,
            inputLevelPercent = snapshot.inputLevelPercent,
            outputLevelPercent = snapshot.outputLevelPercent,
            statusText = statusFor(currentMode, processingProfile, routePolicy, snapshot.statusMessage),
        )
    }

    private fun statusFor(
        mode: AudioEngineMode,
        processingProfile: AudioProcessingProfile,
        routePolicy: RoutePolicy,
        nativeStatus: String,
    ): String {
        val baseText = when (mode) {
            AudioEngineMode.OFF -> "Engine idle until listening starts."
            AudioEngineMode.MONITOR -> "${processingProfile.monitorStatusText} Output: ${routePolicy.routeLabel}."
            AudioEngineMode.AMPLIFY -> "${processingProfile.amplifyStatusText} Output: ${routePolicy.routeLabel}."
        }
        val policyText = if (routePolicy.liveAssistAllowed) routePolicy.policyLabel else " ${routePolicy.policyLabel}"
        val withPolicy = if (nativeStatus.isBlank()) "$baseText $policyText" else "$baseText $nativeStatus $policyText"
        return withPolicy.trim()
    }

    private fun currentInputRoute(): InputRoute {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val inputs = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
        inputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET }?.let {
            return InputRoute(RouteClass.WIRED, "Wired headset mic")
        }
        inputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_USB_HEADSET }?.let {
            return InputRoute(RouteClass.USB_HEADSET, "USB headset mic")
        }
        inputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_ACCESSORY }?.let {
            return InputRoute(RouteClass.USB_DAC, "USB audio input")
        }
        outputsFirstBluetoothInput(inputs)?.let { inputRoute ->
            return inputRoute
        }
        inputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_MIC }?.let {
            return InputRoute(RouteClass.BUILT_IN_MIC, "Built-in mic")
        }
        return InputRoute(RouteClass.UNKNOWN, "Unknown input route")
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

    private fun outputsFirstBluetoothInput(inputs: Array<AudioDeviceInfo>): InputRoute? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && inputs.any { it.type == AudioDeviceInfo.TYPE_BLE_HEADSET }) {
            return InputRoute(RouteClass.BLUETOOTH_LE_HEADSET, "Bluetooth LE mic")
        }
        inputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO }?.let {
            return InputRoute(RouteClass.BLUETOOTH_CLASSIC, "Bluetooth mic")
        }
        return null
    }

    private fun errorState(message: String): AudioEngineState =
        AudioEngineState(
            captureState = AudioCaptureState.ERROR,
            microphonePermissionGranted = mutableState.value.microphonePermissionGranted,
            inputRouteClass = currentInputRoute().routeClass,
            inputRouteLabel = currentInputRoute().routeLabel,
            routeClass = currentRoutePolicy().routeClass,
            routeLabel = currentRoutePolicy().routeLabel,
            routePolicyLabel = currentRoutePolicy().policyLabel,
            liveAssistAllowed = currentRoutePolicy().liveAssistAllowed,
            monitorAllowed = currentRoutePolicy().monitorAllowed,
            amplifyAllowed = currentRoutePolicy().amplifyAllowed,
            monitorPolicyLabel = currentRoutePolicy().monitorPolicyLabel,
            amplifyPolicyLabel = currentRoutePolicy().amplifyPolicyLabel,
            backendLabel = "Oboe",
            processingSummary = mutableState.value.processingSummary,
            tuningSummary = mutableState.value.tuningSummary,
            statusText = message,
        )
}
