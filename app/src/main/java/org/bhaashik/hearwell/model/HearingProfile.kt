package org.bhaashik.hearwell.model

enum class ListeningExperience {
    FIRST_TIME,
    USED_HEARING_AIDS,
    TECHNICAL_USER,
}

enum class FittingSource {
    SELF_TEST,
    MANUAL_AUDIOGRAM,
    AUDIOLOGIST,
    QUICK_START,
}

enum class ResultSource {
    SELF_TEST,
    MANUAL_AUDIOGRAM,
    AUDIOLOGIST,
}

enum class ControlMode {
    BASIC,
    ADVANCED,
    EXPERT,
}

enum class TestBand(
    val hzLabel: String,
) {
    LOW_250("250 Hz"),
    LOW_500("500 Hz"),
    MID_1000("1 kHz"),
    PRESENCE_2000("2 kHz"),
    SPEECH_4000("4 kHz"),
    BRILLIANCE_6000("6 kHz"),
}

enum class TransducerType {
    WIRED_EARPHONES,
    WIRED_HEADPHONES,
    BLUETOOTH_EARPHONES,
    PHONE_SPEAKER,
    OTHER,
}

enum class RetestReason {
    INITIAL_SETUP,
    LOW_CONFIDENCE,
    HEARING_CHANGED,
    NEW_DEVICE,
    PERIODIC_CHECK,
    OTHER,
}

enum class RouteClass {
    WIRED,
    USB_HEADSET,
    USB_DAC,
    BLUETOOTH_CLASSIC,
    BLUETOOTH_LE_HEADSET,
    BLUETOOTH_LE_BROADCAST,
    BUILT_IN_MIC,
    BUILT_IN_SPEAKER,
    UNKNOWN,
}

enum class TestRigPreset {
    PRIMARY_PORTABLE_DAC_WIRED_STACK,
}

data class EarThresholds(
    val low250: Int,
    val low500: Int,
    val mid1000: Int,
    val presence2000: Int,
    val speech4000: Int,
    val brilliance6000: Int,
) {
    fun average(): Int = (low250 + low500 + mid1000 + presence2000 + speech4000 + brilliance6000) / 6

    fun forBand(band: TestBand): Int = when (band) {
        TestBand.LOW_250 -> low250
        TestBand.LOW_500 -> low500
        TestBand.MID_1000 -> mid1000
        TestBand.PRESENCE_2000 -> presence2000
        TestBand.SPEECH_4000 -> speech4000
        TestBand.BRILLIANCE_6000 -> brilliance6000
    }

    fun withBand(
        band: TestBand,
        value: Int,
    ): EarThresholds = when (band) {
        TestBand.LOW_250 -> copy(low250 = value)
        TestBand.LOW_500 -> copy(low500 = value)
        TestBand.MID_1000 -> copy(mid1000 = value)
        TestBand.PRESENCE_2000 -> copy(presence2000 = value)
        TestBand.SPEECH_4000 -> copy(speech4000 = value)
        TestBand.BRILLIANCE_6000 -> copy(brilliance6000 = value)
    }
}

data class ComfortCalibration(
    val comfortLevel: Int,
)

data class SelfTestResult(
    val resultSource: ResultSource,
    val calibration: ComfortCalibration,
    val leftEar: EarThresholds,
    val rightEar: EarThresholds,
    val speechFocus: Int,
    val recommendedBoostDb: Int,
    val transducerType: TransducerType,
    val retestReason: RetestReason,
    val retestReasonNote: String,
    val ambientNoiseNote: String,
    val operatorName: String,
    val quietEnvironmentConfirmed: Boolean,
    val wiredDevicePreferred: Boolean,
    val bluetoothDspDisabled: Boolean,
    val testedAtEpochMillis: Long,
    val schemaVersion: Int,
) {
    fun averageThreshold(): Int = (leftEar.average() + rightEar.average()) / 2

    fun bandBoostDb(band: TestBand): Int {
        val bandAverage = (leftEar.forBand(band) + rightEar.forBand(band)) / 2
        return ((bandAverage - calibration.comfortLevel).coerceAtLeast(12) / 8).coerceIn(2, 12)
    }

    fun sessionConfidenceScore(): Int {
        var score = 40
        score += when (transducerType) {
            TransducerType.WIRED_EARPHONES -> 25
            TransducerType.WIRED_HEADPHONES -> 20
            TransducerType.BLUETOOTH_EARPHONES -> 8
            TransducerType.PHONE_SPEAKER -> 0
            TransducerType.OTHER -> 10
        }
        if (quietEnvironmentConfirmed) score += 15
        if (wiredDevicePreferred) score += 10
        if (bluetoothDspDisabled) score += 10
        return score.coerceIn(0, 100)
    }

    fun sessionConfidenceLabel(): String = when (sessionConfidenceScore()) {
        in 85..100 -> "High"
        in 65..84 -> "Moderate"
        else -> "Low"
    }
}

data class RouteValidationResult(
    val inputRouteClass: RouteClass,
    val inputRouteLabel: String,
    val routeClass: RouteClass,
    val validationScope: RouteValidationScope,
    val routeLabel: String,
    val outputRouteClass: RouteClass,
    val outputRouteLabel: String,
    val routePolicyLabel: String,
    val liveAssistAllowed: Boolean,
    val latencyMs: Int,
    val sampleRateHz: Int,
    val framesPerBurst: Int,
    val xRunCount: Int,
    val note: String,
    val testedAtEpochMillis: Long,
)

enum class RouteValidationScope {
    MONITOR,
    AMPLIFY,
    BOTH,
}

enum class RouteRecommendationStatus {
    VALIDATED_LIVE_ASSIST,
    CALLS_AND_MEDIA_ONLY,
    RETEST_NEEDED,
    VALIDATION_NEEDED,
}

enum class RouteRecommendationMode {
    MONITOR,
    AMPLIFY,
}

data class RouteRecommendation(
    val status: RouteRecommendationStatus,
    val label: String,
    val detail: String,
)

data class PreferredRouteWarning(
    val title: String,
    val detail: String,
    val actionHint: String,
)

data class RigMismatchWarning(
    val title: String,
    val detail: String,
    val actionHint: String,
)

data class HearingProfile(
    val displayName: String,
    val listeningExperience: ListeningExperience,
    val fittingSource: FittingSource,
    val preferredMode: ControlMode,
    val testRigPreset: TestRigPreset? = null,
    val preferredMonitorRouteClass: RouteClass? = null,
    val preferredAmplifyRouteClass: RouteClass? = null,
    val selfTestResult: SelfTestResult? = null,
    val selfTestHistory: List<SelfTestResult> = emptyList(),
    val routeValidationHistory: List<RouteValidationResult> = emptyList(),
)

fun TestRigPreset.displayLabel(): String = when (this) {
    TestRigPreset.PRIMARY_PORTABLE_DAC_WIRED_STACK -> "Primary wired mic + portable interface"
}

fun TestRigPreset.micLabel(): String = when (this) {
    TestRigPreset.PRIMARY_PORTABLE_DAC_WIRED_STACK -> "Maono AU-103 or another supported wired mic"
}

fun TestRigPreset.phoneLabel(): String = when (this) {
    TestRigPreset.PRIMARY_PORTABLE_DAC_WIRED_STACK -> "Current Android phone"
}

fun TestRigPreset.interfaceDeviceLabel(): String = when (this) {
    TestRigPreset.PRIMARY_PORTABLE_DAC_WIRED_STACK -> "FiiO X5 2nd Gen preferred, FiiO E10K secondary"
}

fun TestRigPreset.outputDeviceLabel(): String = when (this) {
    TestRigPreset.PRIMARY_PORTABLE_DAC_WIRED_STACK -> "Wired headphones"
}

fun TestRigPreset.preferredMonitorRouteClass(): RouteClass = when (this) {
    TestRigPreset.PRIMARY_PORTABLE_DAC_WIRED_STACK -> RouteClass.WIRED
}

fun TestRigPreset.preferredAmplifyRouteClass(): RouteClass = when (this) {
    TestRigPreset.PRIMARY_PORTABLE_DAC_WIRED_STACK -> RouteClass.USB_DAC
}

fun TestRigPreset.defaultTransducerType(): TransducerType = when (this) {
    TestRigPreset.PRIMARY_PORTABLE_DAC_WIRED_STACK -> TransducerType.WIRED_HEADPHONES
}

fun TestRigPreset.defaultOperatorName(): String = when (this) {
    TestRigPreset.PRIMARY_PORTABLE_DAC_WIRED_STACK -> "Primary portable rig"
}

fun TestRigPreset.defaultAmbientNoiseNote(): String = when (this) {
    TestRigPreset.PRIMARY_PORTABLE_DAC_WIRED_STACK ->
        "Primary rig: current Android phone with Maono AU-103 or another supported wired mic, wired headphones, and a validated portable interface path. Prefer FiiO X5 2nd Gen where feasible; use FiiO E10K only where power and USB behavior permit."
}

fun TestRigPreset.defaultRetestReasonNote(): String = when (this) {
    TestRigPreset.PRIMARY_PORTABLE_DAC_WIRED_STACK ->
        "Primary wired rig preset applied for a current Android phone, Maono AU-103 or another supported wired mic, wired headphones, and a validated portable interface path."
}

fun RouteValidationResult.toRecommendation(mode: RouteRecommendationMode): RouteRecommendation {
    val supportsMode = when (mode) {
        RouteRecommendationMode.MONITOR -> validationScope == RouteValidationScope.MONITOR || validationScope == RouteValidationScope.BOTH
        RouteRecommendationMode.AMPLIFY -> validationScope == RouteValidationScope.AMPLIFY || validationScope == RouteValidationScope.BOTH
    }
    if (!supportsMode) {
        return RouteRecommendation(
            status = RouteRecommendationStatus.VALIDATION_NEEDED,
            label = "Validation needed",
            detail = "${mode.label()} has not been validated on this route yet.",
        )
    }

    return when {
        liveAssistAllowed && latencyMs in 1..80 && xRunCount <= 2 -> RouteRecommendation(
            status = RouteRecommendationStatus.VALIDATED_LIVE_ASSIST,
            label = "Validated",
            detail = "Measured latency and stability look acceptable for ${mode.label()} on this route.",
        )
        !liveAssistAllowed || latencyMs >= 140 -> RouteRecommendation(
            status = RouteRecommendationStatus.CALLS_AND_MEDIA_ONLY,
            label = "Calls and media only",
            detail = "Use this route for calls and media. ${mode.label().replaceFirstChar { it.uppercase() }} should stay off on this path.",
        )
        else -> RouteRecommendation(
            status = RouteRecommendationStatus.RETEST_NEEDED,
            label = "Retest needed",
            detail = "${mode.label().replaceFirstChar { it.uppercase() }} may be usable, but latency or stability still needs another validation pass.",
        )
    }
}

fun HearingProfile.routeRecommendationFor(
    mode: RouteRecommendationMode,
    routeClass: RouteClass,
    routeLabel: String,
    liveAssistAllowed: Boolean,
): RouteRecommendation {
    val savedValidation = routeValidationHistory.firstOrNull { it.routeClass == routeClass }
        ?: routeValidationHistory.firstOrNull { it.routeLabel == routeLabel }
    if (savedValidation != null) return savedValidation.toRecommendation(mode)

    return if (liveAssistAllowed) {
        RouteRecommendation(
            status = RouteRecommendationStatus.VALIDATION_NEEDED,
            label = "Validation needed",
            detail = "This route is currently permitted for ${mode.label()}, but it has not been validated on this device yet.",
        )
    } else {
        RouteRecommendation(
            status = RouteRecommendationStatus.CALLS_AND_MEDIA_ONLY,
            label = "Calls and media only",
            detail = "Current policy blocks ${mode.label()} on this route. Keep it for calls or media playback.",
        )
    }
}

fun HearingProfile.preferredRouteWarningFor(
    mode: RouteRecommendationMode,
    currentRouteClass: RouteClass,
): PreferredRouteWarning? {
    val preferredRouteClass = when (mode) {
        RouteRecommendationMode.MONITOR -> preferredMonitorRouteClass
        RouteRecommendationMode.AMPLIFY -> preferredAmplifyRouteClass
    } ?: return null
    if (preferredRouteClass == currentRouteClass) return null

    return PreferredRouteWarning(
        title = "Off preferred ${mode.label()} route",
        detail = "Current output is ${preferredRouteClassLabel(currentRouteClass)}. Preferred ${mode.label()} route is ${preferredRouteClassLabel(preferredRouteClass)}. Switch hardware if you want the validated default path.",
        actionHint = preferredRouteActionHint(preferredRouteClass),
    )
}

private fun preferredRouteClassLabel(routeClass: RouteClass): String = when (routeClass) {
    RouteClass.WIRED -> "Wired"
    RouteClass.USB_HEADSET -> "USB headset"
    RouteClass.USB_DAC -> "USB DAC"
    RouteClass.BLUETOOTH_CLASSIC -> "Classic Bluetooth"
    RouteClass.BLUETOOTH_LE_HEADSET -> "Bluetooth LE headset"
    RouteClass.BLUETOOTH_LE_BROADCAST -> "Bluetooth LE broadcast"
    RouteClass.BUILT_IN_MIC -> "Built-in mic"
    RouteClass.BUILT_IN_SPEAKER -> "Built-in speaker"
    RouteClass.UNKNOWN -> "Unknown"
}

private fun preferredRouteActionHint(routeClass: RouteClass): String = when (routeClass) {
    RouteClass.WIRED -> "Plug in the validated wired earphones or headset."
    RouteClass.USB_HEADSET -> "Switch to the validated USB headset route."
    RouteClass.USB_DAC -> "Connect the validated USB DAC route."
    RouteClass.BLUETOOTH_CLASSIC -> "Use the paired classic Bluetooth route for calls or media, not live assist."
    RouteClass.BLUETOOTH_LE_HEADSET -> "Switch to the validated Bluetooth LE headset route."
    RouteClass.BLUETOOTH_LE_BROADCAST -> "Use the validated LE broadcast path only if playback-only behavior is intended."
    RouteClass.BUILT_IN_MIC -> "Move back to a wired or validated external mic route before relying on live assist."
    RouteClass.BUILT_IN_SPEAKER -> "Move back to the built-in speaker fallback route only if no validated headset route is available."
    RouteClass.UNKNOWN -> "Move to the previously validated route before relying on live assist."
}

private fun RouteRecommendationMode.label(): String = when (this) {
    RouteRecommendationMode.MONITOR -> "monitor"
    RouteRecommendationMode.AMPLIFY -> "amplify"
}

fun HearingProfile.primaryRigMismatchWarningFor(
    mode: RouteRecommendationMode,
    inputRouteClass: RouteClass,
    outputRouteClass: RouteClass,
): RigMismatchWarning? {
    val preset = testRigPreset ?: return null
    return when (preset) {
        TestRigPreset.PRIMARY_PORTABLE_DAC_WIRED_STACK -> {
            val inputMatchesPrimaryRig = inputRouteClass == RouteClass.WIRED ||
                inputRouteClass == RouteClass.USB_HEADSET ||
                inputRouteClass == RouteClass.USB_DAC
            val outputMatchesPrimaryRig = when (mode) {
                RouteRecommendationMode.MONITOR -> {
                    outputRouteClass == RouteClass.WIRED || outputRouteClass == RouteClass.USB_HEADSET
                }
                RouteRecommendationMode.AMPLIFY -> outputRouteClass == RouteClass.USB_DAC
            }
            when {
                !inputMatchesPrimaryRig && !outputMatchesPrimaryRig -> RigMismatchWarning(
                    title = "Primary rig mismatch",
                    detail = "Current input and output do not match the intended primary rig for ${mode.label()}. The app is currently on a fallback or partially supported path.",
                    actionHint = "Use a supported wired mic path and the intended ${if (mode == RouteRecommendationMode.AMPLIFY) "portable DAC/interface output" else "wired headphone output"} before relying on this mode.",
                )
                !inputMatchesPrimaryRig -> RigMismatchWarning(
                    title = "Input rig mismatch",
                    detail = "Current input does not match the intended primary rig for ${mode.label()}. The app is not currently using a supported external wired input path.",
                    actionHint = "Switch to Maono AU-103 or another supported wired mic path before relying on this mode.",
                )
                !outputMatchesPrimaryRig -> RigMismatchWarning(
                    title = "Output rig mismatch",
                    detail = "Current output does not match the intended primary rig for ${mode.label()}. The app is currently on a fallback or alternate output path.",
                    actionHint = if (mode == RouteRecommendationMode.AMPLIFY) {
                        "Switch to the validated portable DAC/interface output before relying on amplify."
                    } else {
                        "Switch to the validated wired headphone output before relying on monitor."
                    },
                )
                else -> null
            }
        }
    }
}
