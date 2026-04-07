package org.bhaashik.hearwell

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.bhaashik.hearwell.audio.AudioEngineState
import org.bhaashik.hearwell.audio.TonePlaybackState
import org.bhaashik.hearwell.model.ControlMode
import org.bhaashik.hearwell.model.FittingSource
import org.bhaashik.hearwell.model.SelfTestResult
import org.bhaashik.hearwell.model.HearingProfile
import org.bhaashik.hearwell.model.ListeningExperience
import org.bhaashik.hearwell.model.ResultSource
import org.bhaashik.hearwell.model.RetestReason
import org.bhaashik.hearwell.model.RouteRecommendation
import org.bhaashik.hearwell.model.RouteRecommendationMode
import org.bhaashik.hearwell.model.RouteClass
import org.bhaashik.hearwell.model.RouteValidationScope
import org.bhaashik.hearwell.model.RouteValidationResult
import org.bhaashik.hearwell.model.primaryRigMismatchWarningFor
import org.bhaashik.hearwell.model.preferredRouteWarningFor
import org.bhaashik.hearwell.model.TestBand
import org.bhaashik.hearwell.model.TestRigPreset
import org.bhaashik.hearwell.model.TransducerType
import org.bhaashik.hearwell.model.routeRecommendationFor
import org.bhaashik.hearwell.model.toRecommendation
import org.bhaashik.hearwell.selftest.SelfTestDraft
import org.bhaashik.hearwell.selftest.SelfTestReviewScreen
import org.bhaashik.hearwell.selftest.SelfTestScreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HearWellApp(
    uiState: HearWellUiState,
    onDisplayNameChange: (String) -> Unit,
    onExperienceChange: (ListeningExperience) -> Unit,
    onFittingSourceChange: (FittingSource) -> Unit,
    onPreferredModeChange: (ControlMode) -> Unit,
    onSaveOnboarding: () -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSelfTest: () -> Unit,
    onOpenManualAudiogram: () -> Unit,
    onRetestNow: () -> Unit,
    onOpenHistoryResult: (Int) -> Unit,
    onHistoryReasonFilterChange: (RetestReason?) -> Unit,
    onToggleHistoryLowConfidenceFilter: () -> Unit,
    onHistorySortChange: (HistorySort) -> Unit,
    onOpenLatestReport: () -> Unit,
    onOpenSelectedHistoryReport: () -> Unit,
    onCloseReport: () -> Unit,
    onRouteValidationNoteChange: (String) -> Unit,
    onSaveRouteValidation: () -> Unit,
    onSetPreferredMonitorRouteClass: (RouteClass) -> Unit,
    onSetPreferredAmplifyRouteClass: (RouteClass) -> Unit,
    onApplyPrimaryPortableRig: () -> Unit,
    onResetEmulatorDemoData: () -> Unit,
    onConfirmPreferredRouteOverride: (RouteRecommendationMode) -> Unit,
    onStartMonitor: () -> Unit,
    onStartAmplify: () -> Unit,
    onStopAudioEngine: () -> Unit,
    onShareSummary: (String) -> Unit,
    onShareCsvExport: (String, String) -> Unit,
    onShareJsonExport: (String, String) -> Unit,
    onToggleAudioEngine: () -> Unit,
    onCycleAudioEngineMode: () -> Unit,
    onComfortLevelChange: (Float) -> Unit,
    onSelfTestBandChange: (Float) -> Unit,
    onReviewBandChange: (Int, Boolean, Float) -> Unit,
    onSelfTestSpeechFocusChange: (Float) -> Unit,
    onResultSourceChange: (ResultSource) -> Unit,
    onSelfTestTransducerTypeChange: (TransducerType) -> Unit,
    onRetestReasonChange: (RetestReason) -> Unit,
    onRetestReasonNoteChange: (String) -> Unit,
    onSelfTestAmbientNoiseNoteChange: (String) -> Unit,
    onSelfTestOperatorNameChange: (String) -> Unit,
    onQuietEnvironmentConfirmedChange: (Boolean) -> Unit,
    onWiredDevicePreferredChange: (Boolean) -> Unit,
    onBluetoothDspDisabledChange: (Boolean) -> Unit,
    onPlaySelfTestTone: () -> Unit,
    onNextSelfTestStep: () -> Unit,
    onPreviousSelfTestStep: () -> Unit,
    onOpenSelfTestReview: () -> Unit,
    onBackFromSelfTestReview: () -> Unit,
    onDiscardManualAudiogramDraft: () -> Unit,
    onRevertReviewEdits: () -> Unit,
    onDiscardSelfTestDraft: () -> Unit,
    onPromoteHistoryResult: () -> Unit,
    onCompleteSelfTest: () -> Unit,
    onSaveManualAudiogram: () -> Unit,
) {
    when {
        uiState.isLoading -> LoadingScreen()
        uiState.shouldShowOnboarding -> OnboardingScreen(
            formState = uiState.onboardingForm,
            onDisplayNameChange = onDisplayNameChange,
            onExperienceChange = onExperienceChange,
            onFittingSourceChange = onFittingSourceChange,
            onPreferredModeChange = onPreferredModeChange,
            onSave = onSaveOnboarding,
        )
        uiState.savedProfile == null -> LoadingScreen()
        uiState.destination == AppDestination.PROFILE -> ProfileScreen(
            profile = uiState.savedProfile,
            audioEngineState = uiState.audioEngineState,
            isEmulator = uiState.isEmulator,
            onBack = onOpenDashboard,
            onRunSelfTest = onOpenSelfTest,
            onOpenManualAudiogram = onOpenManualAudiogram,
            onRetestNow = onRetestNow,
            onOpenHistoryResult = onOpenHistoryResult,
            historyControls = uiState.historyControls,
            onHistoryReasonFilterChange = onHistoryReasonFilterChange,
            onToggleHistoryLowConfidenceFilter = onToggleHistoryLowConfidenceFilter,
            onHistorySortChange = onHistorySortChange,
            routeValidationNote = uiState.routeValidationNote,
            preferredRouteOverrideMode = uiState.preferredRouteOverrideMode,
            onRouteValidationNoteChange = onRouteValidationNoteChange,
            onSaveRouteValidation = onSaveRouteValidation,
            onSetPreferredMonitorRouteClass = onSetPreferredMonitorRouteClass,
            onSetPreferredAmplifyRouteClass = onSetPreferredAmplifyRouteClass,
            onApplyPrimaryPortableRig = onApplyPrimaryPortableRig,
            onResetEmulatorDemoData = onResetEmulatorDemoData,
            onConfirmPreferredMonitorOverride = { onConfirmPreferredRouteOverride(RouteRecommendationMode.MONITOR) },
            onConfirmPreferredAmplifyOverride = { onConfirmPreferredRouteOverride(RouteRecommendationMode.AMPLIFY) },
            onStartMonitor = onStartMonitor,
            onStartAmplify = onStartAmplify,
            onStopAudioEngine = onStopAudioEngine,
            onOpenReport = onOpenLatestReport,
            onShareSummary = onShareSummary,
        )
        uiState.destination == AppDestination.HISTORY_DETAIL && uiState.selectedHistoryResult != null -> HistoryDetailScreen(
            profile = uiState.savedProfile,
            result = uiState.selectedHistoryResult,
            onBack = onOpenProfile,
            onPromote = onPromoteHistoryResult,
            onRetestNow = onRetestNow,
            onOpenReport = onOpenSelectedHistoryReport,
            onShareSummary = onShareSummary,
        )
        uiState.destination == AppDestination.REPORT && uiState.selectedReportResult != null -> ReportScreen(
            profile = uiState.savedProfile,
            result = uiState.selectedReportResult,
            isHistorical = uiState.reportUsesHistoricalSnapshot,
            onBack = onCloseReport,
            onShareSummary = onShareSummary,
            onShareCsvExport = onShareCsvExport,
            onShareJsonExport = onShareJsonExport,
        )
        uiState.destination == AppDestination.SELF_TEST -> SelfTestScreen(
            profile = uiState.savedProfile,
            draft = uiState.selfTestDraft,
            seedDraft = uiState.selfTestSeedDraft,
            tonePlaybackState = uiState.tonePlaybackState,
            onBack = if (uiState.selfTestDraft.step == 0) onOpenProfile else onPreviousSelfTestStep,
            onNext = if (uiState.selfTestDraft.step == uiState.selfTestDraft.totalSteps - 1) {
                onOpenSelfTestReview
            } else {
                onNextSelfTestStep
            },
            onPrevious = onPreviousSelfTestStep,
            onComfortChange = onComfortLevelChange,
            onBandChange = onSelfTestBandChange,
            onSpeechChange = onSelfTestSpeechFocusChange,
            onPlayTone = onPlaySelfTestTone,
        )
        uiState.destination == AppDestination.SELF_TEST_REVIEW -> SelfTestReviewScreen(
            profile = uiState.savedProfile,
            draft = uiState.selfTestDraft,
            seedDraft = uiState.selfTestSeedDraft,
            onBack = onBackFromSelfTestReview,
            onConfirm = onCompleteSelfTest,
            onComfortChange = onComfortLevelChange,
            onSpeechFocusChange = onSelfTestSpeechFocusChange,
            onBandChange = onReviewBandChange,
            onTransducerTypeChange = onSelfTestTransducerTypeChange,
            onRetestReasonChange = onRetestReasonChange,
            onRetestReasonNoteChange = onRetestReasonNoteChange,
            onAmbientNoiseNoteChange = onSelfTestAmbientNoiseNoteChange,
            onOperatorNameChange = onSelfTestOperatorNameChange,
            onQuietEnvironmentConfirmedChange = onQuietEnvironmentConfirmedChange,
            onWiredDevicePreferredChange = onWiredDevicePreferredChange,
            onBluetoothDspDisabledChange = onBluetoothDspDisabledChange,
            onRevertEdits = onRevertReviewEdits,
            onDiscardDraft = onDiscardSelfTestDraft,
        )
        uiState.destination == AppDestination.MANUAL_AUDIOGRAM -> ManualAudiogramScreen(
            profile = uiState.savedProfile,
            draft = uiState.selfTestDraft,
            onBack = onOpenProfile,
            onSourceChange = onResultSourceChange,
            onComfortChange = onComfortLevelChange,
            onBandChange = onReviewBandChange,
            onSpeechFocusChange = onSelfTestSpeechFocusChange,
            onTransducerTypeChange = onSelfTestTransducerTypeChange,
            onSave = onSaveManualAudiogram,
            onDiscard = onDiscardManualAudiogramDraft,
        )
        else -> DashboardScreen(
            profile = uiState.savedProfile,
            audioEngineState = uiState.audioEngineState,
            isEmulator = uiState.isEmulator,
            onOpenProfile = onOpenProfile,
            onOpenSelfTest = onOpenSelfTest,
            onResetEmulatorDemoData = onResetEmulatorDemoData,
            onStartMonitor = onStartMonitor,
            onStartAmplify = onStartAmplify,
            onStopAudioEngine = onStopAudioEngine,
        )
    }
}

@Composable
private fun LoadingScreen() {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(48.dp),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun OnboardingScreen(
    formState: OnboardingFormState,
    onDisplayNameChange: (String) -> Unit,
    onExperienceChange: (ListeningExperience) -> Unit,
    onFittingSourceChange: (FittingSource) -> Unit,
    onPreferredModeChange: (ControlMode) -> Unit,
    onSave: () -> Unit,
) {
    val canContinue = formState.displayName.trim().isNotEmpty()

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
                    title = "Set up your first listening profile",
                    body = "Start with a simple profile now. You can refine it later with a hearing self-test or audiologist thresholds.",
                )
            }
            item {
                InputCard {
                    SectionTitle(
                        title = "Who is this profile for?",
                        body = "Use a short name so the profile is easy to recognize on the device.",
                    )
                    OutlinedTextField(
                        value = formState.displayName,
                        onValueChange = onDisplayNameChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Profile name") },
                        placeholder = { Text("Example: Papa or Meera") },
                    )
                }
            }
            item {
                SelectCard(
                    title = "Listening experience",
                    body = "This sets the starting complexity of the app and how cautious the defaults should be.",
                    options = ListeningExperience.entries.toList(),
                    selected = formState.listeningExperience,
                    labelFor = ::experienceLabel,
                    descriptionFor = ::experienceDescription,
                    onSelected = onExperienceChange,
                )
            }
            item {
                SelectCard(
                    title = "How will you start fitting?",
                    body = "Choose the best available source of hearing information right now.",
                    options = FittingSource.entries.toList(),
                    selected = formState.fittingSource,
                    labelFor = ::sourceLabel,
                    descriptionFor = ::sourceDescription,
                    onSelected = onFittingSourceChange,
                )
            }
            item {
                SelectCard(
                    title = "Preferred control mode",
                    body = "You can change this later. The mode only affects the first version of the interface.",
                    options = ControlMode.entries.toList(),
                    selected = formState.preferredMode,
                    labelFor = ::modeLabel,
                    descriptionFor = ::modeDescription,
                    onSelected = onPreferredModeChange,
                )
            }
            item {
                Button(
                    onClick = onSave,
                    enabled = canContinue,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save profile and continue")
                }
            }
        }
    }
}

@Composable
internal fun DashboardScreen(
    profile: HearingProfile,
    audioEngineState: AudioEngineState,
    isEmulator: Boolean,
    onOpenProfile: () -> Unit,
    onOpenSelfTest: () -> Unit,
    onResetEmulatorDemoData: () -> Unit,
    onStartMonitor: () -> Unit,
    onStartAmplify: () -> Unit,
    onStopAudioEngine: () -> Unit,
) {
    val monitorRecommendation = profile.routeRecommendationFor(
        mode = RouteRecommendationMode.MONITOR,
        routeClass = audioEngineState.routeClass,
        routeLabel = audioEngineState.routeLabel,
        liveAssistAllowed = audioEngineState.monitorAllowed,
    )
    val amplifyRecommendation = profile.routeRecommendationFor(
        mode = RouteRecommendationMode.AMPLIFY,
        routeClass = audioEngineState.routeClass,
        routeLabel = audioEngineState.routeLabel,
        liveAssistAllowed = audioEngineState.amplifyAllowed,
    )
    val preferredMonitorWarning = profile.preferredRouteWarningFor(RouteRecommendationMode.MONITOR, audioEngineState.routeClass)
    val preferredAmplifyWarning = profile.preferredRouteWarningFor(RouteRecommendationMode.AMPLIFY, audioEngineState.routeClass)
    val rigMonitorWarning = profile.primaryRigMismatchWarningFor(
        mode = RouteRecommendationMode.MONITOR,
        inputRouteClass = audioEngineState.inputRouteClass,
        outputRouteClass = audioEngineState.routeClass,
    )
    val rigAmplifyWarning = profile.primaryRigMismatchWarningFor(
        mode = RouteRecommendationMode.AMPLIFY,
        inputRouteClass = audioEngineState.inputRouteClass,
        outputRouteClass = audioEngineState.routeClass,
    )
    val modes = listOf(
        ModeCard("Basic mode", "Large controls for volume, clarity boost, and environment presets."),
        ModeCard("Advanced mode", "Frequency shaping, compression tuning, and saved listening programs."),
        ModeCard("Expert mode", "Detailed parameters for technically confident users and clinicians."),
    )
    val activePlan = if (profile.selfTestResult == null) {
        "Run the guided self-test to generate a safer initial boost recommendation."
    } else {
        "Self-test is complete. Review profile details or start the simulated engine."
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
            if (isEmulator) {
                item {
                    EmulatorBannerCard(
                        onResetDemoData = onResetEmulatorDemoData,
                    )
                }
            }
            item {
                HeroCard(
                    title = "Ready for ${profile.displayName}",
                    body = "Current starting point: ${modeLabel(profile.preferredMode)} controls with ${experienceLabel(profile.listeningExperience).lowercase()} guidance and a ${sourceLabel(profile.fittingSource).lowercase()} fitting path.",
                )
            }
            item {
                EngineCard(
                    state = audioEngineState,
                    onStartMonitor = onStartMonitor,
                    onStartAmplify = onStartAmplify,
                    onStopEngine = onStopAudioEngine,
                    monitorRecommendation = monitorRecommendation,
                    amplifyRecommendation = amplifyRecommendation,
                    preferredMonitorWarning = preferredMonitorWarning,
                    preferredAmplifyWarning = preferredAmplifyWarning,
                    rigMonitorWarning = rigMonitorWarning,
                    rigAmplifyWarning = rigAmplifyWarning,
                    requiresPreferredMonitorOverride = false,
                    requiresPreferredAmplifyOverride = false,
                )
            }
            item {
                QuickActionsCard(
                    onOpenProfile = onOpenProfile,
                    onOpenSelfTest = onOpenSelfTest,
                )
            }
            item {
                SectionTitle(
                    title = "Next setup step",
                    body = activePlan,
                )
            }
            item {
                SelfTestSummaryCard(result = profile.selfTestResult)
            }
            items(modes) { mode ->
                ModeCardView(mode = mode)
            }
        }
    }
}

@Composable
private fun ProfileScreen(
    profile: HearingProfile,
    audioEngineState: AudioEngineState,
    isEmulator: Boolean,
    onBack: () -> Unit,
    onRunSelfTest: () -> Unit,
    onOpenManualAudiogram: () -> Unit,
    onRetestNow: () -> Unit,
    onOpenHistoryResult: (Int) -> Unit,
    historyControls: HistoryControlsState,
    onHistoryReasonFilterChange: (RetestReason?) -> Unit,
    onToggleHistoryLowConfidenceFilter: () -> Unit,
    onHistorySortChange: (HistorySort) -> Unit,
    routeValidationNote: String,
    preferredRouteOverrideMode: RouteRecommendationMode?,
    onRouteValidationNoteChange: (String) -> Unit,
    onSaveRouteValidation: () -> Unit,
    onSetPreferredMonitorRouteClass: (RouteClass) -> Unit,
    onSetPreferredAmplifyRouteClass: (RouteClass) -> Unit,
    onApplyPrimaryPortableRig: () -> Unit,
    onResetEmulatorDemoData: () -> Unit,
    onConfirmPreferredMonitorOverride: () -> Unit,
    onConfirmPreferredAmplifyOverride: () -> Unit,
    onOpenReport: () -> Unit,
    onShareSummary: (String) -> Unit,
    onStartMonitor: () -> Unit,
    onStartAmplify: () -> Unit,
    onStopAudioEngine: () -> Unit,
) {
    val monitorRecommendation = profile.routeRecommendationFor(
        mode = RouteRecommendationMode.MONITOR,
        routeClass = audioEngineState.routeClass,
        routeLabel = audioEngineState.routeLabel,
        liveAssistAllowed = audioEngineState.monitorAllowed,
    )
    val amplifyRecommendation = profile.routeRecommendationFor(
        mode = RouteRecommendationMode.AMPLIFY,
        routeClass = audioEngineState.routeClass,
        routeLabel = audioEngineState.routeLabel,
        liveAssistAllowed = audioEngineState.amplifyAllowed,
    )
    val preferredMonitorWarning = profile.preferredRouteWarningFor(RouteRecommendationMode.MONITOR, audioEngineState.routeClass)
    val preferredAmplifyWarning = profile.preferredRouteWarningFor(RouteRecommendationMode.AMPLIFY, audioEngineState.routeClass)
    val rigMonitorWarning = profile.primaryRigMismatchWarningFor(
        mode = RouteRecommendationMode.MONITOR,
        inputRouteClass = audioEngineState.inputRouteClass,
        outputRouteClass = audioEngineState.routeClass,
    )
    val rigAmplifyWarning = profile.primaryRigMismatchWarningFor(
        mode = RouteRecommendationMode.AMPLIFY,
        inputRouteClass = audioEngineState.inputRouteClass,
        outputRouteClass = audioEngineState.routeClass,
    )
    val historyFilterScroll = rememberScrollState()
    val historyReasonScroll = rememberScrollState()
    val historySortScroll = rememberScrollState()
    val filteredHistory = profile.selfTestHistory.withIndex().filter { indexedResult ->
        val matchesReason = historyControls.selectedReasonFilter == null || indexedResult.value.retestReason == historyControls.selectedReasonFilter
        val matchesConfidence = !historyControls.showOnlyLowConfidence || isLowConfidence(indexedResult.value)
        matchesReason && matchesConfidence
    }.let { history ->
        when (historyControls.historySort) {
            HistorySort.NEWEST -> history.sortedByDescending { it.value.testedAtEpochMillis }
            HistorySort.OLDEST -> history.sortedBy { it.value.testedAtEpochMillis }
            HistorySort.HIGHEST_CONFIDENCE -> history.sortedByDescending { it.value.sessionConfidenceScore() }
            HistorySort.LOWEST_CONFIDENCE -> history.sortedBy { it.value.sessionConfidenceScore() }
        }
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
            if (isEmulator) {
                item {
                    EmulatorBannerCard(
                        onResetDemoData = onResetEmulatorDemoData,
                    )
                }
            }
            item {
                HeroCard(
                    title = "${profile.displayName}'s hearing profile",
                    body = "This view holds the current fitting approach, the last guided self-test result, and the simulated engine state.",
                )
            }
            item {
                ProfileFactsCard(profile = profile)
            }
            item {
                InputCard {
                    SectionTitle(
                        title = "Primary hardware rig",
                        body = if (profile.testRigPreset == TestRigPreset.PRIMARY_PORTABLE_DAC_WIRED_STACK) {
                            "Configured for the current Android phone, a wired mic path, wired headphones, and a validated portable interface path. Monitor defaults to wired output; amplify prefers USB DAC when available."
                        } else {
                            "Apply the primary hardware preset for a current Android phone, Maono AU-103 or another supported wired mic, wired headphones, and a validated portable interface path."
                        },
                    )
                    Button(
                        onClick = onApplyPrimaryPortableRig,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (profile.testRigPreset == TestRigPreset.PRIMARY_PORTABLE_DAC_WIRED_STACK) {
                                "Re-apply primary rig"
                            } else {
                                "Apply primary rig"
                            },
                        )
                    }
                }
            }
            item {
                EngineCard(
                    state = audioEngineState,
                    onStartMonitor = onStartMonitor,
                    onStartAmplify = onStartAmplify,
                    onStopEngine = onStopAudioEngine,
                    monitorRecommendation = monitorRecommendation,
                    amplifyRecommendation = amplifyRecommendation,
                    preferredMonitorWarning = preferredMonitorWarning,
                    preferredAmplifyWarning = preferredAmplifyWarning,
                    rigMonitorWarning = rigMonitorWarning,
                    rigAmplifyWarning = rigAmplifyWarning,
                    requiresPreferredMonitorOverride = preferredRouteOverrideMode == RouteRecommendationMode.MONITOR,
                    requiresPreferredAmplifyOverride = preferredRouteOverrideMode == RouteRecommendationMode.AMPLIFY,
                    onConfirmPreferredMonitorOverride = onConfirmPreferredMonitorOverride,
                    onConfirmPreferredAmplifyOverride = onConfirmPreferredAmplifyOverride,
                )
            }
            item {
                RouteValidationCard(
                    audioEngineState = audioEngineState,
                    note = routeValidationNote,
                    onNoteChange = onRouteValidationNoteChange,
                    onSave = onSaveRouteValidation,
                )
            }
            item {
                SelfTestSummaryCard(result = profile.selfTestResult)
            }
            profile.selfTestResult?.takeIf { isLowConfidence(it) }?.let { result ->
                item {
                    InputCard {
                        SectionTitle(
                            title = "Retest recommended",
                            body = "The active result has low session confidence and should ideally be repeated before relying on it for long-term fitting.",
                        )
                        FactLine("Confidence", "${result.sessionConfidenceLabel()} (${result.sessionConfidenceScore()}/100)")
                        Button(
                            onClick = onRetestNow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Retest now")
                        }
                    }
                }
            }
            profile.selfTestResult?.let { result ->
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = onOpenReport,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Open report")
                        }
                        OutlinedButton(
                            onClick = { onShareSummary(buildSelfTestSummary(profile, result, isHistorical = false)) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Share latest result")
                        }
                    }
                }
            }
            if (profile.selfTestResult != null || profile.selfTestHistory.isNotEmpty()) {
                item {
                    SelfTestTrendCard(profile = profile)
                }
            }
            if (profile.selfTestHistory.isNotEmpty()) {
                item {
                    HistorySummaryCard(history = profile.selfTestHistory)
                }
                item {
                    InputCard {
                        SectionTitle(
                            title = "Retest history",
                            body = "Open an older result to compare its comfort baseline, thresholds, and suggested boost.",
                        )
                        Text(
                            text = "Filters",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(historyFilterScroll),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = historyControls.selectedReasonFilter == null,
                                onClick = { onHistoryReasonFilterChange(null) },
                                label = { Text("All reasons") },
                            )
                            FilterChip(
                                selected = historyControls.showOnlyLowConfidence,
                                onClick = onToggleHistoryLowConfidenceFilter,
                                label = { Text("Low confidence") },
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(historyReasonScroll),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RetestReason.entries.forEach { reason ->
                                FilterChip(
                                    selected = historyControls.selectedReasonFilter == reason,
                                    onClick = {
                                        onHistoryReasonFilterChange(
                                            if (historyControls.selectedReasonFilter == reason) null else reason,
                                        )
                                    },
                                    label = { Text(retestReasonChipLabel(reason)) },
                                )
                            }
                        }
                        Text(
                            text = "Sort",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(historySortScroll),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HistorySort.entries.forEach { sort ->
                                FilterChip(
                                    selected = historyControls.historySort == sort,
                                    onClick = { onHistorySortChange(sort) },
                                    label = { Text(historySortLabel(sort)) },
                                )
                            }
                        }
                        Text(
                            text = "${filteredHistory.size} of ${profile.selfTestHistory.size} result(s)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                        )
                        filteredHistory.forEach { indexedResult ->
                            HistoryRow(
                                result = indexedResult.value,
                                onOpen = { onOpenHistoryResult(indexedResult.index) },
                            )
                        }
                    }
                }
            }
            if (profile.routeValidationHistory.isNotEmpty()) {
                item {
                    RouteValidationMatrixCard(
                        history = profile.routeValidationHistory,
                        preferredMonitorRouteClass = profile.preferredMonitorRouteClass,
                        preferredAmplifyRouteClass = profile.preferredAmplifyRouteClass,
                        onSetPreferredMonitorRouteClass = onSetPreferredMonitorRouteClass,
                        onSetPreferredAmplifyRouteClass = onSetPreferredAmplifyRouteClass,
                    )
                }
                item {
                    RouteValidationHistoryCard(history = profile.routeValidationHistory)
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = onRunSelfTest,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (profile.selfTestResult == null) "Run self-test" else "Re-run self-test")
                    }
                    OutlinedButton(
                        onClick = onOpenManualAudiogram,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Manual audiogram")
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Back to dashboard")
                }
            }
        }
    }
}

@Composable
private fun RouteValidationMatrixCard(
    history: List<RouteValidationResult>,
    preferredMonitorRouteClass: RouteClass?,
    preferredAmplifyRouteClass: RouteClass?,
    onSetPreferredMonitorRouteClass: (RouteClass) -> Unit,
    onSetPreferredAmplifyRouteClass: (RouteClass) -> Unit,
) {
    val groupedByClass = history
        .groupBy { it.routeClass }
        .toList()
        .sortedBy { routeClassOrder(it.first) }

    InputCard {
        SectionTitle(
            title = "Route validation matrix",
            body = "Best known validation snapshot per route class, split by monitor and amplify so one saved result no longer stands in for both modes.",
        )
        groupedByClass.forEach { (routeClass, results) ->
            val bestMonitor = bestValidationForMode(results, ValidationMode.MONITOR)
            val bestAmplify = bestValidationForMode(results, ValidationMode.AMPLIFY)
            androidx.compose.material3.Card(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                colors = androidx.compose.material3.CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = routeClassLabel(routeClass),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (preferredMonitorRouteClass == routeClass) {
                        StatusBadge(
                            label = "Monitor default",
                            value = "Preferred route",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (preferredAmplifyRouteClass == routeClass) {
                        StatusBadge(
                            label = "Amplify default",
                            value = "Preferred route",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    ModeValidationSummary(
                        label = "Monitor",
                        result = bestMonitor,
                    )
                    ModeValidationSummary(
                        label = "Amplify",
                        result = bestAmplify,
                    )
                    OutlinedButton(
                        onClick = { onSetPreferredMonitorRouteClass(routeClass) },
                        enabled = bestMonitor?.toRecommendation(RouteRecommendationMode.MONITOR)?.status == org.bhaashik.hearwell.model.RouteRecommendationStatus.VALIDATED_LIVE_ASSIST ||
                            bestMonitor?.toRecommendation(RouteRecommendationMode.MONITOR)?.status == org.bhaashik.hearwell.model.RouteRecommendationStatus.RETEST_NEEDED,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (preferredMonitorRouteClass == routeClass) "Preferred monitor selected" else "Set monitor default")
                    }
                    OutlinedButton(
                        onClick = { onSetPreferredAmplifyRouteClass(routeClass) },
                        enabled = bestAmplify?.toRecommendation(RouteRecommendationMode.AMPLIFY)?.status == org.bhaashik.hearwell.model.RouteRecommendationStatus.VALIDATED_LIVE_ASSIST ||
                            bestAmplify?.toRecommendation(RouteRecommendationMode.AMPLIFY)?.status == org.bhaashik.hearwell.model.RouteRecommendationStatus.RETEST_NEEDED,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (preferredAmplifyRouteClass == routeClass) "Preferred amplify selected" else "Set amplify default")
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeValidationSummary(
    label: String,
    result: RouteValidationResult?,
) {
    if (result == null) {
        FactLine(label, "No validation")
        return
    }

    val recommendation = result.toRecommendation(
        if (label == "Monitor") RouteRecommendationMode.MONITOR else RouteRecommendationMode.AMPLIFY,
    )
    FactLine("$label input", result.inputRouteLabel)
    FactLine("$label output", result.outputRouteLabel)
    FactLine("$label tested", formatTimestamp(result.testedAtEpochMillis))
    FactLine("$label latency", "${result.latencyMs} ms")
    FactLine("$label xruns", result.xRunCount.toString())
    StatusBadge(
        label = "$label result",
        value = recommendation.label,
        modifier = Modifier.fillMaxWidth(),
    )
    Text(
        text = recommendation.detail,
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun RouteValidationCard(
    audioEngineState: AudioEngineState,
    note: String,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
) {
    InputCard {
        SectionTitle(
            title = "Route validation",
            body = "Save the current route diagnostics after testing a wired, USB, Bluetooth, or LE Audio path on real hardware.",
        )
        FactLine("Input route", audioEngineState.inputRouteLabel)
        FactLine("Output route", audioEngineState.routeLabel)
        FactLine("Monitor", if (audioEngineState.monitorAllowed) "Allowed" else "Blocked")
        FactLine("Amplify", if (audioEngineState.amplifyAllowed) "Allowed" else "Blocked")
        FactLine("Latency", "${audioEngineState.latencyMs} ms")
        FactLine("Sample rate", "${audioEngineState.sampleRateHz} Hz")
        FactLine("Burst", audioEngineState.framesPerBurst.toString())
        FactLine("Xruns", audioEngineState.xRunCount.toString())
        Text(
            text = audioEngineState.monitorPolicyLabel,
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = audioEngineState.amplifyPolicyLabel,
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedTextField(
            value = note,
            onValueChange = onNoteChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Validation note") },
            placeholder = { Text("Example: Acceptable for calls, but environmental monitor still feels delayed") },
            minLines = 2,
        )
        Button(
            onClick = onSave,
            enabled = audioEngineState.microphonePermissionGranted,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Save route validation")
        }
    }
}

@Composable
private fun RouteValidationHistoryCard(history: List<RouteValidationResult>) {
    InputCard {
        SectionTitle(
            title = "Route validation history",
            body = "These snapshots capture measured route behavior over time so hardware decisions are based on tested paths, not assumptions.",
        )
        history.forEach { result ->
            androidx.compose.material3.Card(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                colors = androidx.compose.material3.CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${result.outputRouteLabel} • ${formatTimestamp(result.testedAtEpochMillis)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    FactLine("Live assist", yesNo(result.liveAssistAllowed))
                    FactLine("Input route", result.inputRouteLabel)
                    FactLine("Input class", routeClassLabel(result.inputRouteClass))
                    FactLine("Output route", result.outputRouteLabel)
                    FactLine("Output class", routeClassLabel(result.outputRouteClass))
                    FactLine("Validation scope", routeValidationScopeLabel(result.validationScope))
                    FactLine("Latency", "${result.latencyMs} ms")
                    FactLine("Sample rate", "${result.sampleRateHz} Hz")
                    FactLine("Burst", result.framesPerBurst.toString())
                    FactLine("Xruns", result.xRunCount.toString())
                    val recommendation = result.toRecommendation(RouteRecommendationMode.AMPLIFY)
                    StatusBadge(
                        label = "Recommendation",
                        value = recommendation.label,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = recommendation.detail,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (result.note.isNotBlank()) {
                        Text(
                            text = result.note,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Text(
                        text = result.routePolicyLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun HistorySummaryCard(history: List<SelfTestResult>) {
    val reasonCounts = RetestReason.entries.mapNotNull { reason ->
        val count = history.count { it.retestReason == reason }
        if (count == 0) null else reason to count
    }
    val highConfidenceCount = history.count { it.sessionConfidenceScore() >= 85 }
    val moderateConfidenceCount = history.count { it.sessionConfidenceScore() in 65..84 }
    val lowConfidenceCount = history.count { it.sessionConfidenceScore() < 65 }

    InputCard {
        SectionTitle(
            title = "History summary",
            body = "Quick grouped counts across the stored retest history before you drill into individual sessions.",
        )
        FactLine("Stored history", "${history.size} result(s)")
        FactLine("High confidence", highConfidenceCount.toString())
        FactLine("Moderate confidence", moderateConfidenceCount.toString())
        FactLine("Low confidence", lowConfidenceCount.toString())
        reasonCounts.forEach { (reason, count) ->
            FactLine(retestReasonLabel(reason), count.toString())
        }
    }
}

@Composable
private fun ManualAudiogramScreen(
    profile: HearingProfile,
    draft: SelfTestDraft,
    onBack: () -> Unit,
    onSourceChange: (ResultSource) -> Unit,
    onComfortChange: (Float) -> Unit,
    onBandChange: (Int, Boolean, Float) -> Unit,
    onSpeechFocusChange: (Float) -> Unit,
    onTransducerTypeChange: (TransducerType) -> Unit,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
) {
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
                    title = "Manual audiogram entry",
                    body = "Enter left and right thresholds directly when you already have numbers from a previous fitting session or an audiologist report.",
                )
            }
            item {
                SelectCard(
                    title = "Threshold source",
                    body = "This determines how the saved fitting is labeled in history, reports, and exports.",
                    options = listOf(ResultSource.MANUAL_AUDIOGRAM, ResultSource.AUDIOLOGIST),
                    selected = if (draft.resultSource == ResultSource.SELF_TEST) ResultSource.MANUAL_AUDIOGRAM else draft.resultSource,
                    labelFor = ::resultSourceLabel,
                    descriptionFor = ::resultSourceDescription,
                    onSelected = onSourceChange,
                )
            }
            item {
                SelectCard(
                    title = "Transducer type",
                    body = "Choose the device type that best matches the thresholds you are entering.",
                    options = TransducerType.entries.toList(),
                    selected = draft.transducerType,
                    labelFor = ::transducerLabel,
                    descriptionFor = { transducerDescription(it) },
                    onSelected = onTransducerTypeChange,
                )
            }
            item {
                InputCard {
                    SectionTitle(
                        title = "Comfort and speech bias",
                        body = "Set the comfort baseline and whether the fitting should prioritize speech-heavy bands more strongly.",
                    )
                    SliderField(
                        label = "Comfort baseline",
                        value = draft.comfortLevel,
                        helper = "This acts as the subjective loudness anchor for the entered thresholds.",
                        onValueChange = onComfortChange,
                        valueRange = 10f..70f,
                    )
                    SliderField(
                        label = "Speech focus",
                        value = draft.speechFocus,
                        helper = "Higher values bias the fitting more toward intelligibility bands.",
                        onValueChange = onSpeechFocusChange,
                    )
                }
            }
            TestBand.entries.forEachIndexed { index, band ->
                item {
                    InputCard {
                        SectionTitle(
                            title = band.hzLabel,
                            body = "Enter the approximate threshold for each ear at this band.",
                        )
                        SliderField(
                            label = "Left ear",
                            value = draft.leftEar.forBand(band).toFloat(),
                            helper = "Current left threshold at ${band.hzLabel}.",
                            onValueChange = { onBandChange(index, true, it) },
                        )
                        SliderField(
                            label = "Right ear",
                            value = draft.rightEar.forBand(band).toFloat(),
                            helper = "Current right threshold at ${band.hzLabel}.",
                            onValueChange = { onBandChange(index, false, it) },
                        )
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
                        Text("Back")
                    }
                    OutlinedButton(
                        onClick = onDiscard,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Discard")
                    }
                }
            }
            item {
                Button(
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save manual audiogram")
                }
            }
            item {
                InputCard {
                    SectionTitle(
                        title = "Current target",
                        body = "This entry will reuse the same gain, compression, report, and export pipeline as the guided self-test path.",
                    )
                    FactLine("Profile", profile.displayName)
                    FactLine("Threshold source", resultSourceLabel(draft.resultSource))
                    FactLine("Comfort baseline", "${draft.comfortLevel.toInt()}/100")
                    FactLine("Left avg", "${draft.leftEar.average()}/100")
                    FactLine("Right avg", "${draft.rightEar.average()}/100")
                }
            }
        }
    }
}

@Composable
private fun HistoryDetailScreen(
    profile: HearingProfile,
    result: SelfTestResult,
    onBack: () -> Unit,
    onPromote: () -> Unit,
    onRetestNow: () -> Unit,
    onOpenReport: () -> Unit,
    onShareSummary: (String) -> Unit,
) {
    val latest = profile.selfTestResult
    val isAlreadyActive = latest == result
    val shouldRecommendRetest = isLowConfidence(result)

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
                    title = "Past self-test snapshot",
                    body = "This stored result is kept for retest comparison. It does not drive the live fitting unless it is also the latest saved result.",
                )
            }
            item {
                SelfTestResultCard(
                    title = "Historical result",
                    body = "Saved on ${formatTimestamp(result.testedAtEpochMillis)} as schema v${result.schemaVersion}.",
                    result = result,
                )
            }
            item {
                ThresholdTrendChartCard(
                    title = "Band threshold chart",
                    body = if (latest == null) {
                        "This chart shows the band thresholds captured in this historical snapshot."
                    } else {
                        "This chart compares the historical snapshot against the latest active saved result."
                    },
                    primaryLabel = "Historical",
                    primary = result,
                    comparisonLabel = if (latest == null) null else "Latest",
                    comparison = latest,
                )
            }
            if (latest != null) {
                item {
                    InputCard {
                        SectionTitle(
                            title = "Delta vs latest result",
                            body = "These values show how this older snapshot differs from the currently active saved result.",
                        )
                        FactLine("Comfort delta", signedDelta(result.calibration.comfortLevel - latest.calibration.comfortLevel))
                        FactLine("Left avg delta", signedDelta(result.leftEar.average() - latest.leftEar.average()))
                        FactLine("Right avg delta", signedDelta(result.rightEar.average() - latest.rightEar.average()))
                        FactLine("Speech focus delta", signedDelta(result.speechFocus - latest.speechFocus))
                        FactLine("Boost delta", signedDelta(result.recommendedBoostDb - latest.recommendedBoostDb))
                    }
                }
            }
            if (shouldRecommendRetest) {
                item {
                    InputCard {
                        SectionTitle(
                            title = "Retest recommended",
                            body = "This historical snapshot has low session confidence. Review the checklist conditions and consider re-running the self-test before making it active.",
                        )
                        FactLine("Confidence", "${result.sessionConfidenceLabel()} (${result.sessionConfidenceScore()}/100)")
                        FactLine("Suggested action", "Repeat in a quiet room with a wired device if possible")
                        Button(
                            onClick = onRetestNow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Retest now")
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
                        Text("Back to profile")
                    }
                    Button(
                        onClick = onPromote,
                        enabled = !isAlreadyActive,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            when {
                                isAlreadyActive -> "Already active"
                                shouldRecommendRetest -> "Make active anyway"
                                else -> "Make active"
                            },
                        )
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onOpenReport,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Open report")
                    }
                    OutlinedButton(
                        onClick = { onShareSummary(buildSelfTestSummary(profile, result, isHistorical = !isAlreadyActive)) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Share this result")
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportScreen(
    profile: HearingProfile,
    result: SelfTestResult,
    isHistorical: Boolean,
    onBack: () -> Unit,
    onShareSummary: (String) -> Unit,
    onShareCsvExport: (String, String) -> Unit,
    onShareJsonExport: (String, String) -> Unit,
) {
    val latest = profile.selfTestResult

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
                    title = "Clinician report",
                    body = if (isHistorical) {
                        "This printable-style report summarizes a historical self-test snapshot for review or comparison."
                    } else {
                        "This printable-style report summarizes the currently active self-test result."
                    },
                )
            }
            item {
                InputCard {
                    SectionTitle(
                        title = "Patient and fitting context",
                        body = "Core profile metadata for reviewing how this result is being used in the app.",
                    )
                    FactLine("Profile", profile.displayName)
                    FactLine("Listening experience", experienceLabel(profile.listeningExperience))
                    FactLine("Fitting source", sourceLabel(profile.fittingSource))
                    FactLine("Result source", resultSourceLabel(result.resultSource))
                    FactLine("Preferred mode", modeLabel(profile.preferredMode))
                    FactLine("Recorded", formatTimestamp(result.testedAtEpochMillis))
                    FactLine("Schema version", "v${result.schemaVersion}")
                    FactLine("Snapshot type", if (isHistorical) "Historical" else "Active")
                    FactLine("Confidence", "${result.sessionConfidenceLabel()} (${result.sessionConfidenceScore()}/100)")
                    FactLine("Retest reason", retestReasonLabel(result.retestReason))
                    FactLine("Transducer", transducerLabel(result.transducerType))
                    FactLine("Operator", result.operatorName.ifBlank { "Self-administered" })
                    FactLine("Quiet room", yesNo(result.quietEnvironmentConfirmed))
                    FactLine("Wired preferred", yesNo(result.wiredDevicePreferred))
                    FactLine("Bluetooth DSP off", yesNo(result.bluetoothDspDisabled))
                }
            }
            item {
                SelfTestResultCard(
                    title = "Threshold summary",
                    body = "Band-aware thresholds and gain suggestions derived from the currently active fitting result.",
                    result = result,
                )
            }
            item {
                InputCard {
                    SectionTitle(
                        title = "Per-band threshold table",
                        body = "These values summarize the left/right thresholds used to derive the current band-weighted fitting suggestion.",
                    )
                    TestBand.entries.forEach { band ->
                        FactLine(
                            band.hzLabel,
                            "L ${result.leftEar.forBand(band)}/100 • R ${result.rightEar.forBand(band)}/100 • +${result.bandBoostDb(band)} dB",
                        )
                    }
                }
            }
            if (result.ambientNoiseNote.isNotBlank()) {
                item {
                    InputCard {
                        SectionTitle(
                            title = "Ambient note",
                            body = "This note captures session conditions that may affect interpretation of the thresholds.",
                        )
                        Text(
                            text = result.ambientNoiseNote,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            if (result.retestReasonNote.isNotBlank()) {
                item {
                    InputCard {
                        SectionTitle(
                            title = "Retest reason note",
                            body = "This note explains why the session was repeated or what changed before the retest.",
                        )
                        Text(
                            text = result.retestReasonNote,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            item {
                ThresholdTrendChartCard(
                    title = "Threshold chart",
                    body = if (latest != null && isHistorical) {
                        "The historical result is overlaid against the current active result for quick retest comparison."
                    } else {
                        "This chart visualizes the band averages captured in the current report."
                    },
                    primaryLabel = if (isHistorical) "Historical" else "Active",
                    primary = result,
                    comparisonLabel = if (latest != null && isHistorical) "Latest" else null,
                    comparison = if (latest != null && isHistorical) latest else null,
                )
            }
            item {
                InputCard {
                    SectionTitle(
                        title = "Clinical note",
                        body = "The app should communicate scope clearly when this summary is shared outside the device.",
                    )
                    Text(
                        text = "This guided self-test is a hearing-support fitting aid and not a diagnostic audiology report. Any strong asymmetry, very high thresholds, or poor comfort should be reviewed clinically.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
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
                        Text("Back")
                    }
                    Button(
                        onClick = { onShareSummary(buildSelfTestSummary(profile, result, isHistorical = isHistorical)) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Share report")
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onShareCsvExport(
                                exportFileName(profile.displayName, result, "csv"),
                                buildSelfTestCsv(profile, result, isHistorical),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Share CSV")
                    }
                    OutlinedButton(
                        onClick = {
                            onShareJsonExport(
                                exportFileName(profile.displayName, result, "json"),
                                buildSelfTestJson(profile, result, isHistorical),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Share JSON")
                    }
                }
            }
        }
    }
}

internal fun experienceLabel(experience: ListeningExperience): String = when (experience) {
    ListeningExperience.FIRST_TIME -> "First-time user"
    ListeningExperience.USED_HEARING_AIDS -> "Has used hearing aids"
    ListeningExperience.TECHNICAL_USER -> "Technical user"
}

internal fun experienceDescription(experience: ListeningExperience): String = when (experience) {
    ListeningExperience.FIRST_TIME -> "The app should default to clearer guidance, fewer controls, and safer starting amplification."
    ListeningExperience.USED_HEARING_AIDS -> "The app can assume some familiarity with presets, tradeoffs, and hearing-support routines."
    ListeningExperience.TECHNICAL_USER -> "The app can expose deeper controls earlier and tolerate more detailed setup language."
}

internal fun sourceLabel(source: FittingSource): String = when (source) {
    FittingSource.SELF_TEST -> "Self-test"
    FittingSource.MANUAL_AUDIOGRAM -> "Manual audiogram"
    FittingSource.AUDIOLOGIST -> "Audiologist thresholds"
    FittingSource.QUICK_START -> "Quick start only"
}

internal fun sourceDescription(source: FittingSource): String = when (source) {
    FittingSource.SELF_TEST -> "Use the phone and earphones to estimate a pseudo-audiogram inside the app."
    FittingSource.MANUAL_AUDIOGRAM -> "Enter left and right thresholds manually when you already have approximate values."
    FittingSource.AUDIOLOGIST -> "Start from measurements already supplied by a clinician."
    FittingSource.QUICK_START -> "Begin with a conservative speech-first profile before any measurement is added."
}

internal fun resultSourceLabel(source: ResultSource): String = when (source) {
    ResultSource.SELF_TEST -> "Guided self-test"
    ResultSource.MANUAL_AUDIOGRAM -> "Manual audiogram"
    ResultSource.AUDIOLOGIST -> "Audiologist thresholds"
}

internal fun resultSourceDescription(source: ResultSource): String = when (source) {
    ResultSource.SELF_TEST -> "Thresholds were estimated inside the app using the guided self-test flow."
    ResultSource.MANUAL_AUDIOGRAM -> "Thresholds were entered manually by the user or helper without a formal import path."
    ResultSource.AUDIOLOGIST -> "Thresholds came from a clinician-provided audiogram or fitting sheet."
}

internal fun modeLabel(mode: ControlMode): String = when (mode) {
    ControlMode.BASIC -> "Basic"
    ControlMode.ADVANCED -> "Advanced"
    ControlMode.EXPERT -> "Expert"
}

internal fun modeDescription(mode: ControlMode): String = when (mode) {
    ControlMode.BASIC -> "Large controls and simpler options stay in front of the user."
    ControlMode.ADVANCED -> "The interface can start exposing more tuning and saved program behavior."
    ControlMode.EXPERT -> "Detailed adjustments become accessible for technical or clinical users."
}

internal fun transducerLabel(transducerType: TransducerType): String = when (transducerType) {
    TransducerType.WIRED_EARPHONES -> "Wired earphones"
    TransducerType.WIRED_HEADPHONES -> "Wired headphones"
    TransducerType.BLUETOOTH_EARPHONES -> "Bluetooth earphones"
    TransducerType.PHONE_SPEAKER -> "Phone speaker"
    TransducerType.OTHER -> "Other"
}

private fun transducerDescription(transducerType: TransducerType): String = when (transducerType) {
    TransducerType.WIRED_EARPHONES -> "Best default for lower-latency assistive listening and the safest starting assumption."
    TransducerType.WIRED_HEADPHONES -> "Useful when thresholds were tuned on over-ear wired headphones rather than IEM-style earphones."
    TransducerType.BLUETOOTH_EARPHONES -> "Use only if the entered thresholds were actually measured or tuned on Bluetooth earphones."
    TransducerType.PHONE_SPEAKER -> "Least reliable for fitting, but available as a fallback reference."
    TransducerType.OTHER -> "Use when the route does not cleanly match the presets above."
}

internal fun retestReasonLabel(retestReason: RetestReason): String = when (retestReason) {
    RetestReason.INITIAL_SETUP -> "Initial setup"
    RetestReason.LOW_CONFIDENCE -> "Low confidence retest"
    RetestReason.HEARING_CHANGED -> "Hearing seems changed"
    RetestReason.NEW_DEVICE -> "New earphones or route"
    RetestReason.PERIODIC_CHECK -> "Periodic check"
    RetestReason.OTHER -> "Other reason"
}

private fun yesNo(value: Boolean): String = if (value) "Yes" else "No"

@Composable
private fun SelfTestTrendCard(profile: HearingProfile) {
    val latest = profile.selfTestResult
    val previous = profile.selfTestHistory.firstOrNull()

    InputCard {
        SectionTitle(
            title = "Retest trend",
            body = if (previous == null) {
                "Only one stored self-test is available so far. Trends will appear after the next retest."
            } else {
                "This summary compares the current result against the immediately previous saved result."
            },
        )
        FactLine("Stored results", "${listOfNotNull(latest).size + profile.selfTestHistory.size}")
        latest?.let {
            FactLine("Latest recorded", formatTimestamp(it.testedAtEpochMillis))
        }
        if (latest != null && previous != null) {
            FactLine("Comfort trend", signedDelta(latest.calibration.comfortLevel - previous.calibration.comfortLevel))
            TestBand.entries.forEach { band ->
                FactLine("${band.hzLabel} trend", signedDelta(averageBand(latest, band) - averageBand(previous, band)))
            }
            FactLine("Boost trend", signedDelta(latest.recommendedBoostDb - previous.recommendedBoostDb))
        }
    }
}

@Composable
private fun ThresholdTrendChartCard(
    title: String,
    body: String,
    primaryLabel: String,
    primary: SelfTestResult,
    comparisonLabel: String?,
    comparison: SelfTestResult?,
) {
    InputCard {
        SectionTitle(title = title, body = body)
        ThresholdTrendChart(
            primary = primary,
            comparison = comparison,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LegendLine(
                label = primaryLabel,
                color = MaterialTheme.colorScheme.primary,
            )
            if (comparison != null && comparisonLabel != null) {
                LegendLine(
                    label = comparisonLabel,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

@Composable
private fun ThresholdTrendChart(
    primary: SelfTestResult,
    comparison: SelfTestResult?,
    modifier: Modifier = Modifier,
) {
    val bands = TestBand.entries
    val primaryValues = bands.map { band -> averageBand(primary, band).toFloat() }
    val comparisonValues = comparison?.let { result ->
        bands.map { band -> averageBand(result, band).toFloat() }
    }
    val primaryColor = MaterialTheme.colorScheme.primary
    val comparisonColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Canvas(modifier = modifier) {
        val leftPad = 52.dp.toPx()
        val rightPad = 18.dp.toPx()
        val topPad = 18.dp.toPx()
        val bottomPad = 34.dp.toPx()
        val chartWidth = size.width - leftPad - rightPad
        val chartHeight = size.height - topPad - bottomPad
        val bandsCount = bands.size.coerceAtLeast(2)
        val steps = listOf(20f, 40f, 60f, 80f, 100f)

        fun xFor(index: Int): Float = leftPad + (chartWidth * index / (bandsCount - 1))
        fun yFor(value: Float): Float = topPad + chartHeight * (1f - (value / 100f).coerceIn(0f, 1f))

        steps.forEach { step ->
            val y = yFor(step)
            drawLine(
                color = gridColor,
                start = Offset(leftPad, y),
                end = Offset(size.width - rightPad, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
            )
            drawContext.canvas.nativeCanvas.drawText(
                step.toInt().toString(),
                8.dp.toPx(),
                y + 4.dp.toPx(),
                android.graphics.Paint().apply {
                    color = labelColor.toArgb()
                    textSize = 12.dp.toPx()
                    isAntiAlias = true
                },
            )
        }

        bands.forEachIndexed { index, band ->
            val x = xFor(index)
            drawContext.canvas.nativeCanvas.drawText(
                band.hzLabel,
                x - 16.dp.toPx(),
                size.height - 8.dp.toPx(),
                android.graphics.Paint().apply {
                    color = labelColor.toArgb()
                    textSize = 12.dp.toPx()
                    isAntiAlias = true
                },
            )
        }

        comparisonValues?.let { values ->
            drawSeries(
                values = values,
                color = comparisonColor,
                xFor = ::xFor,
                yFor = ::yFor,
                markerRadius = 4.dp,
            )
        }

        drawSeries(
            values = primaryValues,
            color = primaryColor,
            xFor = ::xFor,
            yFor = ::yFor,
            markerRadius = 5.dp,
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSeries(
    values: List<Float>,
    color: androidx.compose.ui.graphics.Color,
    xFor: (Int) -> Float,
    yFor: (Float) -> Float,
    markerRadius: Dp,
) {
    values.zipWithNext().forEachIndexed { index, (startValue, endValue) ->
        drawLine(
            color = color,
            start = Offset(xFor(index), yFor(startValue)),
            end = Offset(xFor(index + 1), yFor(endValue)),
            strokeWidth = 3.dp.toPx(),
        )
    }
    values.forEachIndexed { index, value ->
        drawCircle(
            color = color,
            radius = markerRadius.toPx(),
            center = Offset(xFor(index), yFor(value)),
        )
    }
}

@Composable
private fun LegendLine(
    label: String,
    color: androidx.compose.ui.graphics.Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .background(color = color, shape = MaterialTheme.shapes.small),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun HistoryRow(
    result: SelfTestResult,
    onOpen: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = formatTimestamp(result.testedAtEpochMillis),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = retestReasonLabel(result.retestReason),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
            )
        }
        Text(
            text = if (isLowConfidence(result)) {
                "${result.sessionConfidenceLabel()} ${result.sessionConfidenceScore()}/100"
            } else {
                "+${result.recommendedBoostDb} dB"
            },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
        OutlinedButton(onClick = onOpen) {
            Text("Open")
        }
    }
}

@Composable
private fun SelfTestResultCard(
    title: String,
    body: String,
    result: SelfTestResult,
) {
    InputCard {
        SectionTitle(title = title, body = body)
        FactLine("Comfort baseline", "${result.calibration.comfortLevel}/100")
        FactLine("Left ear average", "${result.leftEar.average()}/100")
        FactLine("Right ear average", "${result.rightEar.average()}/100")
        FactLine("Speech focus", "${result.speechFocus}/100")
        FactLine("Suggested boost", "+${result.recommendedBoostDb} dB")
        TestBand.entries.forEach { band ->
            FactLine("${band.hzLabel} boost", "+${result.bandBoostDb(band)} dB")
        }
    }
}

private fun averageBand(
    result: SelfTestResult,
    band: TestBand,
): Int = (result.leftEar.forBand(band) + result.rightEar.forBand(band)) / 2

private fun formatTimestamp(epochMillis: Long): String =
    SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date(epochMillis))

private fun signedDelta(value: Int): String = if (value >= 0) "+$value" else value.toString()

private fun buildSelfTestSummary(
    profile: HearingProfile,
    result: SelfTestResult,
    isHistorical: Boolean,
): String {
    val header = if (isHistorical) {
        "Bhaashik HearWell self-test summary (historical snapshot)"
    } else {
        "Bhaashik HearWell self-test summary"
    }
    val activeNote = if (isHistorical) {
        "This is a previously saved self-test result and may not be the currently active fitting."
    } else {
        "This is the currently active saved self-test result."
    }

    return buildString {
        appendLine(header)
        appendLine()
        appendLine("Profile: ${profile.displayName}")
        appendLine("Recorded: ${formatTimestamp(result.testedAtEpochMillis)}")
        appendLine("Schema version: v${result.schemaVersion}")
        appendLine("Fitting source: ${sourceLabel(profile.fittingSource)}")
        appendLine("Result source: ${resultSourceLabel(result.resultSource)}")
        appendLine("Preferred mode: ${modeLabel(profile.preferredMode)}")
        appendLine()
        appendLine(activeNote)
        appendLine()
        appendLine("Comfort baseline: ${result.calibration.comfortLevel}/100")
        appendLine("Speech focus: ${result.speechFocus}/100")
        appendLine("Suggested boost: +${result.recommendedBoostDb} dB")
        appendLine("Average threshold: ${result.averageThreshold()}/100")
        appendLine("Session confidence: ${result.sessionConfidenceLabel()} (${result.sessionConfidenceScore()}/100)")
        appendLine("Retest reason: ${retestReasonLabel(result.retestReason)}")
        appendLine("Retest reason note: ${result.retestReasonNote.ifBlank { "Not recorded" }}")
        appendLine("Transducer: ${transducerLabel(result.transducerType)}")
        appendLine("Operator: ${result.operatorName.ifBlank { "Self-administered" }}")
        appendLine("Ambient note: ${result.ambientNoiseNote.ifBlank { "Not recorded" }}")
        appendLine("Quiet room confirmed: ${yesNo(result.quietEnvironmentConfirmed)}")
        appendLine("Wired device preferred: ${yesNo(result.wiredDevicePreferred)}")
        appendLine("Bluetooth DSP disabled: ${yesNo(result.bluetoothDspDisabled)}")
        appendLine()
        appendLine("Per-band thresholds")
        TestBand.entries.forEach { band ->
            appendLine(
                "${band.hzLabel}: left ${result.leftEar.forBand(band)}/100, right ${result.rightEar.forBand(band)}/100, suggested band boost +${result.bandBoostDb(band)} dB",
            )
        }
        appendLine()
        appendLine("Note: This guided self-test is a product fitting aid and not a medical diagnosis.")
    }
}

private fun buildSelfTestCsv(
    profile: HearingProfile,
    result: SelfTestResult,
    isHistorical: Boolean,
): String = buildString {
    appendLine(
        "profile_name,recorded_at,schema_version,snapshot_type,listening_experience,fitting_source,result_source,preferred_mode,session_confidence_label,session_confidence_score,retest_reason,retest_reason_note,transducer_type,operator_name,ambient_noise_note,quiet_environment_confirmed,wired_device_preferred,bluetooth_dsp_disabled,comfort_baseline,speech_focus,recommended_boost_db,band,left_threshold,right_threshold,band_boost_db",
    )
    TestBand.entries.forEach { band ->
        appendLine(
            listOf(
                csvValue(profile.displayName),
                csvValue(formatTimestamp(result.testedAtEpochMillis)),
                result.schemaVersion.toString(),
                csvValue(if (isHistorical) "historical" else "active"),
                csvValue(experienceLabel(profile.listeningExperience)),
                csvValue(sourceLabel(profile.fittingSource)),
                csvValue(resultSourceLabel(result.resultSource)),
                csvValue(modeLabel(profile.preferredMode)),
                csvValue(result.sessionConfidenceLabel()),
                result.sessionConfidenceScore().toString(),
                csvValue(retestReasonLabel(result.retestReason)),
                csvValue(result.retestReasonNote),
                csvValue(transducerLabel(result.transducerType)),
                csvValue(result.operatorName),
                csvValue(result.ambientNoiseNote),
                result.quietEnvironmentConfirmed.toString(),
                result.wiredDevicePreferred.toString(),
                result.bluetoothDspDisabled.toString(),
                result.calibration.comfortLevel.toString(),
                result.speechFocus.toString(),
                result.recommendedBoostDb.toString(),
                csvValue(band.hzLabel),
                result.leftEar.forBand(band).toString(),
                result.rightEar.forBand(band).toString(),
                result.bandBoostDb(band).toString(),
            ).joinToString(","),
        )
    }
}

private fun buildSelfTestJson(
    profile: HearingProfile,
    result: SelfTestResult,
    isHistorical: Boolean,
): String = buildString {
    appendLine("{")
    appendLine("  \"profileName\": ${jsonValue(profile.displayName)},")
    appendLine("  \"recordedAt\": ${jsonValue(formatTimestamp(result.testedAtEpochMillis))},")
    appendLine("  \"schemaVersion\": ${result.schemaVersion},")
    appendLine("  \"snapshotType\": ${jsonValue(if (isHistorical) "historical" else "active")},")
    appendLine("  \"listeningExperience\": ${jsonValue(experienceLabel(profile.listeningExperience))},")
    appendLine("  \"fittingSource\": ${jsonValue(sourceLabel(profile.fittingSource))},")
    appendLine("  \"resultSource\": ${jsonValue(resultSourceLabel(result.resultSource))},")
    appendLine("  \"preferredMode\": ${jsonValue(modeLabel(profile.preferredMode))},")
    appendLine("  \"sessionConfidenceLabel\": ${jsonValue(result.sessionConfidenceLabel())},")
    appendLine("  \"sessionConfidenceScore\": ${result.sessionConfidenceScore()},")
    appendLine("  \"retestReason\": ${jsonValue(retestReasonLabel(result.retestReason))},")
    appendLine("  \"retestReasonNote\": ${jsonValue(result.retestReasonNote)},")
    appendLine("  \"transducerType\": ${jsonValue(transducerLabel(result.transducerType))},")
    appendLine("  \"operatorName\": ${jsonValue(result.operatorName)},")
    appendLine("  \"ambientNoiseNote\": ${jsonValue(result.ambientNoiseNote)},")
    appendLine("  \"quietEnvironmentConfirmed\": ${result.quietEnvironmentConfirmed},")
    appendLine("  \"wiredDevicePreferred\": ${result.wiredDevicePreferred},")
    appendLine("  \"bluetoothDspDisabled\": ${result.bluetoothDspDisabled},")
    appendLine("  \"comfortBaseline\": ${result.calibration.comfortLevel},")
    appendLine("  \"speechFocus\": ${result.speechFocus},")
    appendLine("  \"recommendedBoostDb\": ${result.recommendedBoostDb},")
    appendLine("  \"bands\": [")
    TestBand.entries.forEachIndexed { index, band ->
        appendLine("    {")
        appendLine("      \"band\": ${jsonValue(band.hzLabel)},")
        appendLine("      \"leftThreshold\": ${result.leftEar.forBand(band)},")
        appendLine("      \"rightThreshold\": ${result.rightEar.forBand(band)},")
        appendLine("      \"bandBoostDb\": ${result.bandBoostDb(band)}")
        append("    }")
        if (index != TestBand.entries.lastIndex) {
            append(",")
        }
        appendLine()
    }
    appendLine("  ]")
    appendLine("}")
}

private fun csvValue(value: String): String = "\"${value.replace("\"", "\"\"")}\""

private fun jsonValue(value: String): String =
    "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""

private fun exportFileName(
    displayName: String,
    result: SelfTestResult,
    extension: String,
): String {
    val safeName = displayName
        .lowercase(Locale.US)
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .ifEmpty { "profile" }
    val timestamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date(result.testedAtEpochMillis))
    return "hearwell_${safeName}_$timestamp.$extension"
}

private fun isLowConfidence(result: SelfTestResult): Boolean = result.sessionConfidenceScore() < 65

private fun retestReasonChipLabel(retestReason: RetestReason): String = when (retestReason) {
    RetestReason.INITIAL_SETUP -> "Initial"
    RetestReason.LOW_CONFIDENCE -> "Low conf."
    RetestReason.HEARING_CHANGED -> "Changed"
    RetestReason.NEW_DEVICE -> "New device"
    RetestReason.PERIODIC_CHECK -> "Periodic"
    RetestReason.OTHER -> "Other"
}

private fun historySortLabel(sort: HistorySort): String = when (sort) {
    HistorySort.NEWEST -> "Newest"
    HistorySort.OLDEST -> "Oldest"
    HistorySort.HIGHEST_CONFIDENCE -> "Best conf."
    HistorySort.LOWEST_CONFIDENCE -> "Low conf."
}

private fun routeClassLabel(routeClass: RouteClass): String = when (routeClass) {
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

private fun routeValidationScopeLabel(scope: RouteValidationScope): String = when (scope) {
    RouteValidationScope.MONITOR -> "Monitor"
    RouteValidationScope.AMPLIFY -> "Amplify"
    RouteValidationScope.BOTH -> "Monitor + amplify"
}

private enum class ValidationMode {
    MONITOR,
    AMPLIFY,
}

private fun bestValidationForMode(
    results: List<RouteValidationResult>,
    mode: ValidationMode,
): RouteValidationResult? =
    results
        .filter { supportsMode(it.validationScope, mode) }
        .maxWithOrNull(
            compareBy<RouteValidationResult> {
                recommendationRank(
                    it.toRecommendation(
                        if (mode == ValidationMode.MONITOR) RouteRecommendationMode.MONITOR else RouteRecommendationMode.AMPLIFY,
                    ).status,
                )
            }
                .thenBy { it.testedAtEpochMillis },
        )

private fun supportsMode(
    scope: RouteValidationScope,
    mode: ValidationMode,
): Boolean = when (mode) {
    ValidationMode.MONITOR -> scope == RouteValidationScope.MONITOR || scope == RouteValidationScope.BOTH
    ValidationMode.AMPLIFY -> scope == RouteValidationScope.AMPLIFY || scope == RouteValidationScope.BOTH
}

private fun routeClassOrder(routeClass: RouteClass): Int = when (routeClass) {
    RouteClass.WIRED -> 0
    RouteClass.USB_HEADSET -> 1
    RouteClass.USB_DAC -> 2
    RouteClass.BLUETOOTH_LE_HEADSET -> 3
    RouteClass.BLUETOOTH_CLASSIC -> 4
    RouteClass.BLUETOOTH_LE_BROADCAST -> 5
    RouteClass.BUILT_IN_MIC -> 6
    RouteClass.BUILT_IN_SPEAKER -> 7
    RouteClass.UNKNOWN -> 8
}

private fun recommendationRank(status: org.bhaashik.hearwell.model.RouteRecommendationStatus): Int = when (status) {
    org.bhaashik.hearwell.model.RouteRecommendationStatus.VALIDATED_LIVE_ASSIST -> 3
    org.bhaashik.hearwell.model.RouteRecommendationStatus.RETEST_NEEDED -> 2
    org.bhaashik.hearwell.model.RouteRecommendationStatus.CALLS_AND_MEDIA_ONLY -> 1
    org.bhaashik.hearwell.model.RouteRecommendationStatus.VALIDATION_NEEDED -> 0
}
