#include <jni.h>
#include <oboe/Oboe.h>

#include <algorithm>
#include <array>
#include <atomic>
#include <cmath>
#include <memory>
#include <mutex>
#include <string>
#include <numbers>
#include <vector>

namespace {

constexpr int32_t kChannelCount = 1;
constexpr int32_t kLevelFloorDb = -60;
constexpr size_t kBandCount = 4;
constexpr float kBandFrequencies[kBandCount] = {500.0f, 1000.0f, 2000.0f, 4000.0f};
constexpr float kBandQ = 0.9f;

enum ModeOrdinal {
    MODE_OFF = 0,
    MODE_MONITOR = 1,
    MODE_AMPLIFY = 2,
};

class NativeEngine : public oboe::AudioStreamDataCallback, public oboe::AudioStreamErrorCallback {
public:
    NativeEngine() = default;

    ~NativeEngine() override {
        stop();
    }

    bool start(
        int modeOrdinal,
        const std::vector<float>& bandGainsDb,
        float compressionThreshold,
        float compressionRatio,
        float limiterCeiling
    ) {
        std::lock_guard<std::mutex> lock(mMutex);
        stopLocked();

        mModeOrdinal = modeOrdinal;
        setBandGainsLocked(bandGainsDb);
        mCompressionThreshold.store(compressionThreshold);
        mCompressionRatio.store(compressionRatio);
        mLimiterCeiling.store(limiterCeiling);
        mStatusCode.store(0);
        mStatusMessage = "Native Oboe engine active.";

        oboe::AudioStreamBuilder outputBuilder;
        outputBuilder.setDirection(oboe::Direction::Output);
        outputBuilder.setSharingMode(oboe::SharingMode::Exclusive);
        outputBuilder.setPerformanceMode(oboe::PerformanceMode::LowLatency);
        outputBuilder.setFormat(oboe::AudioFormat::Float);
        outputBuilder.setChannelCount(kChannelCount);
        outputBuilder.setDataCallback(this);
        outputBuilder.setErrorCallback(this);
        outputBuilder.setUsage(oboe::Usage::Media);
        outputBuilder.setContentType(oboe::ContentType::Speech);

        if (outputBuilder.openStream(mOutputStream) != oboe::Result::OK || !mOutputStream) {
            failLocked("Unable to open Oboe output stream.");
            return false;
        }

        oboe::AudioStreamBuilder inputBuilder;
        inputBuilder.setDirection(oboe::Direction::Input);
        inputBuilder.setSharingMode(oboe::SharingMode::Exclusive);
        inputBuilder.setPerformanceMode(oboe::PerformanceMode::LowLatency);
        inputBuilder.setInputPreset(oboe::InputPreset::VoiceRecognition);
        inputBuilder.setFormat(oboe::AudioFormat::Float);
        inputBuilder.setChannelCount(kChannelCount);
        inputBuilder.setSampleRate(mOutputStream->getSampleRate());

        if (inputBuilder.openStream(mInputStream) != oboe::Result::OK || !mInputStream) {
            failLocked("Unable to open Oboe input stream.");
            return false;
        }

        mReadBuffer.resize(static_cast<size_t>(std::max(mOutputStream->getFramesPerBurst(), 256)));
        mSampleRateHz.store(mOutputStream->getSampleRate());
        mFramesPerBurst.store(mOutputStream->getFramesPerBurst());
        mBackendLabel = std::string("Oboe/") + oboe::convertToText(mOutputStream->getAudioApi());
        updateDynamicsLocked();
        updateBandFiltersLocked();

        if (mInputStream->requestStart() != oboe::Result::OK) {
            failLocked("Unable to start Oboe input stream.");
            return false;
        }
        if (mOutputStream->requestStart() != oboe::Result::OK) {
            failLocked("Unable to start Oboe output stream.");
            return false;
        }

        mRunning.store(true);
        return true;
    }

    void stop() {
        std::lock_guard<std::mutex> lock(mMutex);
        stopLocked();
    }

    void setMode(
        int modeOrdinal,
        const std::vector<float>& bandGainsDb,
        float compressionThreshold,
        float compressionRatio,
        float limiterCeiling
    ) {
        std::lock_guard<std::mutex> lock(mMutex);
        mModeOrdinal.store(modeOrdinal);
        setBandGainsLocked(bandGainsDb);
        mCompressionThreshold.store(compressionThreshold);
        mCompressionRatio.store(compressionRatio);
        mLimiterCeiling.store(limiterCeiling);
        updateDynamicsLocked();
        updateBandFiltersLocked();
        mStatusMessage = modeOrdinal == MODE_AMPLIFY
            ? "Native multiband gain, WDRC, and limiter active."
            : "Native monitor path active.";
    }

    jobject snapshot(JNIEnv* env) const {
        jclass snapshotClass = env->FindClass("org/bhaashik/hearwell/audio/NativeEngineSnapshot");
        jmethodID constructor = env->GetMethodID(
            snapshotClass,
            "<init>",
            "(ZZIIIIIILjava/lang/String;ILjava/lang/String;)V"
        );

        jstring backend = env->NewStringUTF(mBackendLabel.c_str());
        jstring status = env->NewStringUTF(mStatusMessage.c_str());
        jobject snapshot = env->NewObject(
            snapshotClass,
            constructor,
            static_cast<jboolean>(mInitialized.load()),
            static_cast<jboolean>(mRunning.load()),
            static_cast<jint>(mSampleRateHz.load()),
            static_cast<jint>(mFramesPerBurst.load()),
            static_cast<jint>(mLatencyMs.load()),
            static_cast<jint>(mInputLevelPercent.load()),
            static_cast<jint>(mOutputLevelPercent.load()),
            static_cast<jint>(mXRunCount.load()),
            backend,
            static_cast<jint>(mStatusCode.load()),
            status
        );
        env->DeleteLocalRef(backend);
        env->DeleteLocalRef(status);
        return snapshot;
    }

    oboe::DataCallbackResult onAudioReady(
        oboe::AudioStream* audioStream,
        void* audioData,
        int32_t numFrames
    ) override {
        auto* output = static_cast<float*>(audioData);
        if (!mInputStream) {
            std::fill(output, output + numFrames, 0.0f);
            return oboe::DataCallbackResult::Continue;
        }

        if (static_cast<int32_t>(mReadBuffer.size()) < numFrames) {
            mReadBuffer.resize(static_cast<size_t>(numFrames));
        }

        auto readResult = mInputStream->read(mReadBuffer.data(), numFrames, 0);
        int32_t framesRead = readResult ? readResult.value() : 0;
        if (!readResult) {
            mStatusCode.store(-2);
            mStatusMessage = "Input read under-ran during native streaming.";
        }

        float inputRms = 0.0f;
        float outputRms = 0.0f;

        for (int32_t index = 0; index < numFrames; ++index) {
            const float inputSample = index < framesRead ? mReadBuffer[static_cast<size_t>(index)] : 0.0f;
            const float outputSample = std::clamp(processSample(inputSample), -1.0f, 1.0f);
            output[index] = outputSample;
            inputRms += inputSample * inputSample;
            outputRms += outputSample * outputSample;
        }

        updateLevels(numFrames, inputRms, outputRms);
        mLatencyMs.store(estimateLatencyMs(audioStream));
        if (auto xRunResult = audioStream->getXRunCount(); xRunResult) {
            mXRunCount.store(xRunResult.value());
        }
        mInitialized.store(true);
        return oboe::DataCallbackResult::Continue;
    }

    bool onError(oboe::AudioStream*, oboe::Result error) override {
        mStatusCode.store(static_cast<int>(error));
        mStatusMessage = std::string("Oboe stream error: ") + oboe::convertToText(error);
        mRunning.store(false);
        return false;
    }

    void onErrorAfterClose(oboe::AudioStream*, oboe::Result error) override {
        mStatusCode.store(static_cast<int>(error));
        mStatusMessage = std::string("Oboe stream closed after error: ") + oboe::convertToText(error);
        mRunning.store(false);
    }

private:
    struct Biquad {
        float b0 = 1.0f;
        float b1 = 0.0f;
        float b2 = 0.0f;
        float a1 = 0.0f;
        float a2 = 0.0f;
        float x1 = 0.0f;
        float x2 = 0.0f;
        float y1 = 0.0f;
        float y2 = 0.0f;

        float process(float input) {
            const float output = (b0 * input) + (b1 * x1) + (b2 * x2) - (a1 * y1) - (a2 * y2);
            x2 = x1;
            x1 = input;
            y2 = y1;
            y1 = output;
            return output;
        }

        void reset() {
            x1 = 0.0f;
            x2 = 0.0f;
            y1 = 0.0f;
            y2 = 0.0f;
        }
    };

    void stopLocked() {
        if (mInputStream) {
            mInputStream->requestStop();
            mInputStream->close();
            mInputStream.reset();
        }
        if (mOutputStream) {
            mOutputStream->requestStop();
            mOutputStream->close();
            mOutputStream.reset();
        }
        mRunning.store(false);
        mInitialized.store(false);
        mLatencyMs.store(0);
        mInputLevelPercent.store(0);
        mOutputLevelPercent.store(0);
        mXRunCount.store(0);
        resetBandFiltersLocked();
        if (mStatusCode.load() >= 0) {
            mStatusMessage = "Native Oboe engine stopped.";
        }
    }

    void failLocked(const char* message) {
        mStatusCode.store(-1);
        mStatusMessage = message;
        stopLocked();
    }

    float processSample(float inputSample) {
        if (mModeOrdinal.load() != MODE_AMPLIFY) {
            return inputSample;
        }

        float outputSample = inputSample;
        for (auto& filter : mBandFilters) {
            outputSample = filter.process(outputSample);
        }
        outputSample = applyCompression(outputSample);
        return applySoftLimiter(outputSample, mLimiterCeiling.load());
    }

    void setBandGainsLocked(const std::vector<float>& bandGainsDb) {
        for (size_t index = 0; index < kBandCount; ++index) {
            mBandGainsDb[index] = index < bandGainsDb.size() ? bandGainsDb[index] : 0.0f;
        }
    }

    void updateBandFiltersLocked() {
        const int sampleRate = mSampleRateHz.load();
        if (sampleRate <= 0) return;

        for (size_t index = 0; index < kBandCount; ++index) {
            mBandFilters[index] = createPeakingFilter(
                kBandFrequencies[index],
                mBandGainsDb[index],
                static_cast<float>(sampleRate),
                kBandQ
            );
        }
    }

    void resetBandFiltersLocked() {
        for (auto& filter : mBandFilters) {
            filter.reset();
        }
    }

    void updateDynamicsLocked() {
        const float sampleRate = static_cast<float>(mSampleRateHz.load());
        if (sampleRate <= 0.0f) return;

        mAttackCoeff = smoothingCoefficient(0.005f, sampleRate);
        mReleaseCoeff = smoothingCoefficient(0.08f, sampleRate);
        mEnvelope = 0.0f;
    }

    static Biquad createPeakingFilter(float centerHz, float gainDb, float sampleRate, float q) {
        Biquad filter;
        const float a = std::pow(10.0f, gainDb / 40.0f);
        const float omega = 2.0f * std::numbers::pi_v<float> * (centerHz / sampleRate);
        const float alpha = std::sin(omega) / (2.0f * q);
        const float cosOmega = std::cos(omega);

        const float b0 = 1.0f + (alpha * a);
        const float b1 = -2.0f * cosOmega;
        const float b2 = 1.0f - (alpha * a);
        const float a0 = 1.0f + (alpha / a);
        const float a1 = -2.0f * cosOmega;
        const float a2 = 1.0f - (alpha / a);

        filter.b0 = b0 / a0;
        filter.b1 = b1 / a0;
        filter.b2 = b2 / a0;
        filter.a1 = a1 / a0;
        filter.a2 = a2 / a0;
        return filter;
    }

    float applyCompression(float sample) {
        const float magnitude = std::abs(sample);
        if (magnitude > mEnvelope) {
            mEnvelope += (magnitude - mEnvelope) * mAttackCoeff;
        } else {
            mEnvelope += (magnitude - mEnvelope) * mReleaseCoeff;
        }

        const float threshold = std::clamp(mCompressionThreshold.load(), 0.05f, 0.95f);
        const float ratio = std::max(1.0f, mCompressionRatio.load());
        if (mEnvelope <= threshold) {
            return sample;
        }

        const float compressedEnvelope = threshold + ((mEnvelope - threshold) / ratio);
        const float gain = compressedEnvelope / std::max(mEnvelope, 1.0e-6f);
        return sample * gain;
    }

    static float smoothingCoefficient(float timeSeconds, float sampleRate) {
        return 1.0f - std::exp(-1.0f / std::max(timeSeconds * sampleRate, 1.0f));
    }

    static float applySoftLimiter(float sample, float ceiling) {
        const float safeCeiling = std::clamp(ceiling, 0.05f, 0.98f);
        const float magnitude = std::abs(sample);
        if (magnitude <= safeCeiling) {
            return sample;
        }

        const float excess = magnitude - safeCeiling;
        const float shaped = safeCeiling + ((1.0f - safeCeiling) * std::tanh(excess / (1.0f - safeCeiling)));
        return std::copysign(std::min(shaped, 1.0f), sample);
    }

    void updateLevels(int32_t numFrames, float inputRms, float outputRms) {
        const float safeFrames = std::max(1, numFrames);
        const float inputDb = 20.0f * std::log10(std::sqrt(inputRms / safeFrames) + 1.0e-6f);
        const float outputDb = 20.0f * std::log10(std::sqrt(outputRms / safeFrames) + 1.0e-6f);
        mInputLevelPercent.store(dbToPercent(inputDb));
        mOutputLevelPercent.store(dbToPercent(outputDb));
    }

    static int dbToPercent(float db) {
        const float normalized = (db - static_cast<float>(kLevelFloorDb)) / std::abs(static_cast<float>(kLevelFloorDb));
        return static_cast<int>(std::clamp(normalized * 100.0f, 0.0f, 100.0f));
    }

    static int estimateLatencyMs(oboe::AudioStream* stream) {
        if (stream == nullptr || stream->getSampleRate() <= 0) return 0;
        return static_cast<int>((stream->getFramesPerBurst() * 1000) / stream->getSampleRate());
    }

    mutable std::mutex mMutex;
    std::shared_ptr<oboe::AudioStream> mInputStream;
    std::shared_ptr<oboe::AudioStream> mOutputStream;
    std::vector<float> mReadBuffer;
    std::array<float, kBandCount> mBandGainsDb{0.0f, 0.0f, 0.0f, 0.0f};
    std::array<Biquad, kBandCount> mBandFilters{};
    float mAttackCoeff = 0.0f;
    float mReleaseCoeff = 0.0f;
    float mEnvelope = 0.0f;
    std::atomic<bool> mInitialized{false};
    std::atomic<bool> mRunning{false};
    std::atomic<int> mModeOrdinal{MODE_OFF};
    std::atomic<float> mCompressionThreshold{0.24f};
    std::atomic<float> mCompressionRatio{2.2f};
    std::atomic<float> mLimiterCeiling{0.78f};
    std::atomic<int> mSampleRateHz{0};
    std::atomic<int> mFramesPerBurst{0};
    std::atomic<int> mLatencyMs{0};
    std::atomic<int> mInputLevelPercent{0};
    std::atomic<int> mOutputLevelPercent{0};
    std::atomic<int> mXRunCount{0};
    std::atomic<int> mStatusCode{0};
    std::string mBackendLabel{"Oboe"};
    std::string mStatusMessage{"Native Oboe engine idle."};
};

NativeEngine* fromHandle(jlong handle) {
    return reinterpret_cast<NativeEngine*>(handle);
}

}  // namespace

extern "C" JNIEXPORT jlong JNICALL
Java_org_bhaashik_hearwell_audio_NativeAudioBridge_nativeCreateEngine(JNIEnv*, jobject) {
    return reinterpret_cast<jlong>(new NativeEngine());
}

extern "C" JNIEXPORT void JNICALL
Java_org_bhaashik_hearwell_audio_NativeAudioBridge_nativeDestroyEngine(JNIEnv*, jobject, jlong handle) {
    delete fromHandle(handle);
}

extern "C" JNIEXPORT jboolean JNICALL
Java_org_bhaashik_hearwell_audio_NativeAudioBridge_nativeStart(
    JNIEnv* env,
    jobject,
    jlong handle,
    jint modeOrdinal,
    jfloatArray bandGainsDb,
    jfloat compressionThreshold,
    jfloat compressionRatio,
    jfloat limiterCeiling
) {
    auto* engine = fromHandle(handle);
    if (engine == nullptr || bandGainsDb == nullptr) return static_cast<jboolean>(false);
    jsize size = env->GetArrayLength(bandGainsDb);
    std::vector<float> gains(static_cast<size_t>(size));
    env->GetFloatArrayRegion(bandGainsDb, 0, size, gains.data());
    return static_cast<jboolean>(engine->start(modeOrdinal, gains, compressionThreshold, compressionRatio, limiterCeiling));
}

extern "C" JNIEXPORT void JNICALL
Java_org_bhaashik_hearwell_audio_NativeAudioBridge_nativeStop(JNIEnv*, jobject, jlong handle) {
    auto* engine = fromHandle(handle);
    if (engine != nullptr) {
        engine->stop();
    }
}

extern "C" JNIEXPORT void JNICALL
Java_org_bhaashik_hearwell_audio_NativeAudioBridge_nativeSetMode(
    JNIEnv* env,
    jobject,
    jlong handle,
    jint modeOrdinal,
    jfloatArray bandGainsDb,
    jfloat compressionThreshold,
    jfloat compressionRatio,
    jfloat limiterCeiling
) {
    auto* engine = fromHandle(handle);
    if (engine != nullptr && bandGainsDb != nullptr) {
        jsize size = env->GetArrayLength(bandGainsDb);
        std::vector<float> gains(static_cast<size_t>(size));
        env->GetFloatArrayRegion(bandGainsDb, 0, size, gains.data());
        engine->setMode(modeOrdinal, gains, compressionThreshold, compressionRatio, limiterCeiling);
    }
}

extern "C" JNIEXPORT jobject JNICALL
Java_org_bhaashik_hearwell_audio_NativeAudioBridge_nativeSnapshot(JNIEnv* env, jobject, jlong handle) {
    auto* engine = fromHandle(handle);
    if (engine == nullptr) return nullptr;
    return engine->snapshot(env);
}
