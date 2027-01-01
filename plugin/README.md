# Feedback Resonator LV2 / VST3

`Feedback1.sc` as an audio plugin, without SuperCollider. It has no window of its own: the host shows the sliders.

## Build

Needs CMake 3.15 or newer, a C++ compiler (gcc, clang / Xcode or Visual Studio) and internet the first time
(CMake downloads [DPF](https://github.com/DISTRHO/DPF)). The same on Linux, macOS and Windows:

    cmake -S plugin -B build
    cmake --build build --config Release

`FeedbackResonator.lv2` and `FeedbackResonator.vst3` appear in `build/bin`. Copy the whole folders to:

| | LV2 | VST3 |
|---|---|---|
| Linux | `~/.lv2` | `~/.vst3` |
| macOS | `~/Library/Audio/Plug-Ins/LV2` | `~/Library/Audio/Plug-Ins/VST3` |
| Windows | `%APPDATA%\LV2` | `C:\Program Files\Common Files\VST3` |

GitHub also builds the three systems on each change (Actions > plugin > Artifacts). Those builds are not signed; if
macOS blocks a downloaded one: `xattr -dr com.apple.quarantine ~/Library/Audio/Plug-Ins/VST3/FeedbackResonator.vst3`

## Controls

`gain in`, `feedback`, `amp`, `deltime`, `damp`, `mod`, `vol` and `notch` are those of the Feedback1 window.

- `chord`: the guitar chords of `Chords.sc`. In `custom` the six `note` sliders are used instead
- `string 1`..`string 6`: read only, the note that each string is playing (40 is E2). They follow the chord, `base`, MIDI
  and `scramble`. The bends are not shown
- `note 1`..`note 6`: semitones above `base`. `f.chord([0,7,12,15,19,24]+40)` is base 40 and those six notes
- `bend 1`..`bend 6`: detunes each string, as in the Chord window. They also work on the chords of the menu
- `detune`: opens all the strings at once, each one by a different amount (always the same). It is added to the bends
- `base`: MIDI note that transposes everything. The names in `chord` are right when it is 40 (E)
- `dry/wet`: 0 is only the input, as it arrives (`gain in` and `vol` do not change it), and 1 only the feedback system
- `tame`: holds the feedback down without killing it. It is an automatic gain inside the loop: the higher, the quieter
  the feedback. 0 is off. It is not in Feedback1.sc. `notch` also holds it down, but by making it jump to other pitches
- `scramble`: shuffles the chord among the strings each time it is pressed, on or off. The order is not saved
- MIDI notes transpose the chord so that its first string plays that note (plus its bend), until the next note or until `base` is moved

As in the original, it sounds without input. To use it only as an instrument, set `gain in` to 0 (here it is 1 by default,
in Feedback1.sc it is 0).

## Differences with Feedback1.sc

- The loop is internal, there is no loop bus: other effects cannot be inserted INTO the loop (`notch` is inside it)
- The five reverb times are fixed. In SuperCollider they are random each time the SynthDef is compiled
- Presets are those of the host. It does not read the `.preset` files
- The limiter delays the output 20 ms, as in SuperCollider. It is not reported to the host as latency, so that the
  host does not delay the rest of the tracks

## Files

- `FeedbackResonatorDSP.hpp`: the sound. Plain C++, one struct for each UGen
- `FeedbackResonatorPlugin.cpp`: parameters and MIDI
- `DistrhoPluginInfo.h`: name and identifiers
