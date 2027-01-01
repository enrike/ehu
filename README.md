# ehu
Experimental tools to make music based in supercollider by ixi-audio.net under the Ikersoinu research group at the Art and Technology department of the University of the Basque Country (EHU/UPV).

This project grew around the Feedback1.sc system.

license GPL

check example.scd file for usage

Description:
- Feedback1 is the a feedback system. The synthdef is based on https://sccode.org/1-U by Nathaniel Virgo

- GNeck simulates a guitar neck to be able to set chords

- ChordsGUI allows to manually set each a 6 note chord

- AutoGUI allows to generate random values for slider controls in Feedback1

- Chords contains the MIDI values for standard guitar chords (asumming stardard tuning and normalised to 0)

- Effects: there are several simple effects that can be connected to the output chanel of the Feedback or INTO the loop channel of the Feedback (defaults to channel 10). Experiment with those different options.
Tremolo, Normalizer, Compresor/Expander, EQ, Limiter, AutoNotch (notches the main resonant frequency automatically), etc...

There are also tools used to construct the GUIs (EffectsGUI.sc, AutoGUI.sc, ParamWinGUI.sc)

![screenshot](/screenshot.jpg?raw=true "screenshot")



## Plugin

Feedback1 is also available as Feedback Resonator, an LV2 / VST3 plugin for Linux, macOS and Windows, see [plugin](plugin/README.md).

## MIDI

The MIDI mappings are made for a Korg nanoKONTROL2 with its factory settings. Press "midi" in a window to connect it.
If two windows use the same control (Feedback1 and Pads both use the faders), the control moves the window where you
pressed "midi" last, never both. Press "midi" again in the other window to get the controls back.

## Tests

`tests/run_tests.sh` runs `tests/run_tests.scd` without opening windows on screen and exits with an error if any check fails. It needs `sclang`; the audio tests also need `scsynth` and a running audio backend (on a machine without a sound card, `jackd -d dummy &` is enough). The tests can also be run from the IDE by evaluating `tests/run_tests.scd`.
