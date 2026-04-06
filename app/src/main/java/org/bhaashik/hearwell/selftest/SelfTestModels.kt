package org.bhaashik.hearwell.selftest

import org.bhaashik.hearwell.model.EarThresholds
import org.bhaashik.hearwell.model.ResultSource
import org.bhaashik.hearwell.model.RetestReason
import org.bhaashik.hearwell.model.TestBand
import org.bhaashik.hearwell.model.TransducerType

data class SelfTestDraft(
    val step: Int = 0,
    val comfortLevel: Float = 32f,
    val leftEar: EarThresholds = EarThresholds(24, 28, 34, 42, 48, 52),
    val rightEar: EarThresholds = EarThresholds(26, 30, 36, 45, 50, 54),
    val speechFocus: Float = 50f,
    val resultSource: ResultSource = ResultSource.SELF_TEST,
    val transducerType: TransducerType = TransducerType.WIRED_EARPHONES,
    val retestReason: RetestReason = RetestReason.INITIAL_SETUP,
    val retestReasonNote: String = "",
    val ambientNoiseNote: String = "",
    val operatorName: String = "",
    val quietEnvironmentConfirmed: Boolean = true,
    val wiredDevicePreferred: Boolean = true,
    val bluetoothDspDisabled: Boolean = true,
) {
    val bands: List<TestBand> = TestBand.entries.toList()
    val totalSteps: Int = bands.size * 2 + 2
}
