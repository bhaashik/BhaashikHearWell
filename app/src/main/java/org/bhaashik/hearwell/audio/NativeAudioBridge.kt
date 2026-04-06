package org.bhaashik.hearwell.audio

internal data class NativeEngineSnapshot(
    val initialized: Boolean,
    val running: Boolean,
    val sampleRateHz: Int,
    val framesPerBurst: Int,
    val latencyMs: Int,
    val inputLevelPercent: Int,
    val outputLevelPercent: Int,
    val xRunCount: Int,
    val backendLabel: String,
    val statusCode: Int,
    val statusMessage: String,
)

internal class NativeAudioBridge {
    private var nativeHandle: Long = nativeCreateEngine()

    fun isValid(): Boolean = nativeHandle != 0L

    fun start(
        mode: AudioEngineMode,
        processingProfile: AudioProcessingProfile,
    ): Boolean = nativeHandle != 0L && nativeStart(
        nativeHandle,
        mode.ordinal,
        processingProfile.bandGainsDb,
        processingProfile.compressionThresholdLinear,
        processingProfile.compressionRatio,
        processingProfile.limiterCeilingLinear,
    )

    fun stop() {
        if (nativeHandle != 0L) {
            nativeStop(nativeHandle)
        }
    }

    fun setMode(
        mode: AudioEngineMode,
        processingProfile: AudioProcessingProfile,
    ) {
        if (nativeHandle != 0L) {
            nativeSetMode(
                nativeHandle,
                mode.ordinal,
                processingProfile.bandGainsDb,
                processingProfile.compressionThresholdLinear,
                processingProfile.compressionRatio,
                processingProfile.limiterCeilingLinear,
            )
        }
    }

    fun snapshot(): NativeEngineSnapshot? =
        if (nativeHandle == 0L) {
            null
        } else {
            nativeSnapshot(nativeHandle)
        }

    fun release() {
        if (nativeHandle != 0L) {
            nativeDestroyEngine(nativeHandle)
            nativeHandle = 0L
        }
    }

    private external fun nativeCreateEngine(): Long

    private external fun nativeDestroyEngine(handle: Long)

    private external fun nativeStart(
        handle: Long,
        modeOrdinal: Int,
        bandGainsDb: FloatArray,
        compressionThresholdLinear: Float,
        compressionRatio: Float,
        limiterCeilingLinear: Float,
    ): Boolean

    private external fun nativeStop(handle: Long)

    private external fun nativeSetMode(
        handle: Long,
        modeOrdinal: Int,
        bandGainsDb: FloatArray,
        compressionThresholdLinear: Float,
        compressionRatio: Float,
        limiterCeilingLinear: Float,
    )

    private external fun nativeSnapshot(handle: Long): NativeEngineSnapshot

    companion object {
        init {
            System.loadLibrary("hearwell_audio")
        }
    }
}
