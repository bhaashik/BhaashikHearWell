#pragma once

#include <cmath>
#include <algorithm>

namespace dsp {

// A simple single-band dynamic range compressor.
class Compressor {
public:
    Compressor() = default;

    // Sets compressor parameters using linear full-scale thresholds.
    void setParameters(
        float sampleRate,
        float thresholdLinear,
        float ratio
    ) {
        if (sampleRate <= 0) return;

        mThreshold = std::clamp(thresholdLinear, 0.01f, 1.0f);
        mRatio = std::max(1.0f, ratio);

        // Fixed attack and release times for simplicity.
        constexpr float attackTimeS = 0.005f;
        constexpr float releaseTimeS = 0.150f;

        mAttackCoeff = std::exp(-1.0f / (attackTimeS * sampleRate));
        mReleaseCoeff = std::exp(-1.0f / (releaseTimeS * sampleRate));
    }

    // Processes a single audio sample.
    float process(float in) {
        const float inputAbs = std::abs(in);

        // Level detection
        if (inputAbs > mEnvelope) {
            // Attack phase
            mEnvelope = mAttackCoeff * mEnvelope + (1.0f - mAttackCoeff) * inputAbs;
        } else {
            // Release phase
            mEnvelope = mReleaseCoeff * mEnvelope + (1.0f - mReleaseCoeff) * inputAbs;
        }

        // Gain computation
        float gain = 1.0f;
        if (mEnvelope > mThreshold && mRatio > 1.0f) {
            gain = mThreshold + (mEnvelope - mThreshold) / mRatio;
            gain /= mEnvelope;
        }

        return in * gain;
    }

    // Resets the compressor's internal state.
    void reset() {
        mEnvelope = 0.0f;
    }

private:
    float mThreshold = 1.0f; // Linear amplitude
    float mRatio = 1.0f;     // Ratio >= 1.0
    float mAttackCoeff = 0.0f;
    float mReleaseCoeff = 0.0f;
    float mEnvelope = 0.0f;
};

} // namespace dsp
