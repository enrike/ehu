// Plugin side (parameters, MIDI, audio callback). The sound is made in FeedbackResonatorDSP.hpp.

#include "DistrhoPlugin.hpp"
#include "extra/ScopedDenormalDisable.hpp"
#include "FeedbackResonatorDSP.hpp"

START_NAMESPACE_DISTRHO

// GuitarChords from Chords.sc, in semitones above "base". The names are right when base is 40 (E)
static const struct { const char* name; int notes[feedbackresonator::kStrings]; } kChords[] = {
    { "AM",   {  0,  5, 12, 17, 21, 24 } },
    { "Am",   {  0,  5, 12, 17, 20, 24 } },
    { "A7",   {  0,  5, 12, 15, 21, 24 } },
    { "Am7",  {  0,  5, 12, 15, 20, 24 } },
    { "AM7",  {  0,  5, 12, 16, 21, 24 } },
    { "BM",   {  2,  7, 14, 19, 23, 26 } },
    { "Bm",   {  2,  7, 14, 19, 22, 26 } },
    { "B7",   {  0,  7, 11, 17, 19, 26 } },
    { "Bm7",  {  2,  7, 14, 17, 22, 26 } },
    { "BM7",  {  2,  7, 14, 18, 23, 26 } },
    { "CM",   {  0,  8, 12, 15, 20, 24 } },
    { "Cm",   {  3,  8, 15, 20, 23, 27 } },
    { "C7",   {  0,  8, 12, 18, 20, 24 } },
    { "Cm7",  {  3,  8, 15, 18, 23, 27 } },
    { "CM7",  {  0,  8, 12, 15, 19, 24 } },
    { "DM",   {  0,  5, 10, 17, 22, 26 } },
    { "Dm",   {  0,  5, 10, 17, 22, 25 } },
    { "D7",   {  0,  5, 10, 17, 20, 26 } },
    { "Dm7",  {  0,  5, 10, 17, 20, 25 } },
    { "DM7",  {  0,  5, 10, 17, 21, 26 } },
    { "EM",   {  0,  7, 12, 16, 19, 24 } },
    { "Em",   {  0,  7, 12, 15, 19, 24 } },
    { "E7",   {  0,  7, 10, 16, 19, 24 } },
    { "Em7",  {  0,  7, 10, 15, 19, 24 } },
    { "EM7",  {  0,  7, 12, 19, 23, 28 } },
    { "FM",   {  1,  8, 13, 17, 20, 25 } },
    { "Fm",   {  1,  8, 13, 16, 20, 25 } },
    { "F7",   {  1,  8, 11, 17, 20, 25 } },
    { "Fm7",  {  1,  8, 11, 16, 20, 25 } },
    { "FM7",  {  0,  5, 13, 17, 20, 24 } },
    { "GM",   {  3,  7, 10, 15, 19, 27 } },
    { "Gm",   {  3, 10, 15, 18, 22, 27 } },
    { "G7",   {  3,  7, 10, 15, 19, 25 } },
    { "Gm7",  {  3, 10, 13, 18, 22, 27 } },
    { "GM7",  {  0,  5, 15, 19, 22, 26 } },
};
constexpr int kChordCount = sizeof(kChords) / sizeof(kChords[0]);

// How far "detune" takes each string, all different so that no two move together
static const float kDetune[feedbackresonator::kStrings] = { -0.55f, 1.f, -0.2f, 0.4f, -1.f, 0.7f };

// The first ones have the same names, ranges and defaults as the sliders in Feedback1.sc.
// Only the default of "gain in" is different (0 there), so that the plugin processes its input from the start.
// Projects and automation use the position in this list: add new ones only at the end.
enum {
    kGainIn, kFeedback, kAmp, kDelTime, kDamp, kMod, kVol, kMix, kTame, kNotch,
    kChord,
    kString1,                              // one for each string, read only: the note it is playing
    kBase = kString1 + feedbackresonator::kStrings, kDetuneAmount, kScramble,
    kNote1,                               // one for each string
    kBend1 = kNote1 + feedbackresonator::kStrings, // the same
    kCount = kBend1 + feedbackresonator::kStrings
};

// Hosts that know about groups show each one separately. Some sort them by symbol, hence the numbers
enum { kGroupFeedback, kGroupChord, kGroupNotes, kGroupBends };
static const struct { const char *name, *symbol; } kGroups[] = {
    { "Feedback", "group1_feedback" }, { "Chord", "group2_chord" }, { "Notes", "group3_notes" }, { "Bends", "group4_bends" },
};

static const struct { const char *name, *symbol, *unit; float min, max, def; uint32_t hints; } kParams[kCount] = {
    { "gain in",  "gainin",   "",   0.f,    4.f,     1.f,    0 },
    { "feedback", "feedback", "",   0.f,    0.5f,    0.02f,  0 },
    { "amp",      "amp",      "",   0.f,    1.f,     0.6f,   0 },
    { "deltime",  "deltime",  "Hz", 10.f,   500.f,   75.f,   0 },
    { "damp",     "damp",     "Hz", 200.f,  10000.f, 1360.f, 0 },
    { "mod",      "mod",      "",   0.85f,  1.15f,   1.f,    0 },
    { "vol",      "vol",      "",   0.f,    2.f,     0.9f,   0 },
    { "dry/wet",  "mix",      "",   0.f,    1.f,     1.f,    0 },
    { "tame",     "tame",     "",   0.f,    1.f,     0.f,    0 },
    { "notch",    "notch",    "",   0.f,    1.f,     0.f,    kParameterIsBoolean },
    { "chord",    "chord",    "",   0.f,    kChordCount, 0.f, kParameterIsInteger }, // 0 is custom
    { "string 1", "string1",  "",   0.f,    127.f,   40.f,   kParameterIsInteger | kParameterIsOutput },
    { "string 2", "string2",  "",   0.f,    127.f,   47.f,   kParameterIsInteger | kParameterIsOutput },
    { "string 3", "string3",  "",   0.f,    127.f,   52.f,   kParameterIsInteger | kParameterIsOutput },
    { "string 4", "string4",  "",   0.f,    127.f,   55.f,   kParameterIsInteger | kParameterIsOutput },
    { "string 5", "string5",  "",   0.f,    127.f,   59.f,   kParameterIsInteger | kParameterIsOutput },
    { "string 6", "string6",  "",   0.f,    127.f,   64.f,   kParameterIsInteger | kParameterIsOutput },
    { "base",     "base",     "",   0.f,    100.f,   40.f,   0 },
    { "detune",   "detune",   "st", 0.f,    0.9f,    0.f,    0 },
    { "scramble", "scramble", "",   0.f,    1.f,     0.f,    kParameterIsBoolean },
    { "note 1",   "note1",    "st", -24.f,  48.f,    0.f,    kParameterIsInteger },
    { "note 2",   "note2",    "st", -24.f,  48.f,    7.f,    kParameterIsInteger },
    { "note 3",   "note3",    "st", -24.f,  48.f,    12.f,   kParameterIsInteger },
    { "note 4",   "note4",    "st", -24.f,  48.f,    15.f,   kParameterIsInteger },
    { "note 5",   "note5",    "st", -24.f,  48.f,    19.f,   kParameterIsInteger },
    { "note 6",   "note6",    "st", -24.f,  48.f,    24.f,   kParameterIsInteger },
    { "bend 1",   "bend1",    "st", -0.9f,  0.9f,    0.f,    0 },
    { "bend 2",   "bend2",    "st", -0.9f,  0.9f,    0.f,    0 },
    { "bend 3",   "bend3",    "st", -0.9f,  0.9f,    0.f,    0 },
    { "bend 4",   "bend4",    "st", -0.9f,  0.9f,    0.f,    0 },
    { "bend 5",   "bend5",    "st", -0.9f,  0.9f,    0.f,    0 },
    { "bend 6",   "bend6",    "st", -0.9f,  0.9f,    0.f,    0 },
};

class FeedbackResonatorPlugin : public Plugin {
public:
    FeedbackResonatorPlugin() : Plugin(kCount, 0, 0) {
        for (uint32_t i = 0; i < kCount; ++i) setParameterValue(i, kParams[i].def);
        engine.init(float(getSampleRate()));
    }

protected:
    const char* getLabel() const override { return "FeedbackResonator"; }
    const char* getDescription() const override { return "Feedback system with six resonant strings, from the SuperCollider class Feedback1"; }
    const char* getMaker() const override { return "ixi-audio.net"; }
    const char* getHomePage() const override { return "https://github.com/enrike/ehu"; }
    const char* getLicense() const override { return "GPL-3.0-or-later"; }
    uint32_t getVersion() const override { return d_version(1, 0, 0); }

    void initParameter(uint32_t i, Parameter& p) override {
        const bool isString = i >= kString1 && i < kBase;
        p.hints = kParams[i].hints | (isString ? 0 : kParameterIsAutomatable);
        p.name = kParams[i].name;
        p.symbol = kParams[i].symbol;
        p.unit = kParams[i].unit;
        p.ranges = ParameterRanges(kParams[i].def, kParams[i].min, kParams[i].max);
        p.groupId = i < kChord ? kGroupFeedback : i < kNote1 ? kGroupChord : i < kBend1 ? kGroupNotes : kGroupBends;
        if (i == kChord) { // shown as a menu
            ParameterEnumerationValue* const names = new ParameterEnumerationValue[kChordCount + 1];
            names[0] = ParameterEnumerationValue(0.f, "custom");
            for (int c = 0; c < kChordCount; ++c) names[c + 1] = ParameterEnumerationValue(float(c + 1), kChords[c].name);
            p.enumValues.values = names; // DPF deletes it
            p.enumValues.count = kChordCount + 1;
            p.enumValues.restrictedMode = true;
        }
        if (isString) { // shown as note names
            static const char* const kNames[12] = { "C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B" };
            ParameterEnumerationValue* const names = new ParameterEnumerationValue[128];
            for (int n = 0; n < 128; ++n) names[n] = ParameterEnumerationValue(float(n), String(kNames[n % 12]) + String(n / 12 - 1));
            p.enumValues.values = names;
            p.enumValues.count = 128;
            p.enumValues.restrictedMode = true;
        }
    }

    void initPortGroup(uint32_t i, PortGroup& group) override {
        if (i > kGroupBends) return Plugin::initPortGroup(i, group); // the audio ports
        group.name = kGroups[i].name;
        group.symbol = kGroups[i].symbol;
    }

    float getParameterValue(uint32_t i) const override {
        if (i >= kString1 && i < kBase) return std::round(std::min(engine.note(i - kString1), 127.f));
        return values[i];
    }

    void setParameterValue(uint32_t i, float v) override {
        const float previous = values[i];
        values[i] = v;
        feedbackresonator::Params& p = engine.params;
        switch (i) {
        case kGainIn:   p.gainin = v; break;
        case kFeedback: p.feedback = v; break;
        case kAmp:      p.amp = v; break;
        case kDelTime:  p.deltime = v; break;
        case kDamp:     p.damp = v; break;
        case kMod:      p.mod = v; break;
        case kVol:      p.vol = v; break;
        case kMix:      p.mix = v; break;
        case kNotch:    p.notch = v > 0.5f; break;
        case kScramble: if ((v > 0.5f) != (previous > 0.5f)) engine.scramble(); break; // on and off: not all the hosts release it
        case kBase:     p.base = v; break;
        case kTame:     p.tame = v; break;
        default:        updateChord(); break; // chord, detune, notes and bends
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
            engine.params.base = float(midi[e].data[1] - note(0));
        }
        runUntil(frames);
    }

private:
    feedbackresonator::Engine engine;
    float values[kCount] = {};

    // without bend: from the chord menu or, if it is in custom, from the sliders
    int note(int string) const {
        const int chord = int(std::lround(values[kChord]));
        return chord > 0 && chord <= kChordCount ? kChords[chord - 1].notes[string] : int(std::lround(values[kNote1 + string]));
    }
    void updateChord() {
        for (int s = 0; s < feedbackresonator::kStrings; ++s)
            engine.params.chord[s] = note(s) + values[kBend1 + s] + values[kDetuneAmount] * kDetune[s];
    }

    DISTRHO_DECLARE_NON_COPYABLE_WITH_LEAK_DETECTOR(FeedbackResonatorPlugin)
};

Plugin* createPlugin() { return new FeedbackResonatorPlugin(); }

END_NAMESPACE_DISTRHO
