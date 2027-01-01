// DSP of Feedback1.sc (the \feed synth plus its "notch" button) without SuperCollider.
// It does not depend on any plugin framework: see FeedbackResonatorPlugin.cpp for that part.
//
// Original synthdef based on https://sccode.org/1-U by Nathaniel Virgo.
// Each struct is a port of the UGen with the same name, from SuperCollider
// (server/plugins, (c) James McCartney and others) and sc3-plugins (RLPFD, (c) Josh Parmenter,
// BhobUGens). GPL v3, like the rest of this repository.

#pragma once

#include <algorithm>
#include <cmath>
#include <cstdint>
#include <vector>

namespace feedbackresonator {

// SuperCollider's control block. Controls are read once per block and interpolated inside it, and
// the loop bus (InFeedback) arrives one block late. This does not depend on the host's buffer size.
constexpr int kBlock = 64;
constexpr int kStrings = 6;

struct Params {
    float gainin = 1.f, feedback = 0.02f, amp = 0.6f, deltime = 75.f, damp = 1360.f, mod = 1.f, vol = 0.9f;
    float mix = 1.f;                                    // 0 is only the input, 1 only the feedback system
    bool notch = false;
    float tame = 0.f;                                   // 0 is off, 1 is the lowest ceiling
    float base = 40.f;                                  // MIDI note
    float chord[kStrings] = { 0, 7, 12, 15, 19, 24 };   // semitones above base
};

// A value that moves in a straight line to its target during one block
struct Ramp {
    float value = 0.f, slope = 0.f;
    void reset(float v) { value = v; slope = 0.f; }
    void target(float v) {
        // once there, stay exactly there: rounding errors would make a delay jump between two samples
        if (std::abs(v - value) <= 1e-5f * std::abs(v)) reset(v);
        else slope = (v - value) / kBlock;
    }
    float next() { const float v = value; value += slope; return v; }
};

// Ramp that follows a control with .lag(time)
struct Lag {
    float y = 0.f, coef = 0.f;
    Ramp ramp;
    void init(float sr, float time, float v) { coef = std::exp(std::log(0.001f) / (time * sr / kBlock)); y = v; ramp.reset(v); }
    void target(float v) { y = v + coef * (y - v); ramp.target(y); }
    float next() { return ramp.next(); }
};

// Delay line without interpolation, shared by DelayN, CombN and AllpassN
struct Delay {
    std::vector<float> buf;
    uint32_t mask = 0, pos = 0;

    void init(float maxSamples) {
        uint32_t size = 1;
        while (size < maxSamples + kBlock + 1) size *= 2;
        buf.assign(size, 0.f);
        mask = size - 1;
        pos = 0;
    }
    float read(float samples) const { return buf[(pos - uint32_t(samples)) & mask]; }
    void write(float x) { buf[pos++ & mask] = x; }

    static float feedback(float delay, float decay) { return std::exp(std::log(0.001f) * delay / decay); }
};

// LPF and HPF: 2nd order Butterworth, fixed frequency
struct Butterworth {
    double a0 = 0, b1 = 0, b2 = 0, y1 = 0, y2 = 0, sign = 1;

    void init(double sr, double freq, bool highpass) {
        const double t = std::tan(3.14159265358979 * freq / sr), c = highpass ? t : 1. / t, c2 = c * c, r = c * std::sqrt(2.);
        a0 = 1. / (1. + r + c2);
        b1 = (highpass ? 2. : -2.) * (1. - c2) * a0;
        b2 = -(1. - r + c2) * a0;
        sign = highpass ? -1. : 1.;
        y1 = y2 = 0.;
    }
    float next(float in) {
        const double y0 = in + b1 * y1 + b2 * y2;
        const double out = a0 * (y0 + sign * 2. * y1 + y2);
        y2 = y1; y1 = y0;
        return float(out);
    }
};

// Resonant lowpass with distortion (sc3-plugins, after a Csound macro by Josep M Comajuncos)
struct RLPFD {
    float fcn = 0, x1p = 0, y1p = 0, y2p = 0, y1 = 0, y2 = 0, y3 = 0;
    Ramp ap, scl;

    static float calcAp(float f) { return ((-2.7441f * f + 3.1433f) * f + 1.74f) * f - 0.9984f; }
    static float calcScl(float a) { a += 1.f; return ((2.7079f * a + 10.963f) * a - 14.934f) * a + 8.4974f; }

    void init(float sr, float freq) {
        *this = RLPFD();
        fcn = 2.f * freq / sr;
        ap.reset(calcAp(fcn));
        scl.reset(calcScl(ap.value));
    }
    void target(float sr, float freq) {
        fcn = 2.f * freq / sr;
        const float a = calcAp(fcn);
        ap.target(a);
        scl.target(calcScl(a));
    }
    float next(float in, float res, float dist) {
        const float a = ap.next(), a1 = (a + 1.f) * 0.5f, k = res * scl.next();
        const float x1 = in - k * y3 / std::sqrt(1.f + y3 * y3);
        y1 = (x1 + x1p) * a1 - a * y1;
        y2 = (y1 + y1p) * a1 - a * y2;
        y3 = (y2 + y2p) * a1 - a * y3;
        y3 *= 1.f + dist * 0.001f * (1.5f + 2.f * k * (1.f - fcn));
        y3 /= std::sqrt(1.f + y3 * y3);
        x1p = x1; y1p = y1; y2p = y2;
        return y3;
    }
};

// Look-ahead limiter to 0 dBFS, 10 ms (it delays the output 20 ms)
struct Limiter {
    std::vector<float> in, mid, out;
    size_t pos = 0;
    float slope = 0, level = 1, prevMax = 0, curMax = 0;

    void init(float sr) {
        *this = Limiter();
        const size_t size = size_t(std::ceil(0.01f * sr));
        in.assign(size, 0.f); mid = out = in;
    }
    float next(float x) {
        const float y = level * out[pos];
        in[pos] = x;
        level += slope;
        curMax = std::max(curMax, std::abs(x));
        if (++pos == in.size()) {
            pos = 0;
            const float peak = std::max(prevMax, curMax);
            prevMax = curMax; curMax = 0.f;
            slope = ((peak > 1.f ? 1.f / peak : 1.f) - level) / in.size();
            out.swap(mid); mid.swap(in);
        }
        return y;
    }
};

// Pitch.kr(in, ampThreshold: 0.02, median: 7), by autocorrelation
struct Pitch {
    static constexpr int kMedian = 7;
    float sr = 0, freq = 440, history[kMedian];
    int minPeriod = 0, maxPeriod = 0, exec = 0, index = 0, age = 0;
    std::vector<float> buf;

    void init(float sampleRate) {
        sr = sampleRate;
        minPeriod = int(sr / 4000.f);
        maxPeriod = int(sr / 60.f);
        exec = std::max(int(sr / 100.f), kBlock);
        buf.assign(std::max(maxPeriod * 2, exec) + 2, 0.f);
        reset();
    }
    void reset() {
        index = age = 0;
        freq = 440.f;
        std::fill(history, history + kMedian, freq);
    }
    void write(float x) {
        const int size = int(buf.size()) - 2;
        buf[index++] = x;
        if (index < size) return;
        analyse();
        std::copy(buf.begin() + exec, buf.begin() + size, buf.begin());
        index = size - exec;
    }

private:
    float corr(int lag) const {
        float sum = 0.f;
        for (int j = 0; j < maxPeriod; ++j) sum += buf[lag + j] * buf[j];
        return sum;
    }
    static int step(int lag) { // 16 bins per octave
        int octave = 0;
        while ((1 << octave) < lag) ++octave;
        return octave <= 4 ? 1 : 1 << (octave - 4);
    }
    void analyse() {
        if (std::none_of(buf.begin(), buf.begin() + maxPeriod, [](float x) { return std::abs(x) >= 0.02f; })) return;

        const float threshold = corr(0) * 0.5f;
        int lag = 1;
        while (lag <= maxPeriod && corr(lag) >= threshold) lag += step(lag);

        int period = 0;
        float best = threshold;
        for (; lag <= maxPeriod; lag += step(lag)) {
            if (lag < minPeriod) continue;
            const float sum = corr(lag);
            if (sum > best) { best = sum; period = lag; }
            else if (sum <= threshold && period) break;
        }
        if (!period) return;

        // the steps can be longer than 1: climb to the real peak
        float prev = corr(period - 1), next = period < maxPeriod ? corr(period + 1) : 0.f;
        while (prev > best && period > 1) { next = best; best = prev; prev = corr(--period - 1); }
        while (next > best && period < maxPeriod) {
            prev = best; best = next; ++period;
            next = period < maxPeriod ? corr(period + 1) : 0.f;
        }

        const float curve = 2.f * best - next - prev;
        const float found = sr / (period + (curve > 0.f ? 0.5f * (next - prev) / curve : 0.f));
        if (found < 60.f || found > 4000.f) return;

        history[age] = found;
        age = (age + 1) % kMedian;
        float sorted[kMedian];
        std::copy(history, history + kMedian, sorted);
        std::sort(sorted, sorted + kMedian);
        freq = sorted[kMedian / 2];
    }
};

// BPeakEQ for two channels, coefficients interpolated in each block
struct PeakEQ {
    Ramp a0, a2, b1, b2;
    double y1[2] = {}, y2[2] = {};

    void target(float sr, float freq, float rq, float db, bool jump) {
        const double a = std::pow(10., db * 0.025), w = 2. * 3.14159265358979 * freq / sr, alpha = std::sin(w) * 0.5 * rq;
        const double b0 = 1. / (1. + alpha / a);
        const float c[4] = { float((1. + alpha * a) * b0), float((1. - alpha * a) * b0), float(2. * b0 * std::cos(w)), float(-(1. - alpha / a) * b0) };
        Ramp* const r[4] = { &a0, &a2, &b1, &b2 };
        for (int i = 0; i < 4; ++i) jump ? r[i]->reset(c[i]) : r[i]->target(c[i]);
    }
    void next(float* x) {
        const double A0 = a0.next(), A2 = a2.next(), B1 = b1.next(), B2 = b2.next();
        for (int ch = 0; ch < 2; ++ch) {
            const double y0 = x[ch] + B1 * y1[ch] + B2 * y2[ch];
            x[ch] = float(A0 * y0 - B1 * y1[ch] + A2 * y2[ch]);
            y2[ch] = y1[ch]; y1[ch] = y0;
        }
    }
};

class Engine {
public:
    Params params; // can be changed at any moment, it is read at the start of each block

    // allocates memory: not to be called from the audio thread
    void init(float sampleRate) {
        sr = sampleRate;
        // SuperCollider chose these at random (0.2.rand) each time the synthdef was compiled.
        // Here they are fixed so that a project always sounds the same.
        static const float revTimes[kReverb] = { 0.0297f, 0.0611f, 0.0943f, 0.1373f, 0.1801f };

        dryWet.reset(params.mix);
        gainin.reset(params.gainin);
        feedback.reset(params.feedback);
        amp.init(sr, 0.05f, params.amp);
        vol.init(sr, 0.05f, params.vol);
        damp.init(sr, 0.05f, params.damp);
        delayTime.reset(loopDelay());
        for (int s = 0; s < kStrings; ++s) {
            stringTime[s].reset(std::max(stringDelay(s) * sr, 2.f));
            stringFb[s].reset(Delay::feedback(stringDelay(s), 8.f));
        }
        for (int i = 0; i < kReverb; ++i) {
            revTime[i] = revTimes[i] * sr;
            revFb[i] = Delay::feedback(revTimes[i], 5.f);
        }
        for (int ch = 0; ch < 2; ++ch) {
            Channel& c = chan[ch];
            std::fill(c.loop, c.loop + kBlock, 0.f);
            c.delay.init(0.1f * sr);
            for (Delay& d : c.strings) d.init(sr / kMinFreq);
            for (Delay& d : c.reverb) d.init(0.2f * sr);
            c.lpf.init(sr, std::min(8000.f, 0.45f * sr), false);
            c.hpf.init(sr, 20., true);
            c.dist.init(sr, dampFreq(ch));
            c.limiter.init(sr);
        }
        pitch.init(sr);
        notchFreq.init(sr, 0.1f, pitch.freq);
        notchMix.reset(0.f);
        notchOn = false;
        ceiling.reset(tameCeiling());
        loopPower = 0.f;
        pos = 0;
    }

    // MIDI note that a string is playing
    float note(int string) const { return std::max(params.base + params.chord[order[string]], 0.f); }

    // changes which string plays each note of the chord
    void scramble() {
        for (int i = kStrings - 1; i > 0; --i) std::swap(order[i], order[random() % uint32_t(i + 1)]);
    }

    void process(const float* const* in, float* const* out, uint32_t frames) {
        for (uint32_t i = 0; i < frames; ++i) {
            if (pos == 0) control();

            const float fb = feedback.next(), gain = gainin.next(), a = amp.next(), v = vol.next(), wet = dryWet.next(), time = delayTime.next();
            float sTime[kStrings], sFb[kStrings], x[2], dry[2];
            for (int s = 0; s < kStrings; ++s) { sTime[s] = stringTime[s].next(); sFb[s] = stringFb[s].next(); }

            for (int ch = 0; ch < 2; ++ch) {
                Channel& c = chan[ch];
                dry[ch] = std::isfinite(in[ch][i]) ? in[ch][i] : 0.f;
                const float noise = 0.001f * (float(random()) / 2147483648.f - 1.f);
                float sig = (c.loop[pos] + noise) * fb + dry[ch] * gain;

                // delay due to distance from amp
                c.delay.write(sig);
                sig = c.delay.read(time + 1.f);

                // 6 comb filters emulate the strings' resonances
                float sum = 0.f;
                for (int s = 0; s < kStrings; ++s) {
                    Delay& d = c.strings[s];
                    const float y = d.read(sTime[s]);
                    d.write(sig + sFb[s] * y);
                    sum += y;
                }
                sig = c.hpf.next(c.lpf.next(sum / kStrings) * a);
                x[ch] = c.dist.next(sig, 0.1f, 0.5f);
            }

            const float mean = (x[0] + x[1]) * 0.5f;
            for (int ch = 0; ch < 2; ++ch) {
                Channel& c = chan[ch];
                float sig = x[ch] + mean;
                for (int r = 0; r < kReverb; ++r) {
                    Delay& d = c.reverb[r];
                    const float y = d.read(revTime[r]), w = sig + revFb[r] * y;
                    d.write(w);
                    sig = y - revFb[r] * w;
                }
                x[ch] = sig;
                out[ch][i] = c.limiter.next(sig * v) * wet + dry[ch] * (1.f - wet);
            }

            if (notchOn) { // it is inside the loop, the output is taken before it
                pitch.write(x[0] + x[1]);
                float wet[2] = { x[0], x[1] };
                eq.next(wet);
                const float mix = notchMix.next();
                for (int ch = 0; ch < 2; ++ch) x[ch] += (wet[ch] - x[ch]) * mix;
            }

            // tame (not in Feedback1.sc): automatic gain that keeps the loop under a ceiling, so that the
            // feedback stays alive but quieter. Fast to go down (20 ms) and slow to come back (300 ms)
            const float limit = ceiling.next(), power = (x[0] * x[0] + x[1] * x[1]) * 0.5f;
            loopPower += (power - loopPower) / ((power > loopPower ? 0.02f : 0.3f) * sr);
            if (params.tame > 0.f && loopPower > limit * limit) {
                const float gain = limit / std::sqrt(loopPower);
                x[0] *= gain;
                x[1] *= gain;
            }

            chan[0].loop[pos] = x[0];
            chan[1].loop[pos] = x[1];
            pos = (pos + 1) % kBlock;
        }
    }

private:
    static constexpr int kReverb = 5;
    static constexpr float kMinFreq = 6.5f; // MIDI note 0 with mod at 0.85

    struct Channel {
        float loop[kBlock];
        Delay delay, strings[kStrings], reverb[kReverb];
        Butterworth lpf, hpf;
        RLPFD dist;
        Limiter limiter;
    } chan[2];

    float sr = 48000.f;
    int pos = 0;
    Ramp dryWet, gainin, feedback, delayTime, stringTime[kStrings], stringFb[kStrings], notchMix, ceiling;
    Lag amp, vol, damp, notchFreq;
    float revTime[kReverb], revFb[kReverb];
    int order[kStrings] = { 0, 1, 2, 3, 4, 5 };
    bool notchOn = false;
    float loopPower = 0.f;
    Pitch pitch;
    PeakEQ eq;
    uint32_t seed = 22222;

    uint32_t random() { seed ^= seed << 13; seed ^= seed >> 17; seed ^= seed << 5; return seed; }

    // the loop bus already adds one block
    float loopDelay() const { return std::max(sr / std::min(std::max(params.deltime, 10.f), 500.f) - kBlock, 1.f); }
    float stringDelay(int s) const {
        return 1.f / std::max(440.f * std::pow(2.f, (note(s) - 69.f) / 12.f) * params.mod, kMinFreq);
    }
    // RLPFD is unstable above 0.4 * sr (this only matters at sample rates under 44100)
    float dampFreq(int ch) const { return std::min(damp.y * (ch ? 1.1f : 1.f), 0.35f * sr); }

    // RMS level of the loop: from +6 dB (never reached) to -54 dB
    float tameCeiling() const { return 2.f * std::pow(10.f, -3.f * params.tame); }

    // once per block
    void control() {
        dryWet.target(params.mix);
        gainin.target(params.gainin);
        feedback.target(params.feedback);
        amp.target(params.amp);
        vol.target(params.vol);
        damp.target(params.damp);
        delayTime.target(loopDelay());
        ceiling.target(tameCeiling());
        for (int s = 0; s < kStrings; ++s) {
            const float time = stringDelay(s);
            stringTime[s].target(std::max(time * sr, 2.f));
            stringFb[s].target(Delay::feedback(time, 8.f));
        }
        for (int ch = 0; ch < 2; ++ch) chan[ch].dist.target(sr, dampFreq(ch));

        const bool start = params.notch && !notchOn;
        if (start) {
            notchOn = true;
            pitch.reset();
            notchFreq.init(sr, 0.1f, pitch.freq);
            eq = PeakEQ();
        }
        if (notchOn) {
            notchFreq.target(pitch.freq);
            eq.target(sr, notchFreq.y, 0.15f, -60.f, start);
            // 50 ms fade in and out
            const float step = kBlock / (0.05f * sr), mix = notchMix.value + (params.notch ? step : -step);
            notchMix.target(std::min(std::max(mix, 0.f), 1.f));
            if (!params.notch && notchMix.value <= 0.f) notchOn = false;
        }
    }
};

} // namespace feedbackresonator
