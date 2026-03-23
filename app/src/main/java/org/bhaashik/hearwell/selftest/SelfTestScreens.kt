package org.bhaashik.hearwell.selftest

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.bhaashik.hearwell.FactLine
import org.bhaashik.hearwell.HeroCard
import org.bhaashik.hearwell.InputCard
import org.bhaashik.hearwell.retestReasonLabel
import org.bhaashik.hearwell.SectionTitle
import org.bhaashik.hearwell.SelectCard
import org.bhaashik.hearwell.SliderField
import org.bhaashik.hearwell.transducerLabel
import org.bhaashik.hearwell.audio.TonePlaybackState
import org.bhaashik.hearwell.model.ComfortCalibration
import org.bhaashik.hearwell.model.HearingProfile
import org.bhaashik.hearwell.model.RetestReason
import org.bhaashik.hearwell.model.SelfTestResult
import org.bhaashik.hearwell.model.TestBand
import org.bhaashik.hearwell.model.TransducerType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun SelfTestScreen(
    profile: HearingProfile,
    draft: SelfTestDraft,
    seedDraft: SelfTestDraft?,
    tonePlaybackState: TonePlaybackState,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onComfortChange: (Float) -> Unit,
    onBandChange: (Float) -> Unit,
    onSpeechChange: (Float) -> Unit,
    onPlayTone: () -> Unit,
) {
    val progress = (draft.step + 1) / draft.totalSteps.toFloat()
    val isCalibrationStep = draft.step == 0
    val isSpeechStep = draft.step == draft.totalSteps - 1
    val bandIndex = ((draft.step - 1) / 2).coerceAtLeast(0).coerceAtMost(draft.bands.lastIndex)
    val band = draft.bands[bandIndex]
    val isLeftEarStep = draft.step % 2 == 1
    val title = when {
        isCalibrationStep -> "Step 1: Comfort calibration"
        isSpeechStep -> "Step ${draft.totalSteps}: Speech focus preference"
        isLeftEarStep -> "Step ${draft.step + 1}: Left ear ${band.hzLabel}"
        else -> "Step ${draft.step + 1}: Right ear ${band.hzLabel}"
    }
    val body = when {
        isCalibrationStep -> "Start by setting a reference loudness that is clearly audible but still comfortable. Later thresholds will be clamped against this baseline."
        isSpeechStep -> "Choose how strongly the app should prioritize speech clarity over a more natural ambient sound balance."
        isLeftEarStep -> "Estimate the softest tone you can comfortably detect around ${band.hzLabel} in the left ear. Higher values imply more hearing support is needed."
        else -> "Estimate the softest tone you can comfortably detect around ${band.hzLabel} in the right ear. Higher values imply more hearing support is needed."
    }
    val currentBandValue = if (isLeftEarStep) draft.leftEar.forBand(band).toFloat() else draft.rightEar.forBand(band).toFloat()
    val seedBandValue = if (seedDraft == null || isCalibrationStep || isSpeechStep) {
        null
    } else if (isLeftEarStep) {
        seedDraft.leftEar.forBand(band)
    } else {
        seedDraft.rightEar.forBand(band)
    }

    Scaffold { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                HeroCard(
                    title = "Guided self-test for ${profile.displayName}",
                    body = "This is a placeholder fitting flow, not a medical assessment. The goal is to shape a safer starting profile.",
                )
            }
            item {
                InputCard {
                    SectionTitle(title = title, body = body)
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (isCalibrationStep) {
                        Text(
                            text = "Use wired earphones if possible. Play the comfort reference tone and set the slider to the loudest level that still feels comfortable.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Button(
                            onClick = onPlayTone,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (tonePlaybackState.isPlaying) "Replaying comfort tone..." else "Play comfort tone")
                        }
                        Text(
                            text = tonePlaybackState.statusText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
                        )
                        SliderField(
                            label = "Comfort reference level",
                            value = draft.comfortLevel,
                            helper = "This becomes the baseline used to normalize later thresholds so saved values do not imply unsafe gain.",
                            onValueChange = onComfortChange,
                            valueRange = 10f..70f,
                        )
                        seedDraft?.let {
                            FactLine(
                                "Starting comfort",
                                "${it.comfortLevel.toInt()}/100 (${signedDelta(draft.comfortLevel.toInt() - it.comfortLevel.toInt())})",
                            )
                        }
                    } else if (isSpeechStep) {
                        SliderField(
                            label = "Speech focus priority",
                            value = draft.speechFocus,
                            helper = "Higher values push the profile toward stronger speech emphasis.",
                            onValueChange = onSpeechChange,
                        )
                        seedDraft?.let {
                            FactLine(
                                "Starting speech focus",
                                "${it.speechFocus.toInt()}/100 (${signedDelta(draft.speechFocus.toInt() - it.speechFocus.toInt())})",
                            )
                        }
                    } else {
                        Text(
                            text = "Use wired earphones if possible. Play the test tone for this band, then move the slider toward the point where it becomes just audible.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Button(
                            onClick = onPlayTone,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (tonePlaybackState.isPlaying) "Replaying tone..." else "Play test tone")
                        }
                        Text(
                            text = tonePlaybackState.statusText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
                        )
                        SliderField(
                            label = "${if (isLeftEarStep) "Left" else "Right"} ear threshold at ${band.hzLabel}",
                            value = currentBandValue,
                            helper = "Higher values represent softer sounds being harder to detect, so the future fitting should add more gain in this band.",
                            onValueChange = onBandChange,
                        )
                        seedBandValue?.let { startingValue ->
                            FactLine(
                                "Starting threshold",
                                "$startingValue/100 (${signedDelta(currentBandValue.toInt() - startingValue)})",
                            )
                        }
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = if (draft.step == 0) onBack else onPrevious,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (draft.step == 0) "Cancel" else "Previous")
                    }
                    Button(
                        onClick = onNext,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (isSpeechStep) "Review results" else "Next")
                    }
                }
            }
        }
    }
}

@Composable
internal fun SelfTestReviewScreen(
    profile: HearingProfile,
    draft: SelfTestDraft,
    seedDraft: SelfTestDraft?,
    onBack: () -> Unit,
    onConfirm: () -> Unit,
    onComfortChange: (Float) -> Unit,
    onSpeechFocusChange: (Float) -> Unit,
    onBandChange: (Int, Boolean, Float) -> Unit,
    onTransducerTypeChange: (TransducerType) -> Unit,
    onRetestReasonChange: (RetestReason) -> Unit,
    onRetestReasonNoteChange: (String) -> Unit,
    onAmbientNoiseNoteChange: (String) -> Unit,
    onOperatorNameChange: (String) -> Unit,
    onQuietEnvironmentConfirmedChange: (Boolean) -> Unit,
    onWiredDevicePreferredChange: (Boolean) -> Unit,
    onBluetoothDspDisabledChange: (Boolean) -> Unit,
    onRevertEdits: () -> Unit,
    onDiscardDraft: () -> Unit,
) {
    val previousResult = profile.selfTestResult
    val previewResult = SelfTestResult(
        resultSource = draft.resultSource,
        calibration = ComfortCalibration(comfortLevel = draft.comfortLevel.toInt()),
        leftEar = draft.leftEar,
        rightEar = draft.rightEar,
        speechFocus = draft.speechFocus.toInt(),
        recommendedBoostDb = estimateRecommendedBoost(draft),
        transducerType = draft.transducerType,
        retestReason = draft.retestReason,
        retestReasonNote = draft.retestReasonNote.trim(),
        ambientNoiseNote = draft.ambientNoiseNote.trim(),
        operatorName = draft.operatorName.trim(),
        quietEnvironmentConfirmed = draft.quietEnvironmentConfirmed,
        wiredDevicePreferred = draft.wiredDevicePreferred,
        bluetoothDspDisabled = draft.bluetoothDspDisabled,
        testedAtEpochMillis = System.currentTimeMillis(),
        schemaVersion = 1,
    )
    val warnings = validationWarnings(previewResult) + qualityWarnings(draft)

    Scaffold { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                HeroCard(
                    title = "Review ${profile.displayName}'s self-test",
                    body = "Check the comfort baseline and per-band thresholds before they are saved into the profile.",
                )
            }
            item {
                InputCard {
                    SectionTitle(
                        title = "Review snapshot",
                        body = "This preview shows the current draft before normalization and persistence.",
                    )
                    FactLine("Comfort baseline", "${draft.comfortLevel.toInt()}/100")
                    FactLine("Left ear average", "${draft.leftEar.average()}/100")
                    FactLine("Right ear average", "${draft.rightEar.average()}/100")
                    FactLine("Speech focus", "${draft.speechFocus.toInt()}/100")
                    FactLine("Estimated boost", "+${previewResult.recommendedBoostDb} dB")
                    FactLine("Confidence", "${previewResult.sessionConfidenceLabel()} (${previewResult.sessionConfidenceScore()}/100)")
                    FactLine("Result version", "v${previewResult.schemaVersion}")
                    FactLine("Recorded at", formatTimestamp(previewResult.testedAtEpochMillis))
                    FactLine("Retest reason", retestReasonLabel(previewResult.retestReason))
                    FactLine("Transducer", transducerLabel(previewResult.transducerType))
                    FactLine("Operator", previewResult.operatorName.ifBlank { "Self-administered" })
                    FactLine("Quiet room", yesNo(previewResult.quietEnvironmentConfirmed))
                    FactLine("Wired preferred", yesNo(previewResult.wiredDevicePreferred))
                    FactLine("Bluetooth DSP off", yesNo(previewResult.bluetoothDspDisabled))
                    FactLine("500 Hz band", "${bandSummary(previewResult, TestBand.LOW_500)}")
                    FactLine("2 kHz band", "${bandSummary(previewResult, TestBand.PRESENCE_2000)}")
                    FactLine("4 kHz band", "${bandSummary(previewResult, TestBand.SPEECH_4000)}")
                    FactLine("Retest history", "${profile.selfTestHistory.size} older result(s)")
                }
            }
            if (previousResult != null) {
                item {
                    InputCard {
                        SectionTitle(
                            title = "Delta vs latest saved result",
                            body = "Use these differences to judge whether the retest is materially different from the previous saved profile.",
                        )
                        FactLine("Comfort delta", signedDelta(draft.comfortLevel.toInt() - previousResult.calibration.comfortLevel))
                        FactLine("Left avg delta", signedDelta(draft.leftEar.average() - previousResult.leftEar.average()))
                        FactLine("Right avg delta", signedDelta(draft.rightEar.average() - previousResult.rightEar.average()))
                        FactLine("Speech focus delta", signedDelta(draft.speechFocus.toInt() - previousResult.speechFocus))
                        FactLine("Boost delta", signedDelta(previewResult.recommendedBoostDb - previousResult.recommendedBoostDb))
                    }
                }
            }
            if (seedDraft != null) {
                item {
                    InputCard {
                        SectionTitle(
                            title = "Changes vs retest starting point",
                            body = "These deltas show how far the current retest draft has moved from the active result that was used to prefill this session.",
                        )
                        FactLine("Comfort delta", signedDelta(draft.comfortLevel.toInt() - seedDraft.comfortLevel.toInt()))
                        FactLine("Left avg delta", signedDelta(draft.leftEar.average() - seedDraft.leftEar.average()))
                        FactLine("Right avg delta", signedDelta(draft.rightEar.average() - seedDraft.rightEar.average()))
                        FactLine("Speech focus delta", signedDelta(draft.speechFocus.toInt() - seedDraft.speechFocus.toInt()))
                        FactLine("Quiet room changed", yesNo(draft.quietEnvironmentConfirmed != seedDraft.quietEnvironmentConfirmed))
                        FactLine("Wired preference changed", yesNo(draft.wiredDevicePreferred != seedDraft.wiredDevicePreferred))
                        FactLine("Bluetooth DSP flag changed", yesNo(draft.bluetoothDspDisabled != seedDraft.bluetoothDspDisabled))
                    }
                }
            }
            item {
                SelectCard(
                    title = "Session context",
                    body = "Capture how the test was run so exports and reports are more interpretable later.",
                    options = TransducerType.entries.toList(),
                    selected = draft.transducerType,
                    labelFor = ::transducerLabel,
                    descriptionFor = ::transducerDescription,
                    onSelected = onTransducerTypeChange,
                )
            }
            item {
                SelectCard(
                    title = "Retest reason",
                    body = "Record why this session is being run so later history and exports are easier to interpret.",
                    options = RetestReason.entries.toList(),
                    selected = draft.retestReason,
                    labelFor = ::retestReasonLabel,
                    descriptionFor = ::retestReasonDescription,
                    onSelected = onRetestReasonChange,
                )
            }
            item {
                InputCard {
                    SectionTitle(
                        title = "Operator and environment",
                        body = "These notes are optional but useful when results are reviewed by a clinician or caregiver.",
                    )
                    OutlinedTextField(
                        value = draft.retestReasonNote,
                        onValueChange = onRetestReasonNoteChange,
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 3,
                        label = { Text("Retest reason note") },
                        placeholder = { Text("Example: Switched to wired earphones after low-confidence Bluetooth session") },
                    )
                    OutlinedTextField(
                        value = draft.operatorName,
                        onValueChange = onOperatorNameChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Operator name") },
                        placeholder = { Text("Example: Self, Daughter, Audiology intern") },
                    )
                    OutlinedTextField(
                        value = draft.ambientNoiseNote,
                        onValueChange = onAmbientNoiseNoteChange,
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4,
                        label = { Text("Ambient noise note") },
                        placeholder = { Text("Example: Quiet bedroom, fan running, moderate street noise") },
                    )
                }
            }
            item {
                InputCard {
                    SectionTitle(
                        title = "Quality checklist",
                        body = "These checks do not block saving, but they help interpret how trustworthy the session conditions were.",
                    )
                    ChecklistRow(
                        label = "Quiet room confirmed",
                        checked = draft.quietEnvironmentConfirmed,
                        onCheckedChange = onQuietEnvironmentConfirmedChange,
                    )
                    ChecklistRow(
                        label = "Wired device preferred or used",
                        checked = draft.wiredDevicePreferred,
                        onCheckedChange = onWiredDevicePreferredChange,
                    )
                    ChecklistRow(
                        label = "Bluetooth DSP / sound effects disabled",
                        checked = draft.bluetoothDspDisabled,
                        onCheckedChange = onBluetoothDspDisabledChange,
                    )
                }
            }
            item {
                InputCard {
                    SectionTitle(
                        title = "Adjust before save",
                        body = "Use this screen to correct thresholds or comfort level before writing the result into the profile.",
                    )
                    SliderField(
                        label = "Comfort baseline",
                        value = draft.comfortLevel,
                        helper = "Higher values imply a louder reference tone remained comfortable.",
                        onValueChange = onComfortChange,
                        valueRange = 10f..70f,
                    )
                    SliderField(
                        label = "Speech focus",
                        value = draft.speechFocus,
                        helper = "Adjust speech emphasis before saving.",
                        onValueChange = onSpeechFocusChange,
                    )
                    draft.bands.forEachIndexed { index, band ->
                        SliderField(
                            label = "Left ${band.hzLabel}",
                            value = draft.leftEar.forBand(band).toFloat(),
                            helper = "Edit the left-ear threshold for ${band.hzLabel}.",
                            onValueChange = { onBandChange(index, true, it) },
                        )
                        SliderField(
                            label = "Right ${band.hzLabel}",
                            value = draft.rightEar.forBand(band).toFloat(),
                            helper = "Edit the right-ear threshold for ${band.hzLabel}.",
                            onValueChange = { onBandChange(index, false, it) },
                        )
                    }
                }
            }
            if (warnings.isNotEmpty()) {
                item {
                    InputCard {
                        SectionTitle(
                            title = "Warnings",
                            body = "These do not block saving, but they suggest the self-test may need another pass or audiologist review.",
                        )
                        warnings.forEach { warning ->
                            Text(
                                text = "- $warning",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Back to edit")
                    }
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Save to profile")
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onRevertEdits,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Revert edits")
                    }
                    OutlinedButton(
                        onClick = onDiscardDraft,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Discard retest")
                    }
                }
            }
        }
    }
}

private fun estimateRecommendedBoost(draft: SelfTestDraft): Int {
    val comfort = draft.comfortLevel.toInt()
    val average = (draft.leftEar.average() + draft.rightEar.average()) / 2
    return ((average - comfort) / 8).coerceIn(2, 12)
}

private fun bandSummary(
    result: SelfTestResult,
    band: TestBand,
): String = "${(result.leftEar.forBand(band) + result.rightEar.forBand(band)) / 2}/100, +${result.bandBoostDb(band)} dB"

private fun validationWarnings(result: SelfTestResult): List<String> {
    val warnings = mutableListOf<String>()
    val asymmetry = kotlin.math.abs(result.leftEar.average() - result.rightEar.average())
    if (asymmetry >= 18) {
        warnings += "Large left/right asymmetry detected (${asymmetry} points average difference)."
    }
    if (result.averageThreshold() >= 72) {
        warnings += "Average thresholds are very high; dedicated hearing-aid evaluation may be more appropriate."
    }
    if (result.recommendedBoostDb >= 10) {
        warnings += "Suggested boost is aggressive; re-check comfort calibration and tone audibility."
    }
    return warnings
}

private fun formatTimestamp(epochMillis: Long): String =
    SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date(epochMillis))

private fun signedDelta(value: Int): String = if (value >= 0) "+$value" else value.toString()

private fun transducerDescription(transducerType: TransducerType): String = when (transducerType) {
    TransducerType.WIRED_EARPHONES -> "Preferred baseline for a simple self-test because routing is predictable and latency is low."
    TransducerType.WIRED_HEADPHONES -> "Useful when earphones are uncomfortable, but seal and frequency response may differ."
    TransducerType.BLUETOOTH_EARPHONES -> "Can work, but codec processing and latency make results less controlled."
    TransducerType.PHONE_SPEAKER -> "Least reliable option for threshold work and most sensitive to room noise."
    TransducerType.OTHER -> "Use when the session used a different listening device or adaptor path."
}

private fun retestReasonDescription(retestReason: RetestReason): String = when (retestReason) {
    RetestReason.INITIAL_SETUP -> "Use when this is the first saved self-test for the profile."
    RetestReason.LOW_CONFIDENCE -> "Use when the previous session had weak test conditions or poor confidence."
    RetestReason.HEARING_CHANGED -> "Use when the listener reports a meaningful change in hearing or clarity."
    RetestReason.NEW_DEVICE -> "Use when earphones, adapters, or routing hardware changed."
    RetestReason.PERIODIC_CHECK -> "Use for planned follow-up retests without a specific concern."
    RetestReason.OTHER -> "Use when the retest was triggered by another reason that should be noted."
}

@Composable
private fun ChecklistRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        FilterChip(
            selected = checked,
            onClick = { onCheckedChange(!checked) },
            label = { Text(if (checked) "Yes" else "No") },
        )
    }
}

private fun qualityWarnings(draft: SelfTestDraft): List<String> {
    val warnings = mutableListOf<String>()
    if (!draft.quietEnvironmentConfirmed) {
        warnings += "Session was not confirmed in a quiet room; thresholds may be inflated by background noise."
    }
    if (!draft.wiredDevicePreferred) {
        warnings += "Session did not prefer a wired device; routing or latency may reduce repeatability."
    }
    if (!draft.bluetoothDspDisabled) {
        warnings += "Bluetooth DSP or sound effects were not confirmed off; processing may distort threshold results."
    }
    return warnings
}

private fun yesNo(value: Boolean): String = if (value) "Yes" else "No"
