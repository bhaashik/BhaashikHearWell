package org.bhaashik.hearwell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.bhaashik.hearwell.audio.AudioCaptureState
import org.bhaashik.hearwell.audio.AudioEngineMode
import org.bhaashik.hearwell.audio.AudioEngineState
import org.bhaashik.hearwell.model.ComfortCalibration
import org.bhaashik.hearwell.model.ControlMode
import org.bhaashik.hearwell.model.EarThresholds
import org.bhaashik.hearwell.model.FittingSource
import org.bhaashik.hearwell.model.HearingProfile
import org.bhaashik.hearwell.model.ListeningExperience
import org.bhaashik.hearwell.model.ResultSource
import org.bhaashik.hearwell.model.RetestReason
import org.bhaashik.hearwell.model.RouteRecommendation
import org.bhaashik.hearwell.model.RouteClass
import org.bhaashik.hearwell.model.PreferredRouteWarning
import org.bhaashik.hearwell.model.RigMismatchWarning
import org.bhaashik.hearwell.model.SelfTestResult
import org.bhaashik.hearwell.model.TestBand
import org.bhaashik.hearwell.model.TransducerType
import org.bhaashik.hearwell.model.displayLabel
import org.bhaashik.hearwell.model.interfaceDeviceLabel
import org.bhaashik.hearwell.model.micLabel
import org.bhaashik.hearwell.model.outputDeviceLabel
import org.bhaashik.hearwell.model.phoneLabel
import org.bhaashik.hearwell.ui.theme.BhaashikHearWellTheme

internal data class ModeCard(
    val title: String,
    val description: String,
)

@Composable
internal fun HeroCard(
    title: String,
    body: String,
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.tertiaryContainer,
                        ),
                    ),
                )
                .padding(24.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
internal fun EmulatorBannerCard(
    onResetDemoData: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Emulator demo mode",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "This build is using a simulated audio path and seeded demo data so the fitting, route, and reporting flows can be tested in an Android emulator.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(
                onClick = onResetDemoData,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Reset demo data")
            }
        }
    }
}

@Composable
internal fun EngineCard(
    state: AudioEngineState,
    onStartMonitor: () -> Unit,
    onStartAmplify: () -> Unit,
    onStopEngine: () -> Unit,
    monitorRecommendation: RouteRecommendation? = null,
    amplifyRecommendation: RouteRecommendation? = null,
    preferredMonitorWarning: PreferredRouteWarning? = null,
    preferredAmplifyWarning: PreferredRouteWarning? = null,
    rigMonitorWarning: RigMismatchWarning? = null,
    rigAmplifyWarning: RigMismatchWarning? = null,
    requiresPreferredMonitorOverride: Boolean = false,
    requiresPreferredAmplifyOverride: Boolean = false,
    onConfirmPreferredMonitorOverride: (() -> Unit)? = null,
    onConfirmPreferredAmplifyOverride: (() -> Unit)? = null,
) {
    InputCard {
        SectionTitle(
            title = "Audio engine",
            body = state.statusText,
        )
        StatusBadge(
            label = "Current mode",
            value = when (state.captureState) {
                AudioCaptureState.NEEDS_PERMISSION -> "Permission needed"
                AudioCaptureState.ERROR -> "Error"
                else -> when (state.mode) {
                    AudioEngineMode.OFF -> "Off"
                    AudioEngineMode.MONITOR -> "Monitor"
                    AudioEngineMode.AMPLIFY -> "Amplify"
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        monitorRecommendation?.let { recommendation ->
            StatusBadge(
                label = "Monitor recommendation",
                value = recommendation.label,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = recommendation.detail,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        amplifyRecommendation?.let { recommendation ->
            StatusBadge(
                label = "Amplify recommendation",
                value = recommendation.label,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = recommendation.detail,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        preferredMonitorWarning?.let { warning ->
            StatusBadge(
                label = warning.title,
                value = "Switch recommended",
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = warning.detail,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = warning.actionHint,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (requiresPreferredMonitorOverride && onConfirmPreferredMonitorOverride != null) {
                OutlinedButton(
                    onClick = onConfirmPreferredMonitorOverride,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Start monitor anyway")
                }
            }
        }
        preferredAmplifyWarning?.let { warning ->
            StatusBadge(
                label = warning.title,
                value = "Switch recommended",
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = warning.detail,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = warning.actionHint,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (requiresPreferredAmplifyOverride && onConfirmPreferredAmplifyOverride != null) {
                OutlinedButton(
                    onClick = onConfirmPreferredAmplifyOverride,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Start live assist anyway")
                }
            }
        }
        rigMonitorWarning?.let { warning ->
            StatusBadge(
                label = warning.title,
                value = "Fallback path",
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = warning.detail,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = warning.actionHint,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        rigAmplifyWarning?.let { warning ->
            StatusBadge(
                label = warning.title,
                value = "Fallback path",
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = warning.detail,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = warning.actionHint,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.isRunning) {
                Button(
                    onClick = onStopEngine,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Stop engine")
                }
                OutlinedButton(
                    onClick = if (state.mode == AudioEngineMode.MONITOR) onStartAmplify else onStartMonitor,
                    enabled = state.microphonePermissionGranted,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (state.mode == AudioEngineMode.MONITOR) "Switch to amplify" else "Switch to monitor")
                }
            } else {
                OutlinedButton(
                    onClick = onStartMonitor,
                    enabled = state.microphonePermissionGranted,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (state.microphonePermissionGranted) "Start monitor" else "Allow microphone")
                }
                Button(
                    onClick = onStartAmplify,
                    enabled = state.microphonePermissionGranted,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (state.microphonePermissionGranted) "Start amplify" else "Allow microphone")
                }
            }
        }
        Text(
            text = if (state.microphonePermissionGranted) {
                "Preset: ${state.presetLabel} • Input: ${state.inputRouteLabel} • Output: ${state.routeLabel} • Latency: ${state.latencyMs} ms"
            } else {
                "Grant microphone access to expose preview and amplification states."
            },
            style = MaterialTheme.typography.bodyMedium,
        )
        if (state.microphonePermissionGranted) {
            Text(
                text = state.routePolicyLabel,
                style = MaterialTheme.typography.bodyMedium,
            )
            FactLine("Input route", state.inputRouteLabel)
            FactLine("Output route", state.routeLabel)
            FactLine("Monitor route", if (state.monitorAllowed) "Allowed" else "Blocked")
            Text(
                text = state.monitorPolicyLabel,
                style = MaterialTheme.typography.bodyMedium,
            )
            FactLine("Amplify route", if (state.amplifyAllowed) "Allowed" else "Blocked")
            Text(
                text = state.amplifyPolicyLabel,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "Backend: ${state.backendLabel} • Sample rate: ${state.sampleRateHz} Hz • Burst: ${state.framesPerBurst} • Xruns: ${state.xRunCount}",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = state.processingSummary,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = state.tuningSummary,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        LevelMeter("Input level", state.inputLevelPercent)
        LevelMeter("Output level", state.outputLevelPercent)
    }
}

@Composable
internal fun QuickActionsCard(
    onOpenProfile: () -> Unit,
    onOpenSelfTest: () -> Unit,
) {
    InputCard {
        SectionTitle(
            title = "Next actions",
            body = "Profile details and the guided self-test are now separate flows instead of placeholders.",
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = onOpenProfile,
                modifier = Modifier.weight(1f),
            ) {
                Text("View profile")
            }
            Button(
                onClick = onOpenSelfTest,
                modifier = Modifier.weight(1f),
            ) {
                Text("Run self-test")
            }
        }
    }
}

@Composable
internal fun ProfileFactsCard(profile: HearingProfile) {
    InputCard {
        SectionTitle(
            title = "Profile facts",
            body = "This summary is derived from onboarding and the latest test result stored on device.",
        )
        FactLine("Experience", experienceLabel(profile.listeningExperience))
        FactLine("Fitting source", sourceLabel(profile.fittingSource))
        FactLine("Preferred mode", modeLabel(profile.preferredMode))
        FactLine("Self-test", if (profile.selfTestResult == null) "Not completed yet" else "Completed")
        FactLine("Preferred monitor", profile.preferredMonitorRouteClass?.let(::preferredRouteClassLabel) ?: "Not selected")
        FactLine("Preferred amplify", profile.preferredAmplifyRouteClass?.let(::preferredRouteClassLabel) ?: "Not selected")
        profile.testRigPreset?.let { preset ->
            FactLine("Test rig", preset.displayLabel())
            FactLine("Phone", preset.phoneLabel())
            FactLine("Mic path", preset.micLabel())
            FactLine("Output", preset.outputDeviceLabel())
            FactLine("Interface", preset.interfaceDeviceLabel())
        }
        FactLine("Route validations", profile.routeValidationHistory.size.toString())
    }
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

@Composable
internal fun SelfTestSummaryCard(result: SelfTestResult?) {
    InputCard {
        SectionTitle(
            title = "Guided self-test result",
            body = if (result == null) {
                "No self-test result is stored yet."
            } else {
                "This band-aware profile now informs the live gain stage and future tuning screens."
            },
        )
        if (result == null) {
            Text(
                text = "Run the self-test to estimate per-band thresholds for both ears and a starting speech-focus recommendation.",
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            FactLine("Left ear average", "${result.leftEar.average()}/100")
            FactLine("Right ear average", "${result.rightEar.average()}/100")
            FactLine("Comfort baseline", "${result.calibration.comfortLevel}/100")
            listOf(TestBand.LOW_250, TestBand.LOW_500, TestBand.MID_1000, TestBand.PRESENCE_2000, TestBand.SPEECH_4000, TestBand.BRILLIANCE_6000)
                .forEach { band ->
                    FactLine("${band.hzLabel} boost", "+${result.bandBoostDb(band)} dB")
                }
            FactLine("Speech focus", "${result.speechFocus}/100")
            FactLine("Suggested boost", "+${result.recommendedBoostDb} dB")
            FactLine("Confidence", "${result.sessionConfidenceLabel()} (${result.sessionConfidenceScore()}/100)")
            FactLine("Transducer", transducerLabel(result.transducerType))
            FactLine("Operator", result.operatorName.ifBlank { "Self-administered" })
            FactLine("Quiet room", if (result.quietEnvironmentConfirmed) "Yes" else "No")
        }
    }
}

@Composable
internal fun SliderField(
    label: String,
    value: Float,
    helper: String,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..100f,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "$label: ${value.toInt()}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
        )
        Text(
            text = helper,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
internal fun LevelMeter(
    label: String,
    value: Int,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "$value%",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        LinearProgressIndicator(
            progress = { value / 100f },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun SectionTitle(
    title: String,
    body: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.82f),
        )
    }
}

@Composable
internal fun ModeCardView(mode: ModeCard) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = mode.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = mode.description,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
internal fun InputCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
    }
}

@Composable
internal fun <T> SelectCard(
    title: String,
    body: String,
    options: List<T>,
    selected: T,
    labelFor: (T) -> String,
    descriptionFor: (T) -> String,
    onSelected: (T) -> Unit,
) {
    InputCard {
        SectionTitle(title = title, body = body)
        options.forEach { option ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = if (option == selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                onClick = { onSelected(option) },
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = labelFor(option),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        FilterChip(
                            selected = option == selected,
                            onClick = { onSelected(option) },
                            label = { Text(if (option == selected) "Selected" else "Choose") },
                        )
                    }
                    Text(
                        text = descriptionFor(option),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
internal fun FactLine(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
internal fun StatusBadge(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HearWellPreview() {
    BhaashikHearWellTheme {
        DashboardScreen(
            profile = HearingProfile(
                displayName = "Meera",
                listeningExperience = ListeningExperience.FIRST_TIME,
                fittingSource = FittingSource.SELF_TEST,
                preferredMode = ControlMode.ADVANCED,
                selfTestResult = SelfTestResult(
                    resultSource = ResultSource.SELF_TEST,
                    calibration = ComfortCalibration(comfortLevel = 28),
                    leftEar = EarThresholds(30, 34, 42, 54, 58, 62),
                    rightEar = EarThresholds(28, 31, 39, 48, 52, 56),
                    speechFocus = 72,
                    recommendedBoostDb = 5,
                    transducerType = TransducerType.WIRED_EARPHONES,
                    retestReason = RetestReason.PERIODIC_CHECK,
                    retestReasonNote = "Routine follow-up after two weeks of daily use",
                    ambientNoiseNote = "Quiet room with ceiling fan at low speed",
                    operatorName = "Self",
                    quietEnvironmentConfirmed = true,
                    wiredDevicePreferred = true,
                    bluetoothDspDisabled = true,
                    testedAtEpochMillis = 1_742_500_000_000,
                    schemaVersion = 2,
                ),
            ),
            audioEngineState = AudioEngineState(
                isRunning = true,
                mode = AudioEngineMode.AMPLIFY,
                captureState = AudioCaptureState.CAPTURING,
                microphonePermissionGranted = true,
                presetLabel = "Adaptive clarity",
                routeLabel = "Speech-weighted monitor",
                routePolicyLabel = "Bluetooth LE route allows live assist, but latency should still be validated on-device.",
                liveAssistAllowed = true,
                backendLabel = "Oboe",
                processingSummary = "Prototype chain: 6-band EQ -> WDRC -> limiter | Bands 250=2 dB, 500=3 dB, 1k=4 dB, 2k=6 dB, 4k=7 dB, 6k=8 dB",
                tuningSummary = "Threshold 26% full-scale | Ratio 2.4:1 | Ceiling 78% full-scale",
                latencyMs = 52,
                sampleRateHz = 48_000,
                framesPerBurst = 192,
                xRunCount = 0,
                inputLevelPercent = 41,
                outputLevelPercent = 57,
                statusText = "Running simulated speech-first amplification.",
            ),
            isEmulator = false,
            onOpenProfile = {},
            onOpenSelfTest = {},
            onResetEmulatorDemoData = {},
            onStartMonitor = {},
            onStartAmplify = {},
            onStopAudioEngine = {},
        )
    }
}
