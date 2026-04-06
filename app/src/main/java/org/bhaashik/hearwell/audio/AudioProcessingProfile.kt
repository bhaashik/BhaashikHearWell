package org.bhaashik.hearwell.audio

import java.util.Locale
import org.bhaashik.hearwell.model.ControlMode
import org.bhaashik.hearwell.model.HearingProfile
import org.bhaashik.hearwell.model.TestBand
import org.bhaashik.hearwell.model.TransducerType

internal val processingFrequenciesHz: IntArray = intArrayOf(250, 500, 1000, 2000, 4000, 6000)

internal data class AudioProcessingProfile(
    val presetLabel: String,
    val bandGainsDb: FloatArray,
    val compressionThresholdLinear: Float,
    val compressionRatio: Float,
    val limiterCeilingLinear: Float,
    val processingSummary: String,
    val tuningSummary: String,
    val monitorStatusText: String,
    val amplifyStatusText: String,
)

internal fun audioProcessingProfileFor(profile: HearingProfile): AudioProcessingProfile {
    val result = profile.selfTestResult
    val speechBias = (((result?.speechFocus ?: 50) - 50) / 50f).coerceIn(-1f, 1f)
    val defaults = floatArrayOf(3f, 3f, 4f, 5f, 6f, 6f)
    val bandGainsDb = floatArrayOf(
        (result?.bandBoostDb(TestBand.LOW_250)?.toFloat() ?: defaults[0]).coerceIn(0f, 12f),
        (result?.bandBoostDb(TestBand.LOW_500)?.toFloat() ?: defaults[1]).coerceIn(0f, 12f),
        (result?.bandBoostDb(TestBand.MID_1000)?.toFloat() ?: defaults[2]).coerceIn(0f, 12f),
        ((result?.bandBoostDb(TestBand.PRESENCE_2000)?.toFloat() ?: defaults[3]) + (speechBias * 1.0f)).coerceIn(0f, 12f),
        ((result?.bandBoostDb(TestBand.SPEECH_4000)?.toFloat() ?: defaults[4]) + (speechBias * 1.5f)).coerceIn(0f, 12f),
        ((result?.bandBoostDb(TestBand.BRILLIANCE_6000)?.toFloat() ?: defaults[5]) + (speechBias * 1.2f)).coerceIn(0f, 12f),
    )

    val comfortNormalized = ((result?.calibration?.comfortLevel ?: 60) / 100f).coerceIn(0f, 1f)
    val transducerAllowance = when (result?.transducerType ?: TransducerType.WIRED_EARPHONES) {
        TransducerType.WIRED_EARPHONES -> 0.06f
        TransducerType.WIRED_HEADPHONES -> 0.08f
        TransducerType.BLUETOOTH_EARPHONES -> 0.03f
        TransducerType.PHONE_SPEAKER -> 0.0f
        TransducerType.OTHER -> 0.04f
    }
    val limiterCeilingLinear = (0.52f + (comfortNormalized * 0.26f) + transducerAllowance).coerceIn(0.55f, 0.86f)
    val compressionThresholdLinear = (0.18f + (comfortNormalized * 0.12f) - (speechBias * 0.03f)).coerceIn(0.14f, 0.34f)
    val averageBoost = (
        (result?.bandBoostDb(TestBand.LOW_250) ?: defaults[0].toInt()) +
            (result?.bandBoostDb(TestBand.LOW_500) ?: defaults[1].toInt()) +
            (result?.bandBoostDb(TestBand.MID_1000) ?: defaults[2].toInt()) +
            (result?.bandBoostDb(TestBand.PRESENCE_2000) ?: defaults[3].toInt()) +
            (result?.bandBoostDb(TestBand.SPEECH_4000) ?: defaults[4].toInt()) +
            (result?.bandBoostDb(TestBand.BRILLIANCE_6000) ?: defaults[5].toInt())
        ) / 6f
    val compressionRatio = (1.8f + (averageBoost / 8f) + (speechBias * 0.35f)).coerceIn(1.8f, 3.2f)
    val presetLabel = audioPresetLabel(profile)

    val processingSummary = buildString {
        append("Prototype chain: ")
        append("${processingFrequenciesHz.size}-band EQ")
        append(" -> WDRC")
        append(" -> limiter")
        append(" | Bands ")
        append(formatBands(processingFrequenciesHz, bandGainsDb))
    }
    val tuningSummary = buildString {
        append("Threshold ")
        append(formatPercent(compressionThresholdLinear))
        append(" full-scale")
        append(" | Ratio ")
        append(String.format(Locale.US, "%.1f:1", compressionRatio))
        append(" | Ceiling ")
        append(formatPercent(limiterCeilingLinear))
        append(" full-scale")
    }

    return AudioProcessingProfile(
        presetLabel = presetLabel,
        bandGainsDb = bandGainsDb,
        compressionThresholdLinear = compressionThresholdLinear,
        compressionRatio = compressionRatio,
        limiterCeilingLinear = limiterCeilingLinear,
        processingSummary = processingSummary,
        tuningSummary = tuningSummary,
        monitorStatusText = "Running low-latency monitor mode with conservative EQ and output protection.",
        amplifyStatusText = "Running speech-first amplification with profile-driven EQ, WDRC, and comfort-aware limiting.",
    )
}

internal fun audioPresetLabel(profile: HearingProfile): String = when (profile.preferredMode) {
    ControlMode.BASIC -> "Speech assist"
    ControlMode.ADVANCED -> "Adaptive clarity"
    ControlMode.EXPERT -> "Manual tuning"
}

private fun formatBands(
    frequenciesHz: IntArray,
    bandGainsDb: FloatArray,
): String = frequenciesHz.mapIndexed { index, frequency ->
    "${frequencyLabel(frequency)}=${bandGainsDb[index].toInt()} dB"
}.joinToString(", ")

private fun formatPercent(value: Float): String = "${(value * 100).toInt()}%"

private fun frequencyLabel(frequencyHz: Int): String = when {
    frequencyHz >= 1000 && frequencyHz % 1000 == 0 -> "${frequencyHz / 1000}k"
    else -> frequencyHz.toString()
}
