#pragma once

#include <algorithm>
#include <cmath>

namespace dsp {

// A simple single-band peak limiter.
class Limiter {
public:
    Limiter() = default;

    // Sets limiter parameters using linear full-scale ceilings.
    void setParameters(
        float sampleRate,
        float ceilingLinear
    ) {
        if (sampleRate <= 0) return;

        mCeiling = std::clamp(ceilingLinear, 0.05f, 1.0f);

        // Fixed very fast attack and slightly slower release.
        constexpr float attackTimeS = 0.001f;
        constexpr float releaseTimeS = 0.050f;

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
        if (mEnvelope > mCeiling) {
            gain = mCeiling / mEnvelope;
        }

        const float out = in * gain;
        // Hard clip to the ceiling for safety.
        return std::max(-mCeiling, std::min(mCeiling, out));
    }

    // Resets the limiter's internal state.
    void reset() {
        mEnvelope = 0.0f;
    }

private:
    float mCeiling = 1.0f; // Linear amplitude
    float mAttackCoeff = 0.0f;
    float mReleaseCoeff = 0.0f;
    float mEnvelope = 0.0f;
};

} // namespace dsp
