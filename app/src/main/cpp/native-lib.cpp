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
constexpr int kEqBandCount = 4;
constexpr float kEqBandFrequencies[kEqBandCount] = {500.0f, 1000.0f, 2000.0f, 4000.0f};
constexpr float kEqBandQ = 1.2f;

class NativeEngine : public oboe::AudioStreamDataCallback, public oboe::AudioStreamErrorCallback {
public:
    NativeEngine() {
        mEqBands.resize(kEqBandCount);
    }

    ~NativeEngine() override {
        stop();
    }

    bool start(const float* bandGainsDb, float compressionThresholdDb, float compressionRatio, float limiterCeilingDb) {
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
        mBackendLabel = std::string("Oboe/") + oboe::convertToText(mOutputStream->getAudioApi());

        updateBandsLocked(bandGainsDb);
        updateCompressorLocked(compressionThresholdDb, compressionRatio);
        updateLimiterLocked(limiterCeilingDb);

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

    void setMode(const float* bandGainsDb, float compressionThresholdDb, float compressionRatio, float limiterCeilingDb) {
        std::lock_guard<std::mutex> lock(mMutex);
        if (!mRunning.load()) return;
        updateBandsLocked(bandGainsDb);
        updateCompressorLocked(compressionThresholdDb, compressionRatio);
        updateLimiterLocked(limiterCeilingDb);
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
            static_cast<jboolean>(mRunning.load()),
            static_cast<jboolean>(mInputStream != nullptr),
            static_cast<jint>(mSampleRateHz.load()),
            static_cast<jint>(mFramesPerBurst.load()),
            static_cast<jint>(0),
            static_cast<jint>(0),
            static_cast<jint>(0),
            static_cast<jint>(0),
            static_cast<jint>(0),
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
        for (int32_t index = 0; index < numFrames; ++index) {
            float sample = index < framesRead ? mReadBuffer[static_cast<size_t>(index)] : 0.0f;
            for (auto& band : mEqBands) {
                sample = band.process(sample);
            }
            sample = mCompressor.process(sample);
            sample = mLimiter.process(sample);
            output[index] = sample;
        }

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

    void updateCompressorLocked(float thresholdDb, float ratio) {
        if (mSampleRateHz.load() <= 0) return;
        mCompressor.setParameters(
            static_cast<float>(mSampleRateHz.load()),
            thresholdDb,
            ratio
        );
    }

    void updateLimiterLocked(float ceilingDb) {
        if (mSampleRateHz.load() <= 0) return;
        mLimiter.setParameters(
            static_cast<float>(mSampleRateHz.load()),
            ceilingDb
        );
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
    jfloat compressionThreshold,
    jfloat compressionRatio,
    jfloat limiterCeiling
) {
    auto* engine = fromHandle(handle);
    if (engine == nullptr) return static_cast<jboolean>(false);

    jfloat* gains = env->GetFloatArrayElements(bandGainsDb, nullptr);
    if (gains == nullptr) return static_cast<jboolean>(false);

    const bool result = engine->start(gains, compressionThreshold, compressionRatio, limiterCeiling);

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
    jfloat compressionThreshold,
    jfloat compressionRatio,
    jfloat limiterCeiling
) {
    auto* engine = fromHandle(handle);
    if (engine != nullptr) {
        jfloat* gains = env->GetFloatArrayElements(bandGainsDb, nullptr);
        if (gains == nullptr) return;
        engine->setMode(gains, compressionThreshold, compressionRatio, limiterCeiling);
        env->ReleaseFloatArrayElements(bandGainsDb, gains, JNI_ABORT);
    }
}

extern "C" JNIEXPORT jobject JNICALL
Java_org_bhaashik_hearwell_audio_NativeAudioBridge_nativeSnapshot(JNIEnv* env, jobject, jlong handle) {
    auto* engine = fromHandle(handle);
    if (engine == nullptr) return nullptr;
    return engine->snapshot(env);
}
