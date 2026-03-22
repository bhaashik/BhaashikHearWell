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
import org.bhaashik.hearwell.model.RetestReason
import org.bhaashik.hearwell.model.SelfTestResult
import org.bhaashik.hearwell.model.TestBand
import org.bhaashik.hearwell.model.TransducerType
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
internal fun EngineCard(
    state: AudioEngineState,
    onToggleEngine: () -> Unit,
    onCycleMode: (() -> Unit)?,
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = onToggleEngine,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    when {
                        !state.microphonePermissionGranted -> "Allow microphone"
                        state.isRunning -> "Stop engine"
                        else -> "Start engine"
                    },
                )
            }
            if (onCycleMode != null) {
                OutlinedButton(
                    onClick = onCycleMode,
                    enabled = state.microphonePermissionGranted,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Cycle mode")
                }
            }
        }
        Text(
            text = if (state.microphonePermissionGranted) {
                "Preset: ${state.presetLabel} • Route: ${state.routeLabel} • Latency: ${state.latencyMs} ms"
            } else {
                "Grant microphone access to expose preview and amplification states."
            },
            style = MaterialTheme.typography.bodyMedium,
        )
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
    }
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
            FactLine("500 Hz boost", "+${result.bandBoostDb(TestBand.LOW_500)} dB")
            FactLine("2 kHz boost", "+${result.bandBoostDb(TestBand.PRESENCE_2000)} dB")
            FactLine("4 kHz boost", "+${result.bandBoostDb(TestBand.SPEECH_4000)} dB")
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
                    calibration = ComfortCalibration(comfortLevel = 28),
                    leftEar = EarThresholds(34, 42, 54, 58),
                    rightEar = EarThresholds(31, 39, 48, 52),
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
                    schemaVersion = 1,
                ),
            ),
            audioEngineState = AudioEngineState(
                isRunning = true,
                mode = AudioEngineMode.AMPLIFY,
                captureState = AudioCaptureState.CAPTURING,
                microphonePermissionGranted = true,
                presetLabel = "Adaptive clarity",
                routeLabel = "Speech-weighted monitor",
                latencyMs = 52,
                inputLevelPercent = 41,
                outputLevelPercent = 57,
                statusText = "Running simulated speech-first amplification.",
            ),
            onOpenProfile = {},
            onOpenSelfTest = {},
            onToggleAudioEngine = {},
            onCycleAudioEngineMode = {},
        )
    }
}
