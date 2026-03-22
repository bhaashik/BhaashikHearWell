package org.bhaashik.hearwell

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.bhaashik.hearwell.audio.AudioEngine
import org.bhaashik.hearwell.audio.AndroidAudioEngine
import org.bhaashik.hearwell.audio.AudioEngineState
import org.bhaashik.hearwell.audio.SelfTestTonePlayer
import org.bhaashik.hearwell.audio.ToneEar
import org.bhaashik.hearwell.audio.TonePlaybackState
import org.bhaashik.hearwell.data.HearingProfileStore
import org.bhaashik.hearwell.model.ControlMode
import org.bhaashik.hearwell.model.ComfortCalibration
import org.bhaashik.hearwell.model.EarThresholds
import org.bhaashik.hearwell.model.FittingSource
import org.bhaashik.hearwell.model.HearingProfile
import org.bhaashik.hearwell.model.ListeningExperience
import org.bhaashik.hearwell.model.RetestReason
import org.bhaashik.hearwell.model.SelfTestResult
import org.bhaashik.hearwell.model.TransducerType
import org.bhaashik.hearwell.selftest.SelfTestDraft
import java.time.Instant

enum class AppDestination {
    DASHBOARD,
    PROFILE,
    SELF_TEST,
    SELF_TEST_REVIEW,
    HISTORY_DETAIL,
    REPORT,
}

enum class HistorySort {
    NEWEST,
    OLDEST,
    HIGHEST_CONFIDENCE,
    LOWEST_CONFIDENCE,
}

data class HistoryControlsState(
    val selectedReasonFilter: RetestReason? = null,
    val showOnlyLowConfidence: Boolean = false,
    val historySort: HistorySort = HistorySort.NEWEST,
)

data class OnboardingFormState(
    val displayName: String = "",
    val listeningExperience: ListeningExperience = ListeningExperience.FIRST_TIME,
    val fittingSource: FittingSource = FittingSource.QUICK_START,
    val preferredMode: ControlMode = ControlMode.BASIC,
)

data class HearWellUiState(
    val isLoading: Boolean = true,
    val savedProfile: HearingProfile? = null,
    val onboardingForm: OnboardingFormState = OnboardingFormState(),
    val destination: AppDestination = AppDestination.DASHBOARD,
    val selfTestDraft: SelfTestDraft = SelfTestDraft(),
    val selfTestSeedDraft: SelfTestDraft? = null,
    val historyControls: HistoryControlsState = HistoryControlsState(),
    val selectedHistoryResult: SelfTestResult? = null,
    val selectedReportResult: SelfTestResult? = null,
    val reportUsesHistoricalSnapshot: Boolean = false,
    val audioEngineState: AudioEngineState = AudioEngineState(),
    val tonePlaybackState: TonePlaybackState = TonePlaybackState(),
) {
    val shouldShowOnboarding: Boolean
        get() = !isLoading && savedProfile == null
}

class HearWellViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val profileStore = HearingProfileStore(application.applicationContext)
    private val audioEngine: AudioEngine = AndroidAudioEngine()
    private val tonePlayer = SelfTestTonePlayer()
    private val formState = MutableStateFlow(OnboardingFormState())
    private val destinationState = MutableStateFlow(AppDestination.DASHBOARD)
    private val selfTestDraft = MutableStateFlow(SelfTestDraft())
    private val selfTestSeedDraft = MutableStateFlow<SelfTestDraft?>(null)
    private val historyControlsState = MutableStateFlow(HistoryControlsState())
    private val reviewBaselineDraft = MutableStateFlow<SelfTestDraft?>(null)
    private val selectedHistoryIndex = MutableStateFlow<Int?>(null)
    private val selectedHistoryResult = MutableStateFlow<SelfTestResult?>(null)
    private val selectedReportResult = MutableStateFlow<SelfTestResult?>(null)
    private val reportUsesHistoricalSnapshot = MutableStateFlow(false)

    private val baseUiState = combine(
        profileStore.profile,
        formState,
        destinationState,
        selfTestDraft,
        audioEngine.state,
    ) { savedProfile, onboardingForm, destination, selfTestDraft, audioEngineState ->
        HearWellUiState(
            isLoading = false,
            savedProfile = savedProfile,
            onboardingForm = onboardingForm,
            destination = destination,
            selfTestDraft = selfTestDraft,
            audioEngineState = audioEngineState,
        )
    }

    private val selectionUiState = combine(
        baseUiState,
        selfTestSeedDraft,
        historyControlsState,
        selectedHistoryResult,
        selectedReportResult,
    ) { baseState, selfTestSeedDraft, historyControls, selectedHistoryResult, selectedReportResult ->
        baseState.copy(
            selfTestSeedDraft = selfTestSeedDraft,
            historyControls = historyControls,
            selectedHistoryResult = selectedHistoryResult,
            selectedReportResult = selectedReportResult,
        )
    }

    private val uiStateWithoutTone = combine(
        selectionUiState,
        reportUsesHistoricalSnapshot,
    ) { baseState, reportUsesHistoricalSnapshot ->
        baseState.copy(
            reportUsesHistoricalSnapshot = reportUsesHistoricalSnapshot,
        )
    }

    val uiState: StateFlow<HearWellUiState> = combine(
        uiStateWithoutTone,
        tonePlayer.state,
    ) { baseState, tonePlaybackState ->
        baseState.copy(
            tonePlaybackState = tonePlaybackState,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HearWellUiState(),
    )

    fun updateDisplayName(displayName: String) {
        formState.value = formState.value.copy(displayName = displayName)
    }

    fun updateExperience(experience: ListeningExperience) {
        formState.value = formState.value.copy(listeningExperience = experience)
    }

    fun updateFittingSource(source: FittingSource) {
        formState.value = formState.value.copy(fittingSource = source)
    }

    fun updatePreferredMode(mode: ControlMode) {
        formState.value = formState.value.copy(preferredMode = mode)
    }

    fun saveOnboardingProfile() {
        val currentForm = formState.value
        val trimmedName = currentForm.displayName.trim()
        if (trimmedName.isEmpty()) return

        viewModelScope.launch {
            val profile = HearingProfile(
                displayName = trimmedName,
                listeningExperience = currentForm.listeningExperience,
                fittingSource = currentForm.fittingSource,
                preferredMode = currentForm.preferredMode,
            )
            profileStore.saveProfile(profile)
            destinationState.value = AppDestination.DASHBOARD
        }
    }

    fun openDashboard() {
        clearTransientSelections()
        destinationState.value = AppDestination.DASHBOARD
    }

    fun openProfile() {
        clearTransientSelections()
        destinationState.value = AppDestination.PROFILE
    }

    fun openSelfTest() {
        val profile = uiState.value.savedProfile
        val seedDraft = profile?.selfTestResult?.toDraft()
        selfTestSeedDraft.value = seedDraft
        selfTestDraft.value = when {
            seedDraft != null && profile.selfTestResult?.sessionConfidenceScore()?.let { it < 65 } == true -> {
                seedDraft.copy(retestReason = RetestReason.LOW_CONFIDENCE)
            }
            seedDraft != null -> seedDraft
            else -> SelfTestDraft()
        }
        destinationState.value = AppDestination.SELF_TEST
        reviewBaselineDraft.value = null
    }

    fun updateSelfTestBand(value: Float) {
        val draft = selfTestDraft.value
        val bandIndex = ((draft.step - 1).coerceAtLeast(0).coerceAtMost(draft.totalSteps - 3)) / 2
        val band = draft.bands[bandIndex]
        val rounded = value.toInt().coerceIn(0, 100)
        val updatedDraft = if (draft.step % 2 == 1) {
            draft.copy(leftEar = draft.leftEar.withBand(band, rounded))
        } else {
            draft.copy(rightEar = draft.rightEar.withBand(band, rounded))
        }
        selfTestDraft.value = updatedDraft
    }

    fun updateReviewBand(
        bandIndex: Int,
        isLeftEar: Boolean,
        value: Float,
    ) {
        val draft = selfTestDraft.value
        val safeIndex = bandIndex.coerceIn(0, draft.bands.lastIndex)
        val band = draft.bands[safeIndex]
        val rounded = value.toInt().coerceIn(0, 100)
        selfTestDraft.value = if (isLeftEar) {
            draft.copy(leftEar = draft.leftEar.withBand(band, rounded))
        } else {
            draft.copy(rightEar = draft.rightEar.withBand(band, rounded))
        }
    }

    fun updateComfortLevel(value: Float) {
        selfTestDraft.value = selfTestDraft.value.copy(comfortLevel = value.coerceIn(10f, 70f))
    }

    fun updateSelfTestSpeechFocus(value: Float) {
        selfTestDraft.value = selfTestDraft.value.copy(speechFocus = value)
    }

    fun updateSelfTestTransducerType(transducerType: TransducerType) {
        selfTestDraft.value = selfTestDraft.value.copy(transducerType = transducerType)
    }

    fun updateRetestReason(retestReason: RetestReason) {
        selfTestDraft.value = selfTestDraft.value.copy(retestReason = retestReason)
    }

    fun updateRetestReasonNote(note: String) {
        selfTestDraft.value = selfTestDraft.value.copy(retestReasonNote = note.take(120))
    }

    fun updateSelfTestAmbientNoiseNote(note: String) {
        selfTestDraft.value = selfTestDraft.value.copy(ambientNoiseNote = note.take(120))
    }

    fun updateSelfTestOperatorName(name: String) {
        selfTestDraft.value = selfTestDraft.value.copy(operatorName = name.take(60))
    }

    fun updateQuietEnvironmentConfirmed(isConfirmed: Boolean) {
        selfTestDraft.value = selfTestDraft.value.copy(quietEnvironmentConfirmed = isConfirmed)
    }

    fun updateWiredDevicePreferred(isPreferred: Boolean) {
        selfTestDraft.value = selfTestDraft.value.copy(wiredDevicePreferred = isPreferred)
    }

    fun updateBluetoothDspDisabled(isDisabled: Boolean) {
        selfTestDraft.value = selfTestDraft.value.copy(bluetoothDspDisabled = isDisabled)
    }

    fun updateHistoryReasonFilter(reason: RetestReason?) {
        historyControlsState.value = historyControlsState.value.copy(selectedReasonFilter = reason)
    }

    fun toggleHistoryLowConfidenceFilter() {
        historyControlsState.value = historyControlsState.value.copy(
            showOnlyLowConfidence = !historyControlsState.value.showOnlyLowConfidence,
        )
    }

    fun updateHistorySort(sort: HistorySort) {
        historyControlsState.value = historyControlsState.value.copy(historySort = sort)
    }

    fun nextSelfTestStep() {
        val nextStep = (selfTestDraft.value.step + 1).coerceAtMost(selfTestDraft.value.totalSteps - 1)
        selfTestDraft.value = selfTestDraft.value.copy(step = nextStep)
        if (nextStep == selfTestDraft.value.totalSteps - 1) {
            destinationState.value = AppDestination.SELF_TEST
        }
    }

    fun previousSelfTestStep() {
        selfTestDraft.value = selfTestDraft.value.copy(
            step = (selfTestDraft.value.step - 1).coerceAtLeast(0),
        )
    }

    fun openSelfTestReview() {
        if (reviewBaselineDraft.value == null) {
            reviewBaselineDraft.value = selfTestDraft.value
        }
        destinationState.value = AppDestination.SELF_TEST_REVIEW
    }

    fun returnToSelfTestEditing() {
        destinationState.value = AppDestination.SELF_TEST
    }

    fun revertReviewEdits() {
        reviewBaselineDraft.value?.let { baseline ->
            selfTestDraft.value = baseline
        }
    }

    fun discardSelfTestDraft() {
        selfTestDraft.value = SelfTestDraft()
        selfTestSeedDraft.value = null
        reviewBaselineDraft.value = null
        destinationState.value = AppDestination.PROFILE
    }

    fun openHistoryResult(index: Int) {
        val profile = uiState.value.savedProfile ?: return
        val result = profile.selfTestHistory.getOrNull(index) ?: return
        selectedReportResult.value = null
        reportUsesHistoricalSnapshot.value = false
        selectedHistoryIndex.value = index
        selectedHistoryResult.value = result
        destinationState.value = AppDestination.HISTORY_DETAIL
    }

    fun openLatestReport() {
        val profile = uiState.value.savedProfile ?: return
        val result = profile.selfTestResult ?: return
        selectedReportResult.value = result
        reportUsesHistoricalSnapshot.value = false
        destinationState.value = AppDestination.REPORT
    }

    fun openSelectedHistoryReport() {
        val result = selectedHistoryResult.value ?: return
        selectedReportResult.value = result
        reportUsesHistoricalSnapshot.value = true
        destinationState.value = AppDestination.REPORT
    }

    fun closeReport() {
        selectedReportResult.value = null
        destinationState.value = if (reportUsesHistoricalSnapshot.value && selectedHistoryResult.value != null) {
            AppDestination.HISTORY_DETAIL
        } else {
            AppDestination.PROFILE
        }
    }

    fun promoteSelectedHistoryResult() {
        val profile = uiState.value.savedProfile ?: return
        val selectedResult = selectedHistoryResult.value ?: return
        val selectedIndex = selectedHistoryIndex.value ?: return
        val remainingHistory = profile.selfTestHistory.filterIndexed { index, _ -> index != selectedIndex }

        viewModelScope.launch {
            val updatedProfile = profile.copy(
                fittingSource = FittingSource.SELF_TEST,
                preferredMode = if (selectedResult.speechFocus > 66) ControlMode.ADVANCED else profile.preferredMode,
                selfTestResult = selectedResult,
                selfTestHistory = listOfNotNull(profile.selfTestResult) + remainingHistory.take(4),
            )
            profileStore.saveProfile(updatedProfile)
            audioEngine.configure(updatedProfile)
            clearTransientSelections()
            destinationState.value = AppDestination.PROFILE
        }
    }

    fun completeSelfTest() {
        val profile = uiState.value.savedProfile ?: return
        val draft = selfTestDraft.value
        val comfort = draft.comfortLevel.toInt()
        val normalizedLeft = normalizeEarThresholds(draft.leftEar, comfort)
        val normalizedRight = normalizeEarThresholds(draft.rightEar, comfort)
        val average = (normalizedLeft.average() + normalizedRight.average()) / 2f
        val recommendedBoost = ((average - comfort) / 8f).toInt().coerceIn(2, 12)
        val result = SelfTestResult(
            calibration = ComfortCalibration(comfortLevel = comfort),
            leftEar = normalizedLeft,
            rightEar = normalizedRight,
            speechFocus = draft.speechFocus.toInt(),
            recommendedBoostDb = recommendedBoost,
            transducerType = draft.transducerType,
            retestReason = draft.retestReason,
            retestReasonNote = draft.retestReasonNote.trim(),
            ambientNoiseNote = draft.ambientNoiseNote.trim(),
            operatorName = draft.operatorName.trim(),
            quietEnvironmentConfirmed = draft.quietEnvironmentConfirmed,
            wiredDevicePreferred = draft.wiredDevicePreferred,
            bluetoothDspDisabled = draft.bluetoothDspDisabled,
            testedAtEpochMillis = Instant.now().toEpochMilli(),
            schemaVersion = 1,
        )

        viewModelScope.launch {
            val updatedProfile = profile.copy(
                fittingSource = if (profile.fittingSource == FittingSource.AUDIOLOGIST) {
                    FittingSource.AUDIOLOGIST
                } else {
                    FittingSource.SELF_TEST
                },
                preferredMode = if (draft.speechFocus > 66f) ControlMode.ADVANCED else profile.preferredMode,
                selfTestResult = result,
                selfTestHistory = listOfNotNull(profile.selfTestResult) + profile.selfTestHistory.take(4),
            )
            profileStore.saveProfile(updatedProfile)
            audioEngine.configure(updatedProfile)
            selfTestDraft.value = SelfTestDraft()
            selfTestSeedDraft.value = null
            reviewBaselineDraft.value = null
            destinationState.value = AppDestination.PROFILE
        }
    }

    fun toggleAudioEngine() {
        val profile = uiState.value.savedProfile ?: return
        audioEngine.toggle(profile)
    }

    fun cycleAudioEngineMode() {
        val profile = uiState.value.savedProfile ?: return
        audioEngine.cycleMode(profile)
    }

    fun updateMicrophonePermission(isGranted: Boolean) {
        audioEngine.updateMicrophonePermission(isGranted)
    }

    fun playCurrentSelfTestTone() {
        val draft = selfTestDraft.value
        if (draft.step == draft.totalSteps - 1) return

        if (draft.step == 0) {
            tonePlayer.playCalibrationTone(draft.comfortLevel)
            return
        }

        val band = draft.bands[((draft.step - 1) / 2).coerceAtMost(draft.bands.lastIndex)]
        val ear = if (draft.step % 2 == 1) ToneEar.LEFT else ToneEar.RIGHT
        tonePlayer.play(
            band = band,
            ear = ear,
            comfortLevel = draft.comfortLevel,
        )
    }

    override fun onCleared() {
        audioEngine.release()
        tonePlayer.release()
        super.onCleared()
    }

    private fun clearTransientSelections() {
        selectedHistoryIndex.value = null
        selectedHistoryResult.value = null
        selectedReportResult.value = null
        reportUsesHistoricalSnapshot.value = false
        selfTestSeedDraft.value = null
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HearWellViewModel(application) as T
                }
            }
    }
}

private fun normalizeEarThresholds(
    thresholds: EarThresholds,
    comfortLevel: Int,
): EarThresholds {
    fun normalize(value: Int): Int = value.coerceIn(comfortLevel + 6, 100)

    return EarThresholds(
        low500 = normalize(thresholds.low500),
        mid1000 = normalize(thresholds.mid1000),
        presence2000 = normalize(thresholds.presence2000),
        speech4000 = normalize(thresholds.speech4000),
    )
}

private fun SelfTestResult.toDraft(): SelfTestDraft =
    SelfTestDraft(
        comfortLevel = calibration.comfortLevel.toFloat(),
        leftEar = leftEar,
        rightEar = rightEar,
        speechFocus = speechFocus.toFloat(),
        transducerType = transducerType,
        retestReason = retestReason,
        retestReasonNote = retestReasonNote,
        ambientNoiseNote = ambientNoiseNote,
        operatorName = operatorName,
        quietEnvironmentConfirmed = quietEnvironmentConfirmed,
        wiredDevicePreferred = wiredDevicePreferred,
        bluetoothDspDisabled = bluetoothDspDisabled,
    )
