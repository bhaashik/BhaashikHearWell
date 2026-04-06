#include <jni.h>
#include <oboe/Oboe.h>
#include "BiquadFilter.h"
#include "Compressor.h"
#include "Limiter.h"

#include <algorithm>
#include <atomic>
#include <cmath>
#include <memory>
#include <mutex>
#include <string>
#include <vector>

namespace {

constexpr int32_t kChannelCount = 1;
constexpr int kEqBandCount = 6;
constexpr float kEqBandFrequencies[kEqBandCount] = {250.0f, 500.0f, 1000.0f, 2000.0f, 4000.0f, 6000.0f};
constexpr float kEqBandQ = 1.2f;

class NativeEngine : public oboe::AudioStreamDataCallback, public oboe::AudioStreamErrorCallback {
public:
    NativeEngine() {
        mEqBands.resize(kEqBandCount);
    }

    ~NativeEngine() override {
        stop();
    }

    bool start(const float* bandGainsDb, float compressionThresholdLinear, float compressionRatio, float limiterCeilingLinear) {
        std::lock_guard<std::mutex> lock(mMutex);
        stopLocked();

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
        mLatencyMs.store(estimateLatencyMsLocked());
        mBackendLabel = std::string("Oboe/") + oboe::convertToText(mOutputStream->getAudioApi());

        updateBandsLocked(bandGainsDb);
        updateCompressorLocked(compressionThresholdLinear, compressionRatio);
        updateLimiterLocked(limiterCeilingLinear);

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

    void setMode(const float* bandGainsDb, float compressionThresholdLinear, float compressionRatio, float limiterCeilingLinear) {
        std::lock_guard<std::mutex> lock(mMutex);
        if (!mRunning.load()) return;
        updateBandsLocked(bandGainsDb);
        updateCompressorLocked(compressionThresholdLinear, compressionRatio);
        updateLimiterLocked(limiterCeilingLinear);
    }

    jobject snapshot(JNIEnv* env) const {
        std::lock_guard<std::mutex> lock(mMutex);
        jclass snapshotClass = env->FindClass("org/bhaashik/hearwell/audio/NativeEngineSnapshot");
        if (snapshotClass == nullptr) {
            return nullptr;
        }
        jmethodID constructor = env->GetMethodID(
            snapshotClass,
            "<init>",
            "(ZZIIIIIILjava/lang/String;ILjava/lang/String;)V"
        );
        if (constructor == nullptr) {
            return nullptr;
        }

        jstring backend = env->NewStringUTF(mBackendLabel.c_str());
        jstring status = env->NewStringUTF(mStatusMessage.c_str());
        jobject snapshot = env->NewObject(
            snapshotClass,
            constructor,
            static_cast<jboolean>(mInputStream != nullptr && mOutputStream != nullptr),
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
        oboe::AudioStream* /* audioStream */,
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
        if (!readResult) {
            mStatusCode.store(-2);
            mStatusMessage = "Input read under-ran during native streaming.";
        }

        const int32_t framesRead = readResult ? readResult.value() : 0;
        float inputPeak = 0.0f;
        float outputPeak = 0.0f;
        bool underrunDetected = framesRead < numFrames;
        for (int32_t index = 0; index < numFrames; ++index) {
            float sample = index < framesRead ? mReadBuffer[static_cast<size_t>(index)] : 0.0f;
            inputPeak = std::max(inputPeak, std::abs(sample));
            for (auto& band : mEqBands) {
                sample = band.process(sample);
            }
            sample = mCompressor.process(sample);
            sample = mLimiter.process(sample);
            outputPeak = std::max(outputPeak, std::abs(sample));
            output[index] = sample;
        }
        if (underrunDetected) {
            mXRunCount.fetch_add(1);
        }
        mInputLevelPercent.store(toPercent(inputPeak));
        mOutputLevelPercent.store(toPercent(outputPeak));
        mLatencyMs.store(estimateLatencyMsLocked());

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
        for (auto& band : mEqBands) {
            band.reset();
        }
        mCompressor.reset();
        mLimiter.reset();
        mRunning.store(false);
        mSampleRateHz.store(0);
        mFramesPerBurst.store(0);
        mLatencyMs.store(0);
        mInputLevelPercent.store(0);
        mOutputLevelPercent.store(0);
        mXRunCount.store(0);
        if (mStatusCode.load() >= 0) {
            mStatusMessage = "Native Oboe engine stopped.";
        }
    }

    void failLocked(const char* message) {
        mStatusCode.store(-1);
        mStatusMessage = message;
        stopLocked();
    }

    void updateBandsLocked(const float* bandGainsDb) {
        if (mSampleRateHz.load() <= 0) return;
        for (int i = 0; i < kEqBandCount; ++i) {
            mEqBands[i].setPeakingEq(
                static_cast<float>(mSampleRateHz.load()),
                kEqBandFrequencies[i],
                kEqBandQ,
                bandGainsDb[i]
            );
        }
    }

    void updateCompressorLocked(float thresholdLinear, float ratio) {
        if (mSampleRateHz.load() <= 0) return;
        mCompressor.setParameters(
            static_cast<float>(mSampleRateHz.load()),
            thresholdLinear,
            ratio
        );
    }

    void updateLimiterLocked(float ceilingLinear) {
        if (mSampleRateHz.load() <= 0) return;
        mLimiter.setParameters(
            static_cast<float>(mSampleRateHz.load()),
            ceilingLinear
        );
    }

    int estimateLatencyMsLocked() const {
        if (mSampleRateHz.load() <= 0) return 0;
        const int inputBurst = mInputStream ? std::max(mInputStream->getFramesPerBurst(), 0) : 0;
        const int outputBurst = mOutputStream ? std::max(mOutputStream->getFramesPerBurst(), 0) : 0;
        const float estimatedFrames = static_cast<float>(inputBurst + outputBurst);
        return static_cast<int>(std::round((estimatedFrames * 1000.0f) / static_cast<float>(mSampleRateHz.load())));
    }

    static int toPercent(float level) {
        return static_cast<int>(std::round(std::clamp(level, 0.0f, 1.0f) * 100.0f));
    }

    mutable std::mutex mMutex;
    std::shared_ptr<oboe::AudioStream> mInputStream;
    std::shared_ptr<oboe::AudioStream> mOutputStream;
    std::vector<float> mReadBuffer;
    std::vector<dsp::BiquadFilter> mEqBands;
    dsp::Compressor mCompressor;
    dsp::Limiter mLimiter;

    std::atomic<bool> mRunning{false};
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
    jint /* modeOrdinal */,
    jfloatArray bandGainsDb,
    jfloat compressionThresholdLinear,
    jfloat compressionRatio,
    jfloat limiterCeilingLinear
) {
    auto* engine = fromHandle(handle);
    if (engine == nullptr) return static_cast<jboolean>(false);

    jfloat* gains = env->GetFloatArrayElements(bandGainsDb, nullptr);
    if (gains == nullptr) return static_cast<jboolean>(false);

    const bool result = engine->start(gains, compressionThresholdLinear, compressionRatio, limiterCeilingLinear);

    env->ReleaseFloatArrayElements(bandGainsDb, gains, JNI_ABORT);
    return static_cast<jboolean>(result);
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
    jint /* modeOrdinal */,
    jfloatArray bandGainsDb,
    jfloat compressionThresholdLinear,
    jfloat compressionRatio,
    jfloat limiterCeilingLinear
) {
    auto* engine = fromHandle(handle);
    if (engine != nullptr) {
        jfloat* gains = env->GetFloatArrayElements(bandGainsDb, nullptr);
        if (gains == nullptr) return;
        engine->setMode(gains, compressionThresholdLinear, compressionRatio, limiterCeilingLinear);
        env->ReleaseFloatArrayElements(bandGainsDb, gains, JNI_ABORT);
    }
}

extern "C" JNIEXPORT jobject JNICALL
Java_org_bhaashik_hearwell_audio_NativeAudioBridge_nativeSnapshot(JNIEnv* env, jobject, jlong handle) {
    auto* engine = fromHandle(handle);
    if (engine == nullptr) return nullptr;
    return engine->snapshot(env);
}
