#pragma once

#include <cmath>

namespace dsp {

namespace {
// Define PI here for portability, as M_PI is not in the C++ standard.
constexpr float kPi = 3.14159265358979323846f;
}

// A single biquad filter section, based on the Audio EQ Cookbook by Robert Bristow-Johnson.
// https://www.w3.org/TR/audio-eq-cookbook/
class BiquadFilter {
public:
    BiquadFilter() = default;

    // Sets coefficients for a peaking EQ filter.
    void setPeakingEq(
        float sampleRate,
        float centerFrequency,
        float q,
        float gainDb
    ) {
        const float w0 = 2.0f * kPi * centerFrequency / sampleRate;
        const float cos_w0 = std::cos(w0);
        const float sin_w0 = std::sin(w0);
        const float alpha = sin_w0 / (2.0f * q);
        const float A = std::pow(10.0f, gainDb / 40.0f);

        b0 = 1.0f + alpha * A;
        b1 = -2.0f * cos_w0;
        b2 = 1.0f - alpha * A;
        a0 = 1.0f + alpha / A;
        a1 = -2.0f * cos_w0;
        a2 = 1.0f - alpha / A;

        normalize();
    }

    // Processes a single audio sample.
    float process(float in) {
        const float out = b0 * in + b1 * z1 + b2 * z2 - a1 * y1 - a2 * y2;
        z2 = z1;
        z1 = in;
        y2 = y1;
        y1 = out;
        return out;
    }

    // Resets the filter's internal state.
    void reset() {
        z1 = 0.0f;
        z2 = 0.0f;
        y1 = 0.0f;
        y2 = 0.0f;
    }

private:
    void normalize() {
        b0 /= a0;
        b1 /= a0;
        b2 /= a0;
        a1 /= a0;
        a2 /= a0;
    }

    float b0 = 1.0f, b1 = 0.0f, b2 = 0.0f;
    float a0 = 1.0f, a1 = 0.0f, a2 = 0.0f;

    // Filter state (delay elements)
    float z1 = 0.0f, z2 = 0.0f;  // Input delay
    float y1 = 0.0f, y2 = 0.0f;  // Output delay
};

} // namespace dsp
