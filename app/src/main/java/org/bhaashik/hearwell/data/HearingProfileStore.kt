package org.bhaashik.hearwell.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.bhaashik.hearwell.model.ControlMode
import org.bhaashik.hearwell.model.ComfortCalibration
import org.bhaashik.hearwell.model.EarThresholds
import org.bhaashik.hearwell.model.FittingSource
import org.bhaashik.hearwell.model.HearingProfile
import org.bhaashik.hearwell.model.ListeningExperience
import org.bhaashik.hearwell.model.ResultSource
import org.bhaashik.hearwell.model.RetestReason
import org.bhaashik.hearwell.model.RouteClass
import org.bhaashik.hearwell.model.RouteValidationScope
import org.bhaashik.hearwell.model.RouteValidationResult
import org.bhaashik.hearwell.model.SelfTestResult
import org.bhaashik.hearwell.model.TestRigPreset
import org.bhaashik.hearwell.model.TransducerType
import java.io.IOException
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private const val STORE_NAME = "hearing_profile"

private val Context.profileDataStore by preferencesDataStore(name = STORE_NAME)

class HearingProfileStore(
    private val context: Context,
) {
    val profile: Flow<HearingProfile?> = context.profileDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map(::mapProfile)

    suspend fun saveProfile(profile: HearingProfile) {
        context.profileDataStore.edit { preferences ->
            preferences[Keys.displayName] = profile.displayName
            preferences[Keys.listeningExperience] = profile.listeningExperience.name
            preferences[Keys.fittingSource] = profile.fittingSource.name
            preferences[Keys.preferredMode] = profile.preferredMode.name
            profile.testRigPreset?.let {
                preferences[Keys.testRigPreset] = it.name
            } ?: preferences.remove(Keys.testRigPreset)
            profile.preferredMonitorRouteClass?.let {
                preferences[Keys.preferredMonitorRouteClass] = it.name
            } ?: preferences.remove(Keys.preferredMonitorRouteClass)
            profile.preferredAmplifyRouteClass?.let {
                preferences[Keys.preferredAmplifyRouteClass] = it.name
            } ?: preferences.remove(Keys.preferredAmplifyRouteClass)
            preferences[Keys.selfTestHistory] = encodeHistory(profile.selfTestHistory)
            preferences[Keys.routeValidationHistory] = encodeRouteValidationHistory(profile.routeValidationHistory)
            profile.selfTestResult?.let { selfTest ->
                preferences[Keys.leftLow250] = selfTest.leftEar.low250
                preferences[Keys.leftLow500] = selfTest.leftEar.low500
                preferences[Keys.leftMid1000] = selfTest.leftEar.mid1000
                preferences[Keys.leftPresence2000] = selfTest.leftEar.presence2000
                preferences[Keys.leftSpeech4000] = selfTest.leftEar.speech4000
                preferences[Keys.leftBrilliance6000] = selfTest.leftEar.brilliance6000
                preferences[Keys.rightLow250] = selfTest.rightEar.low250
                preferences[Keys.rightLow500] = selfTest.rightEar.low500
                preferences[Keys.rightMid1000] = selfTest.rightEar.mid1000
                preferences[Keys.rightPresence2000] = selfTest.rightEar.presence2000
                preferences[Keys.rightSpeech4000] = selfTest.rightEar.speech4000
                preferences[Keys.rightBrilliance6000] = selfTest.rightEar.brilliance6000
                preferences[Keys.comfortLevel] = selfTest.calibration.comfortLevel
                preferences[Keys.speechFocus] = selfTest.speechFocus
                preferences[Keys.recommendedBoostDb] = selfTest.recommendedBoostDb
                preferences[Keys.resultSource] = selfTest.resultSource.name
                preferences[Keys.transducerType] = selfTest.transducerType.name
                preferences[Keys.retestReason] = selfTest.retestReason.name
                preferences[Keys.retestReasonNote] = selfTest.retestReasonNote
                preferences[Keys.ambientNoiseNote] = selfTest.ambientNoiseNote
                preferences[Keys.operatorName] = selfTest.operatorName
                preferences[Keys.quietEnvironmentConfirmed] = selfTest.quietEnvironmentConfirmed.toString()
                preferences[Keys.wiredDevicePreferred] = selfTest.wiredDevicePreferred.toString()
                preferences[Keys.bluetoothDspDisabled] = selfTest.bluetoothDspDisabled.toString()
                preferences[Keys.testedAtEpochMillis] = selfTest.testedAtEpochMillis
                preferences[Keys.schemaVersion] = selfTest.schemaVersion
            } ?: run {
                preferences.remove(Keys.leftLow250)
                preferences.remove(Keys.leftLow500)
                preferences.remove(Keys.leftMid1000)
                preferences.remove(Keys.leftPresence2000)
                preferences.remove(Keys.leftSpeech4000)
                preferences.remove(Keys.leftBrilliance6000)
                preferences.remove(Keys.rightLow250)
                preferences.remove(Keys.rightLow500)
                preferences.remove(Keys.rightMid1000)
                preferences.remove(Keys.rightPresence2000)
                preferences.remove(Keys.rightSpeech4000)
                preferences.remove(Keys.rightBrilliance6000)
                preferences.remove(Keys.comfortLevel)
                preferences.remove(Keys.speechFocus)
                preferences.remove(Keys.recommendedBoostDb)
                preferences.remove(Keys.resultSource)
                preferences.remove(Keys.transducerType)
                preferences.remove(Keys.retestReason)
                preferences.remove(Keys.retestReasonNote)
                preferences.remove(Keys.ambientNoiseNote)
                preferences.remove(Keys.operatorName)
                preferences.remove(Keys.quietEnvironmentConfirmed)
                preferences.remove(Keys.wiredDevicePreferred)
                preferences.remove(Keys.bluetoothDspDisabled)
                preferences.remove(Keys.testedAtEpochMillis)
                preferences.remove(Keys.schemaVersion)
            }
        }
    }

    private fun mapProfile(preferences: Preferences): HearingProfile? {
        val displayName = preferences[Keys.displayName]?.trim().orEmpty()
        val experience = preferences[Keys.listeningExperience]?.enumValueOrNull<ListeningExperience>()
        val fittingSource = preferences[Keys.fittingSource]?.enumValueOrNull<FittingSource>()
        val preferredMode = preferences[Keys.preferredMode]?.enumValueOrNull<ControlMode>()
        val testRigPreset = preferences[Keys.testRigPreset]?.storedTestRigPresetOrNull()
        val preferredMonitorRouteClass = preferences[Keys.preferredMonitorRouteClass]?.enumValueOrNull<RouteClass>()
            ?: preferences[Keys.preferredLiveAssistRouteClass]?.enumValueOrNull<RouteClass>()
        val preferredAmplifyRouteClass = preferences[Keys.preferredAmplifyRouteClass]?.enumValueOrNull<RouteClass>()
            ?: preferences[Keys.preferredLiveAssistRouteClass]?.enumValueOrNull<RouteClass>()

        if (displayName.isEmpty() || experience == null || fittingSource == null || preferredMode == null) {
            return null
        }

        val leftEar = thresholdsFromPreferences(
            low250 = preferences[Keys.leftLow250],
            low500 = preferences[Keys.leftLow500],
            mid1000 = preferences[Keys.leftMid1000],
            presence2000 = preferences[Keys.leftPresence2000],
            speech4000 = preferences[Keys.leftSpeech4000],
            brilliance6000 = preferences[Keys.leftBrilliance6000],
        )
        val rightEar = thresholdsFromPreferences(
            low250 = preferences[Keys.rightLow250],
            low500 = preferences[Keys.rightLow500],
            mid1000 = preferences[Keys.rightMid1000],
            presence2000 = preferences[Keys.rightPresence2000],
            speech4000 = preferences[Keys.rightSpeech4000],
            brilliance6000 = preferences[Keys.rightBrilliance6000],
        )
        val comfortLevel = preferences[Keys.comfortLevel]
        val speechFocus = preferences[Keys.speechFocus]
        val recommendedBoostDb = preferences[Keys.recommendedBoostDb]
        val resultSource = preferences[Keys.resultSource]?.enumValueOrNull<ResultSource>() ?: ResultSource.SELF_TEST
        val transducerType = preferences[Keys.transducerType]?.enumValueOrNull<TransducerType>()
        val retestReason = preferences[Keys.retestReason]?.enumValueOrNull<RetestReason>() ?: RetestReason.INITIAL_SETUP
        val retestReasonNote = preferences[Keys.retestReasonNote].orEmpty()
        val testedAtEpochMillis = preferences[Keys.testedAtEpochMillis]
        val schemaVersion = preferences[Keys.schemaVersion]
        val ambientNoiseNote = preferences[Keys.ambientNoiseNote].orEmpty()
        val operatorName = preferences[Keys.operatorName].orEmpty()
        val quietEnvironmentConfirmed = preferences[Keys.quietEnvironmentConfirmed]?.toBooleanStrictOrNull() ?: false
        val wiredDevicePreferred = preferences[Keys.wiredDevicePreferred]?.toBooleanStrictOrNull() ?: false
        val bluetoothDspDisabled = preferences[Keys.bluetoothDspDisabled]?.toBooleanStrictOrNull() ?: false
        val selfTestHistory = decodeHistory(preferences[Keys.selfTestHistory].orEmpty())
        val routeValidationHistory = decodeRouteValidationHistory(preferences[Keys.routeValidationHistory].orEmpty())

        val selfTestResult =
            if (leftEar != null && rightEar != null && comfortLevel != null && speechFocus != null && recommendedBoostDb != null && transducerType != null && testedAtEpochMillis != null && schemaVersion != null) {
                SelfTestResult(
                    resultSource = resultSource,
                    calibration = ComfortCalibration(comfortLevel = comfortLevel),
                    leftEar = leftEar,
                    rightEar = rightEar,
                    speechFocus = speechFocus,
                    recommendedBoostDb = recommendedBoostDb,
                    transducerType = transducerType,
                    retestReason = retestReason,
                    retestReasonNote = retestReasonNote,
                    ambientNoiseNote = ambientNoiseNote,
                    operatorName = operatorName,
                    quietEnvironmentConfirmed = quietEnvironmentConfirmed,
                    wiredDevicePreferred = wiredDevicePreferred,
                    bluetoothDspDisabled = bluetoothDspDisabled,
                    testedAtEpochMillis = testedAtEpochMillis,
                    schemaVersion = schemaVersion,
                )
            } else {
                null
            }

        return HearingProfile(
            displayName = displayName,
            listeningExperience = experience,
            fittingSource = fittingSource,
            preferredMode = preferredMode,
            testRigPreset = testRigPreset,
            preferredMonitorRouteClass = preferredMonitorRouteClass,
            preferredAmplifyRouteClass = preferredAmplifyRouteClass,
            selfTestResult = selfTestResult,
            selfTestHistory = selfTestHistory,
            routeValidationHistory = routeValidationHistory,
        )
    }

    private fun thresholdsFromPreferences(
        low250: Int?,
        low500: Int?,
        mid1000: Int?,
        presence2000: Int?,
        speech4000: Int?,
        brilliance6000: Int?,
    ): EarThresholds? {
        if (low500 == null || mid1000 == null || presence2000 == null || speech4000 == null) return null
        return EarThresholds(
            low250 = low250 ?: low500,
            low500 = low500,
            mid1000 = mid1000,
            presence2000 = presence2000,
            speech4000 = speech4000,
            brilliance6000 = brilliance6000 ?: speech4000,
        )
    }

    private object Keys {
        val displayName = stringPreferencesKey("display_name")
        val listeningExperience = stringPreferencesKey("listening_experience")
        val fittingSource = stringPreferencesKey("fitting_source")
        val preferredMode = stringPreferencesKey("preferred_mode")
        val testRigPreset = stringPreferencesKey("test_rig_preset")
        val preferredLiveAssistRouteClass = stringPreferencesKey("preferred_live_assist_route_class")
        val preferredMonitorRouteClass = stringPreferencesKey("preferred_monitor_route_class")
        val preferredAmplifyRouteClass = stringPreferencesKey("preferred_amplify_route_class")
        val leftLow250 = intPreferencesKey("left_low_250")
        val leftLow500 = intPreferencesKey("left_low_500")
        val leftMid1000 = intPreferencesKey("left_mid_1000")
        val leftPresence2000 = intPreferencesKey("left_presence_2000")
        val leftSpeech4000 = intPreferencesKey("left_speech_4000")
        val leftBrilliance6000 = intPreferencesKey("left_brilliance_6000")
        val rightLow250 = intPreferencesKey("right_low_250")
        val rightLow500 = intPreferencesKey("right_low_500")
        val rightMid1000 = intPreferencesKey("right_mid_1000")
        val rightPresence2000 = intPreferencesKey("right_presence_2000")
        val rightSpeech4000 = intPreferencesKey("right_speech_4000")
        val rightBrilliance6000 = intPreferencesKey("right_brilliance_6000")
        val comfortLevel = intPreferencesKey("comfort_level")
        val speechFocus = intPreferencesKey("speech_focus")
        val recommendedBoostDb = intPreferencesKey("recommended_boost_db")
        val resultSource = stringPreferencesKey("result_source")
        val transducerType = stringPreferencesKey("transducer_type")
        val retestReason = stringPreferencesKey("retest_reason")
        val retestReasonNote = stringPreferencesKey("retest_reason_note")
        val ambientNoiseNote = stringPreferencesKey("ambient_noise_note")
        val operatorName = stringPreferencesKey("operator_name")
        val quietEnvironmentConfirmed = stringPreferencesKey("quiet_environment_confirmed")
        val wiredDevicePreferred = stringPreferencesKey("wired_device_preferred")
        val bluetoothDspDisabled = stringPreferencesKey("bluetooth_dsp_disabled")
        val testedAtEpochMillis = longPreferencesKey("tested_at_epoch_millis")
        val schemaVersion = intPreferencesKey("self_test_schema_version")
        val selfTestHistory = stringPreferencesKey("self_test_history")
        val routeValidationHistory = stringPreferencesKey("route_validation_history")
    }
}

private fun encodeHistory(history: List<SelfTestResult>): String =
    history.joinToString(";") { result ->
        listOf(
            result.calibration.comfortLevel,
            result.leftEar.low250,
            result.leftEar.low500,
            result.leftEar.mid1000,
            result.leftEar.presence2000,
            result.leftEar.speech4000,
            result.leftEar.brilliance6000,
            result.rightEar.low250,
            result.rightEar.low500,
            result.rightEar.mid1000,
            result.rightEar.presence2000,
            result.rightEar.speech4000,
            result.rightEar.brilliance6000,
            result.speechFocus,
            result.recommendedBoostDb,
            encodeValue(result.resultSource.name),
            encodeValue(result.transducerType.name),
            encodeValue(result.retestReason.name),
            encodeValue(result.retestReasonNote),
            encodeValue(result.ambientNoiseNote),
            encodeValue(result.operatorName),
            result.quietEnvironmentConfirmed,
            result.wiredDevicePreferred,
            result.bluetoothDspDisabled,
            result.testedAtEpochMillis,
            result.schemaVersion,
        ).joinToString(",")
    }

private fun decodeHistory(encoded: String): List<SelfTestResult> =
    encoded
        .split(";")
        .mapNotNull { record ->
            if (record.isBlank()) return@mapNotNull null
            val parts = record.split(",")
            if (parts.size !in setOf(13, 16, 19, 21, 22, 26)) return@mapNotNull null
            runCatching {
                val isSixBand = parts.size == 26
                SelfTestResult(
                    resultSource = if (isSixBand) {
                        decodeValue(parts[15]).enumValueOrNull<ResultSource>() ?: ResultSource.SELF_TEST
                    } else if (parts.size == 22) {
                        decodeValue(parts[11]).enumValueOrNull<ResultSource>() ?: ResultSource.SELF_TEST
                    } else {
                        ResultSource.SELF_TEST
                    },
                    calibration = ComfortCalibration(parts[0].toInt()),
                    leftEar = if (isSixBand) {
                        EarThresholds(
                            parts[1].toInt(),
                            parts[2].toInt(),
                            parts[3].toInt(),
                            parts[4].toInt(),
                            parts[5].toInt(),
                            parts[6].toInt(),
                        )
                    } else {
                        EarThresholds(
                            parts[1].toInt(),
                            parts[1].toInt(),
                            parts[2].toInt(),
                            parts[3].toInt(),
                            parts[4].toInt(),
                            parts[4].toInt(),
                        )
                    },
                    rightEar = if (isSixBand) {
                        EarThresholds(
                            parts[7].toInt(),
                            parts[8].toInt(),
                            parts[9].toInt(),
                            parts[10].toInt(),
                            parts[11].toInt(),
                            parts[12].toInt(),
                        )
                    } else {
                        EarThresholds(
                            parts[5].toInt(),
                            parts[5].toInt(),
                            parts[6].toInt(),
                            parts[7].toInt(),
                            parts[8].toInt(),
                            parts[8].toInt(),
                        )
                    },
                    speechFocus = parts[if (isSixBand) 13 else 9].toInt(),
                    recommendedBoostDb = parts[if (isSixBand) 14 else 10].toInt(),
                    transducerType = if (isSixBand) {
                        decodeValue(parts[16]).enumValueOrNull<TransducerType>() ?: TransducerType.OTHER
                    } else if (parts.size == 22) {
                        decodeValue(parts[12]).enumValueOrNull<TransducerType>() ?: TransducerType.OTHER
                    } else if (parts.size >= 16) {
                        decodeValue(parts[11]).enumValueOrNull<TransducerType>() ?: TransducerType.OTHER
                    } else {
                        TransducerType.OTHER
                    },
                    retestReason = if (isSixBand) {
                        decodeValue(parts[17]).enumValueOrNull<RetestReason>() ?: RetestReason.OTHER
                    } else if (parts.size == 22) {
                        decodeValue(parts[13]).enumValueOrNull<RetestReason>() ?: RetestReason.OTHER
                    } else if (parts.size == 21) {
                        decodeValue(parts[12]).enumValueOrNull<RetestReason>() ?: RetestReason.OTHER
                    } else {
                        RetestReason.INITIAL_SETUP
                    },
                    retestReasonNote = if (isSixBand) decodeValue(parts[18]) else if (parts.size == 22) decodeValue(parts[14]) else if (parts.size == 21) decodeValue(parts[13]) else "",
                    ambientNoiseNote = if (isSixBand) decodeValue(parts[19]) else if (parts.size == 22) decodeValue(parts[15]) else if (parts.size == 21) decodeValue(parts[14]) else if (parts.size >= 16) decodeValue(parts[12]) else "",
                    operatorName = if (isSixBand) decodeValue(parts[20]) else if (parts.size == 22) decodeValue(parts[16]) else if (parts.size == 21) decodeValue(parts[15]) else if (parts.size >= 16) decodeValue(parts[13]) else "",
                    quietEnvironmentConfirmed = if (isSixBand) parts[21].toBooleanStrictOrNull() ?: false else if (parts.size == 22) parts[17].toBooleanStrictOrNull() ?: false else if (parts.size == 21) parts[16].toBooleanStrictOrNull() ?: false else if (parts.size == 19) parts[14].toBooleanStrictOrNull() ?: false else false,
                    wiredDevicePreferred = if (isSixBand) parts[22].toBooleanStrictOrNull() ?: false else if (parts.size == 22) parts[18].toBooleanStrictOrNull() ?: false else if (parts.size == 21) parts[17].toBooleanStrictOrNull() ?: false else if (parts.size == 19) parts[15].toBooleanStrictOrNull() ?: false else false,
                    bluetoothDspDisabled = if (isSixBand) parts[23].toBooleanStrictOrNull() ?: false else if (parts.size == 22) parts[19].toBooleanStrictOrNull() ?: false else if (parts.size == 21) parts[18].toBooleanStrictOrNull() ?: false else if (parts.size == 19) parts[16].toBooleanStrictOrNull() ?: false else false,
                    testedAtEpochMillis = parts[if (isSixBand) 24 else if (parts.size == 22) 20 else if (parts.size == 21) 19 else if (parts.size == 19) 17 else if (parts.size == 16) 14 else 11].toLong(),
                    schemaVersion = parts[if (isSixBand) 25 else if (parts.size == 22) 21 else if (parts.size == 21) 20 else if (parts.size == 19) 18 else if (parts.size == 16) 15 else 12].toInt(),
                )
            }.getOrNull()
        }

private fun encodeRouteValidationHistory(history: List<RouteValidationResult>): String =
    history.joinToString(";") { result ->
        listOf(
            encodeValue(result.routeClass.name),
            encodeValue(result.validationScope.name),
            encodeValue(result.routeLabel),
            encodeValue(result.routePolicyLabel),
            result.liveAssistAllowed,
            result.latencyMs,
            result.sampleRateHz,
            result.framesPerBurst,
            result.xRunCount,
            encodeValue(result.note),
            result.testedAtEpochMillis,
            encodeValue(result.inputRouteClass.name),
            encodeValue(result.inputRouteLabel),
            encodeValue(result.outputRouteClass.name),
            encodeValue(result.outputRouteLabel),
        ).joinToString(",")
    }

private fun decodeRouteValidationHistory(encoded: String): List<RouteValidationResult> =
    encoded.split(";").mapNotNull { record ->
        if (record.isBlank()) return@mapNotNull null
        val parts = record.split(",")
        if (parts.size != 9 && parts.size != 10 && parts.size != 11 && parts.size != 15) return@mapNotNull null
        runCatching {
            val outputRouteClass = if (parts.size >= 10) {
                decodeValue(parts[0]).enumValueOrNull<RouteClass>() ?: RouteClass.UNKNOWN
            } else {
                routeClassFromLegacyLabel(decodeValue(parts[0]))
            }
            val outputRouteLabel = decodeValue(parts[if (parts.size >= 11) 2 else if (parts.size == 10) 1 else 0])
            RouteValidationResult(
                inputRouteClass = if (parts.size == 15) {
                    decodeValue(parts[11]).enumValueOrNull<RouteClass>() ?: RouteClass.UNKNOWN
                } else {
                    RouteClass.UNKNOWN
                },
                inputRouteLabel = if (parts.size == 15) {
                    decodeValue(parts[12])
                } else {
                    "Unknown input route"
                },
                routeClass = outputRouteClass,
                validationScope = when (parts.size) {
                    15 -> decodeValue(parts[1]).enumValueOrNull<RouteValidationScope>() ?: RouteValidationScope.BOTH
                    11 -> decodeValue(parts[1]).enumValueOrNull<RouteValidationScope>() ?: RouteValidationScope.BOTH
                    10 -> RouteValidationScope.BOTH
                    else -> inferLegacyValidationScope(
                        routeClass = routeClassFromLegacyLabel(decodeValue(parts[0])),
                        liveAssistAllowed = parts[2].toBooleanStrictOrNull() ?: false,
                    )
                },
                routeLabel = outputRouteLabel,
                outputRouteClass = if (parts.size == 15) {
                    decodeValue(parts[13]).enumValueOrNull<RouteClass>() ?: outputRouteClass
                } else {
                    outputRouteClass
                },
                outputRouteLabel = if (parts.size == 15) {
                    decodeValue(parts[14])
                } else {
                    outputRouteLabel
                },
                routePolicyLabel = decodeValue(parts[if (parts.size >= 11) 3 else if (parts.size == 10) 2 else 1]),
                liveAssistAllowed = parts[if (parts.size >= 11) 4 else if (parts.size == 10) 3 else 2].toBooleanStrictOrNull() ?: false,
                latencyMs = parts[if (parts.size >= 11) 5 else if (parts.size == 10) 4 else 3].toInt(),
                sampleRateHz = parts[if (parts.size >= 11) 6 else if (parts.size == 10) 5 else 4].toInt(),
                framesPerBurst = parts[if (parts.size >= 11) 7 else if (parts.size == 10) 6 else 5].toInt(),
                xRunCount = parts[if (parts.size >= 11) 8 else if (parts.size == 10) 7 else 6].toInt(),
                note = decodeValue(parts[if (parts.size >= 11) 9 else if (parts.size == 10) 8 else 7]),
                testedAtEpochMillis = parts[if (parts.size >= 11) 10 else if (parts.size == 10) 9 else 8].toLong(),
            )
        }.getOrNull()
    }

private inline fun <reified T : Enum<T>> String.enumValueOrNull(): T? =
    runCatching { enumValueOf<T>(this) }.getOrNull()

private fun String.storedTestRigPresetOrNull(): TestRigPreset? = when (this) {
    "GALAXY_S21_FE_FIIO_STACK" -> TestRigPreset.PRIMARY_PORTABLE_DAC_WIRED_STACK
    else -> enumValueOrNull<TestRigPreset>()
}

private fun encodeValue(value: String): String =
    URLEncoder.encode(value, StandardCharsets.UTF_8.toString())

private fun decodeValue(value: String): String =
    URLDecoder.decode(value, StandardCharsets.UTF_8.toString())

private fun routeClassFromLegacyLabel(routeLabel: String): RouteClass {
    val normalized = routeLabel.lowercase()
    return when {
        "built-in mic" in normalized -> RouteClass.BUILT_IN_MIC
        "usb headset" in normalized -> RouteClass.USB_HEADSET
        "usb dac" in normalized -> RouteClass.USB_DAC
        "wired" in normalized -> RouteClass.WIRED
        "bluetooth le headset" in normalized -> RouteClass.BLUETOOTH_LE_HEADSET
        "bluetooth le broadcast" in normalized -> RouteClass.BLUETOOTH_LE_BROADCAST
        "bluetooth" in normalized -> RouteClass.BLUETOOTH_CLASSIC
        "speaker" in normalized -> RouteClass.BUILT_IN_SPEAKER
        else -> RouteClass.UNKNOWN
    }
}

private fun inferLegacyValidationScope(
    routeClass: RouteClass,
    liveAssistAllowed: Boolean,
): RouteValidationScope = when {
    liveAssistAllowed -> RouteValidationScope.BOTH
    routeClass == RouteClass.BUILT_IN_SPEAKER || routeClass == RouteClass.BLUETOOTH_LE_HEADSET -> RouteValidationScope.MONITOR
    else -> RouteValidationScope.AMPLIFY
}
