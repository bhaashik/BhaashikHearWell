package org.bhaashik.hearwell.model

enum class ListeningExperience {
    FIRST_TIME,
    USED_HEARING_AIDS,
    TECHNICAL_USER,
}

enum class FittingSource {
    SELF_TEST,
    AUDIOLOGIST,
    QUICK_START,
}

enum class ControlMode {
    BASIC,
    ADVANCED,
    EXPERT,
}

enum class TestBand(
    val hzLabel: String,
) {
    LOW_500("500 Hz"),
    MID_1000("1 kHz"),
    PRESENCE_2000("2 kHz"),
    SPEECH_4000("4 kHz"),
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

data class EarThresholds(
    val low500: Int,
    val mid1000: Int,
    val presence2000: Int,
    val speech4000: Int,
) {
    fun average(): Int = (low500 + mid1000 + presence2000 + speech4000) / 4

    fun forBand(band: TestBand): Int = when (band) {
        TestBand.LOW_500 -> low500
        TestBand.MID_1000 -> mid1000
        TestBand.PRESENCE_2000 -> presence2000
        TestBand.SPEECH_4000 -> speech4000
    }

    fun withBand(
        band: TestBand,
        value: Int,
    ): EarThresholds = when (band) {
        TestBand.LOW_500 -> copy(low500 = value)
        TestBand.MID_1000 -> copy(mid1000 = value)
        TestBand.PRESENCE_2000 -> copy(presence2000 = value)
        TestBand.SPEECH_4000 -> copy(speech4000 = value)
    }
}

data class ComfortCalibration(
    val comfortLevel: Int,
)

data class SelfTestResult(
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

data class HearingProfile(
    val displayName: String,
    val listeningExperience: ListeningExperience,
    val fittingSource: FittingSource,
    val preferredMode: ControlMode,
    val selfTestResult: SelfTestResult? = null,
    val selfTestHistory: List<SelfTestResult> = emptyList(),
)
