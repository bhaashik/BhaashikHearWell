package org.bhaashik.hearwell

import android.Manifest
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.FileProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import org.bhaashik.hearwell.audio.AudioEngineMode
import org.bhaashik.hearwell.model.ResultSource
import org.bhaashik.hearwell.model.RetestReason
import org.bhaashik.hearwell.model.RouteRecommendationMode
import org.bhaashik.hearwell.ui.theme.BhaashikHearWellTheme
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BhaashikHearWellTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val runsInEmulator = remember { isProbablyEmulator() }
                    val hearWellViewModel: HearWellViewModel = viewModel(
                        factory = HearWellViewModel.factory(application),
                    )
                    var microphoneGranted by remember {
                        mutableStateOf(
                            runsInEmulator || ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED,
                        )
                    }
                    var pendingStartMode by remember { mutableStateOf<AudioEngineMode?>(null) }
                    val permissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission(),
                    ) { granted ->
                        microphoneGranted = granted
                        hearWellViewModel.updateMicrophonePermission(granted)
                        if (granted) {
                            when (pendingStartMode) {
                                AudioEngineMode.MONITOR -> hearWellViewModel.startMonitor()
                                AudioEngineMode.AMPLIFY -> hearWellViewModel.startAmplify()
                                else -> Unit
                            }
                        }
                        pendingStartMode = null
                    }
                    LaunchedEffect(microphoneGranted) {
                        hearWellViewModel.updateMicrophonePermission(microphoneGranted)
                    }
                    val uiState by hearWellViewModel.uiState.collectAsState()
                    HearWellApp(
                        uiState = uiState,
                        onDisplayNameChange = hearWellViewModel::updateDisplayName,
                        onExperienceChange = hearWellViewModel::updateExperience,
                        onFittingSourceChange = hearWellViewModel::updateFittingSource,
                        onPreferredModeChange = hearWellViewModel::updatePreferredMode,
                        onSaveOnboarding = hearWellViewModel::saveOnboardingProfile,
                        onOpenDashboard = hearWellViewModel::openDashboard,
                        onOpenProfile = hearWellViewModel::openProfile,
                        onOpenSelfTest = hearWellViewModel::openSelfTest,
                        onOpenManualAudiogram = hearWellViewModel::openManualAudiogramEntry,
                        onRetestNow = hearWellViewModel::openSelfTest,
                        onOpenHistoryResult = hearWellViewModel::openHistoryResult,
                        onHistoryReasonFilterChange = hearWellViewModel::updateHistoryReasonFilter,
                        onToggleHistoryLowConfidenceFilter = hearWellViewModel::toggleHistoryLowConfidenceFilter,
                        onHistorySortChange = hearWellViewModel::updateHistorySort,
                        onOpenLatestReport = hearWellViewModel::openLatestReport,
                        onOpenSelectedHistoryReport = hearWellViewModel::openSelectedHistoryReport,
                        onCloseReport = hearWellViewModel::closeReport,
                        onRouteValidationNoteChange = hearWellViewModel::updateRouteValidationNote,
                        onSaveRouteValidation = hearWellViewModel::saveCurrentRouteValidation,
                        onSetPreferredMonitorRouteClass = hearWellViewModel::setPreferredMonitorRouteClass,
                        onSetPreferredAmplifyRouteClass = hearWellViewModel::setPreferredAmplifyRouteClass,
                        onApplyPrimaryPortableRig = hearWellViewModel::applyPrimaryPortableRigPreset,
                        onResetEmulatorDemoData = hearWellViewModel::resetEmulatorDemoData,
                        onConfirmPreferredRouteOverride = { mode ->
                            hearWellViewModel.confirmPreferredRouteOverrideAndStart(mode)
                        },
                        onStartMonitor = {
                            if (runsInEmulator || microphoneGranted) {
                                hearWellViewModel.startMonitor()
                            } else {
                                pendingStartMode = AudioEngineMode.MONITOR
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onStartAmplify = {
                            if (runsInEmulator || microphoneGranted) {
                                hearWellViewModel.startAmplify()
                            } else {
                                pendingStartMode = AudioEngineMode.AMPLIFY
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onStopAudioEngine = hearWellViewModel::stopAudioEngine,
                        onShareSummary = { summary ->
                            shareText(
                                mimeType = "text/plain",
                                subject = "Bhaashik HearWell self-test summary",
                                body = summary,
                                chooserTitle = "Share self-test summary",
                            )
                        },
                        onShareCsvExport = { fileName, csv ->
                            shareFile(
                                fileName = fileName,
                                mimeType = "text/csv",
                                subject = "Bhaashik HearWell self-test export (CSV)",
                                body = csv,
                                chooserTitle = "Share CSV export",
                            )
                        },
                        onShareJsonExport = { fileName, json ->
                            shareFile(
                                fileName = fileName,
                                mimeType = "application/json",
                                subject = "Bhaashik HearWell self-test export (JSON)",
                                body = json,
                                chooserTitle = "Share JSON export",
                            )
                        },
                        onToggleAudioEngine = hearWellViewModel::toggleAudioEngine,
                        onCycleAudioEngineMode = hearWellViewModel::cycleAudioEngineMode,
                        onComfortLevelChange = hearWellViewModel::updateComfortLevel,
                        onSelfTestBandChange = hearWellViewModel::updateSelfTestBand,
                        onReviewBandChange = hearWellViewModel::updateReviewBand,
                        onSelfTestSpeechFocusChange = hearWellViewModel::updateSelfTestSpeechFocus,
                        onResultSourceChange = hearWellViewModel::updateResultSource,
                        onSelfTestTransducerTypeChange = hearWellViewModel::updateSelfTestTransducerType,
                        onRetestReasonChange = hearWellViewModel::updateRetestReason,
                        onRetestReasonNoteChange = hearWellViewModel::updateRetestReasonNote,
                        onSelfTestAmbientNoiseNoteChange = hearWellViewModel::updateSelfTestAmbientNoiseNote,
                        onSelfTestOperatorNameChange = hearWellViewModel::updateSelfTestOperatorName,
                        onQuietEnvironmentConfirmedChange = hearWellViewModel::updateQuietEnvironmentConfirmed,
                        onWiredDevicePreferredChange = hearWellViewModel::updateWiredDevicePreferred,
                        onBluetoothDspDisabledChange = hearWellViewModel::updateBluetoothDspDisabled,
                        onPlaySelfTestTone = hearWellViewModel::playCurrentSelfTestTone,
                        onNextSelfTestStep = hearWellViewModel::nextSelfTestStep,
                        onPreviousSelfTestStep = hearWellViewModel::previousSelfTestStep,
                        onOpenSelfTestReview = hearWellViewModel::openSelfTestReview,
                        onBackFromSelfTestReview = hearWellViewModel::returnToSelfTestEditing,
                        onDiscardManualAudiogramDraft = hearWellViewModel::discardManualAudiogramDraft,
                        onRevertReviewEdits = hearWellViewModel::revertReviewEdits,
                        onDiscardSelfTestDraft = hearWellViewModel::discardSelfTestDraft,
                        onPromoteHistoryResult = hearWellViewModel::promoteSelectedHistoryResult,
                        onCompleteSelfTest = hearWellViewModel::completeSelfTest,
                        onSaveManualAudiogram = hearWellViewModel::saveManualAudiogramEntry,
                    )
                }
            }
        }
    }

    private fun shareText(
        mimeType: String,
        subject: String,
        body: String,
        chooserTitle: String,
    ) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }

    private fun shareFile(
        fileName: String,
        mimeType: String,
        subject: String,
        body: String,
        chooserTitle: String,
    ) {
        val exportDir = File(cacheDir, "shared_exports").apply {
            mkdirs()
        }
        val file = File(exportDir, fileName).apply {
            writeText(body)
        }
        val uri = FileProvider.getUriForFile(
            this,
            "$packageName.fileprovider",
            file,
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, subject)
            clipData = ClipData.newUri(contentResolver, fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }
}
