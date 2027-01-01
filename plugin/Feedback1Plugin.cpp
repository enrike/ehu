// Plugin side (parameters, MIDI, audio callback). The sound is made in Feedback1DSP.hpp.

#include "DistrhoPlugin.hpp"
#include "extra/ScopedDenormalDisable.hpp"
#include "Feedback1DSP.hpp"

START_NAMESPACE_DISTRHO

// Same names, ranges and defaults as the sliders in Feedback1.sc.
// Projects and automation use the position in this list: add new ones only at the end.
enum { kGainIn, kFeedback, kAmp, kDelTime, kDamp, kMod, kVol, kNotch, kScramble, kBase, kNote1, kTame = kNote1 + feedback1::kStrings, kCount };

static const struct { const char *name, *symbol, *unit; float min, max, def; uint32_t hints; } kParams[kCount] = {
    { "gain in",  "gainin",   "",   0.f,    4.f,     0.f,    0 },
    { "feedback", "feedback", "",   0.f,    0.5f,    0.02f,  0 },
    { "amp",      "amp",      "",   0.f,    1.f,     0.6f,   0 },
    { "deltime",  "deltime",  "Hz", 10.f,   500.f,   75.f,   0 },
    { "damp",     "damp",     "Hz", 200.f,  10000.f, 1360.f, 0 },
    { "mod",      "mod",      "",   0.85f,  1.15f,   1.f,    0 },
    { "vol",      "vol",      "",   0.f,    2.f,     0.9f,   0 },
    { "notch",    "notch",    "",   0.f,    1.f,     0.f,    kParameterIsBoolean },
    { "scramble", "scramble", "",   0.f,    1.f,     0.f,    kParameterIsTrigger },
    { "base",     "base",     "",   0.f,    100.f,   40.f,   0 },
    { "note 1",   "note1",    "st", -24.f,  48.f,    0.f,    0 },
    { "note 2",   "note2",    "st", -24.f,  48.f,    7.f,    0 },
    { "note 3",   "note3",    "st", -24.f,  48.f,    12.f,   0 },
    { "note 4",   "note4",    "st", -24.f,  48.f,    15.f,   0 },
    { "note 5",   "note5",    "st", -24.f,  48.f,    19.f,   0 },
    { "note 6",   "note6",    "st", -24.f,  48.f,    24.f,   0 },
    { "tame",     "tame",     "",   0.f,    1.f,     0.f,    0 },
};

class Feedback1Plugin : public Plugin {
public:
    Feedback1Plugin() : Plugin(kCount, 0, 0) {
        for (uint32_t i = 0; i < kCount; ++i) setParameterValue(i, kParams[i].def);
        engine.init(float(getSampleRate()));
    }

protected:
    const char* getLabel() const override { return "Feedback1"; }
    const char* getDescription() const override { return "Feedback system with six resonant strings, from the SuperCollider class Feedback1"; }
    const char* getMaker() const override { return "ixi-audio.net"; }
    const char* getHomePage() const override { return "https://github.com/enrike/ehu"; }
    const char* getLicense() const override { return "GPL-3.0-or-later"; }
    uint32_t getVersion() const override { return d_version(1, 0, 0); }

    void initParameter(uint32_t i, Parameter& p) override {
        p.hints = kParameterIsAutomatable | kParams[i].hints;
        p.name = kParams[i].name;
        p.symbol = kParams[i].symbol;
        p.unit = kParams[i].unit;
        p.ranges = ParameterRanges(kParams[i].def, kParams[i].min, kParams[i].max);
    }

    float getParameterValue(uint32_t i) const override { return values[i]; }

    void setParameterValue(uint32_t i, float v) override {
        values[i] = v;
        feedback1::Params& p = engine.params;
        switch (i) {
        case kGainIn:   p.gainin = v; break;
        case kFeedback: p.feedback = v; break;
        case kAmp:      p.amp = v; break;
        case kDelTime:  p.deltime = v; break;
        case kDamp:     p.damp = v; break;
        case kMod:      p.mod = v; break;
        case kVol:      p.vol = v; break;
        case kNotch:    p.notch = v > 0.5f; break;
        case kScramble: if (v > 0.5f) engine.scramble(); break;
        case kBase:     p.base = v; break;
        case kTame:     p.tame = v; break;
        default:        p.chord[i - kNote1] = v; break;
        }
    }

    void activate() override { engine.init(float(getSampleRate())); }
    void sampleRateChanged(double rate) override { engine.init(float(rate)); }

    void run(const float** in, float** out, uint32_t frames, const MidiEvent* midi, uint32_t midiCount) override {
        const ScopedDenormalDisable sdd;
        uint32_t done = 0;
        const auto runUntil = [&](uint32_t end) {
            if (end <= done) return;
            const float* const i[2] = { in[0] + done, in[1] + done };
            float* const o[2] = { out[0] + done, out[1] + done };
            engine.process(i, o, end - done);
            done = end;
        };
        for (uint32_t e = 0; e < midiCount; ++e) {
            if (midi[e].size != 3 || (midi[e].data[0] & 0xF0) != 0x90 || midi[e].data[2] == 0) continue;
            runUntil(std::min(midi[e].frame, frames));
            // a note transposes the chord, as in Feedback1.sc, until another note or a change of "base"
            engine.params.base = midi[e].data[1] - engine.params.chord[0];
        }
        runUntil(frames);
    }

private:
    feedback1::Engine engine;
    float values[kCount];

    DISTRHO_DECLARE_NON_COPYABLE_WITH_LEAK_DETECTOR(Feedback1Plugin)
};

Plugin* createPlugin() { return new Feedback1Plugin(); }

END_NAMESPACE_DISTRHO
