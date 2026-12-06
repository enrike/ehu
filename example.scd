/* FEEDBACK
*/
f = Feedback1();


/* EFFECTS
// effects I use in combination with the feedback unit. some are just quick tests
*/
AutoNotchGUI();
TremoloGUI();
NormalizerGUI();
CompanderGUI();
CompressorGUI();
FreqShiftGUI();
LimiterGUI();
PitchShiftGUI();
ChaosPitchShiftGUI();
PitchShiftDispersionGUI()
GainLimiterGUI();
DelayGUI();
FreeverbGUI();
GVerbGUI();
GainGUI()
M2stGUI(); // takes a mono channel and duplicates it in two channels
Shooter(filepath:"/path/to/folder/with/files") // shots a sample when onset is detected. (max 5 layers at the same time)
Mirror(); // reverse play then incoming sound when onset is detected
PatcherGUI() // patches the audio from a bus into another bus
//SoundGateGUI() // reverse noise gate (only low noise passes)
Chrono() // just a GUI chronometer that counts to 59:59

Launcher(); // simple GUI to launch all effects above

ChannelEQ(); // download and install from https://github.com/enrike/supercollider-channeleq requieres wslib and tabbed views quarks
ChannelEQ(10); // you can use the loop bus value to control the internal feedback EQ

BufferPlayerGUI() // play a sound file
One2Many()



/* PADS
GUI to control the samples located in a folder.
It can be used together with NanoKontrol2. Each sample (up to 8) will be controlled by one control area in the NK2.
R1 > play/stop, M1 > loop on/off, S1 > switch direction, Vol1 > amplitude, Knob1 > pitch, etc...
*/

/* NOTE FOR MAC USERS: you might need to pass the path without the *.flac. ony the "/path/to/files/"
*/
Pads("/path/to/files/*.flac", // Pads arguments
	out:0, // buses to output the audio [0,1]
	col:5, // how many columns the window should contain
	size:120, // horizonal size of the button, vertical will be 0.75. pass 100@50 if you want to specify both
	amp:1, // inital amp. it should also take an array [0,1,0,0,1,0,0,1]
	midif:1, // connect to nanokontrol2 MIDI controller?
	loop:0,  // init loop state. it should also take an array [0,1,0,0,1,0,0,1]
	tail:0, // addToTail the synth or not
	nk2:[0,3,5], // nanokontrol2 asign which control will be linked to which sample. eg [0,3,5], first sound > control number 0, second sound control number 3
	randmode:0, // 1 will create a single button that will trigger random samples from the path
	mode:0, // 0 on/off switch, 1 trigger, 2 layers sounds. 3 click on / release off.
	pitchlock: 0, // disable pitch knob. avoid unwanted pitch changes. it should also take an array [0,1,0,0,1,0,0,1]
)

Pads("/path/to/files/*.flac", randmode:1) // single button triggers random samples from path
Pads("/path/to/files/*.flac", mode:0)

p=Pads("/path/to/files/*.flac")
p.play(0,2) // will play pad 0 and 2. you must wait until the Pad has been propely initiated to run this
p.stop(3,4)

PadsLauncher()


// PRESET SYSTEM.
/* the save/open buttons allow to save and load the current state of the window and GUI inside the "presets" directory.
Save will name the preset like EFFECTNAME_yearmothday_hourminsecs.preset
When the window opens it tries to load a prest named "presets/EFFECTNAME_default.preset"
they can be loaded like this too:
*/

CompanderGUI(preset:"201024_182949"); // will load "presets/compander_201024_182949.preset"
GainLimiterGUI(preset:"201024_160150"); // will load "presets/gainlimiter_201024_160150.preset". Beware the missing capitals

// presets + defer
( // if you use defer you must pass the ref to nowExecutingPath to find the presets folder
x = thisProcess.nowExecutingPath.dirname;
{
	CompanderGUI(exepath:x, preset:"201024_182949"); //make sure the presets are there
	AutoNotchGUI(exepath:x, preset:"201026_122236");
	ChannelEQ();
	GainLimiterGUI(exepath:x, preset:"201026_122001");
}.defer(3); // for instance
)



// AUTO system and auto presets
/* auto button just opens a window that allows to set each slider to a rand variable every N secs. Presets can be saved and also set on initialization. This below should open Feedback and its auto window with the default auto preset
*/
Feedback1(autopreset:"default");


// save ALL open window's current state at the same time
~ehuws.collect(_.save)
// because each wind add itsleft to ~ehuws list
~ehuws.collect(_.save("bigmuff")) // will save the presets under "bigmuff" tag instead of inserting the date-time stamp


// controlling from code
/* The GUI widgets can be controlled from code. Widget names can be checked in the code Effects.sc in the controls List. eg controls[\delt]
*/
d = DelayGUI();
d.update(\delt, 1.0.rand) // name of the widget, value
