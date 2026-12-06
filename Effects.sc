
/*
Launcher.new
TremoloGUI.new;
NormalizerGUI.new;
LimiterGUI.new;
CompanderGUI.new;
AutoNotch.new;
*/


ControlGUI {
	var w, chrono, sttime;
	*new{
		^super.new.init();
	}

	init{
		w=Window("Control", Rect(0, 200,250,70));
		Button(w, Rect(0, 40, 250,30)).states_([
			["RECORD", Color.white, Color.black],
			["RECORDING", Color.black, Color.red]] )
		.action_({|but|
			if (but.value==1, {
				Server.default.recHeaderFormat = "wav";
				Server.default.record;
				//s.record(Platform.recordingsDir++Platform.pathSeparator++Date.getDate.stamp++".wav");
			},{
				Server.default.stopRecording
			})
		});
		w.alwaysOnTop=true;
		w.front;

		//sttime = Process.elapsedTime;
		chrono = Task({});
	}


}

Launcher {
	var path, w;

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		if (exepath.isNil, { // MUST FIND ANOTHER SOLUTION. it does not work if new inside a defer
			try { path = thisProcess.nowExecutingPath.dirname} { path=Platform.userHomeDir }
		},{
			path = exepath;
		});

		this.close;
		~utils = List.new;//refs to GUI windows

		"find launched utils --> ~utils".postln;

		w = Window.new("Launcher", 120@100).alwaysOnTop=true;
		w.view.decorator = FlowLayout(w.view.bounds);
		w.view.decorator.gap=2@2;
		w.onClose = {
			this.close;
		};

		w.view.decorator.nextLine;

		SimpleButton(w,"feedback",{
			~utils.add( Feedback1.new(path) );
		});

		SimpleButton(w,"EQ",{
			try { ~utils.add( ChannelEQ.new) }
			{"cannot find ChannelEQ class. try installing it from http://github.com/enrike/supercollider-channeleq".postln}
		});

		SimpleButton(w,"anotch",{
			~utils.add( AutoNotchGUI.new(path) );
		});

		/*		SimpleButton(w,"Dcomp",{
		~utils.add( DCompanderGUI.new(path) );
		});*/

		SimpleButton(w,"comp",{
			~utils.add( CompanderGUI.new(path) );
		});

		SimpleButton(w,"tremolo",{
			~utils.add( TremoloGUI.new(path) );
		});

		SimpleButton(w,"normalizer",{
			~utils.add( NormalizerGUI.new(path) );
		});

		SimpleButton(w,"limiter",{
			~utils.add( LimiterGUI.new(path) );
		});

		SimpleButton(w,"player",{
			~utils.add( BufferPlayerGUI.new(path) );
		});

		SimpleButton(w,"fshift",{
			~utils.add( FreqShiftGUI.new(path) );
		});

		SimpleButton(w,"gain",{
			~utils.add( GainLimiterGUI.new(path) );
		});

		w.front
	}

	close {
		~utils.do{|ut|
			("-"+ut).postln;
			try {ut.close}
		}
	}
}



GainGUI : EffectGUI {

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		//midisetup = [[\gain, 16], [\xfade, 17]]; // control, MIDI effect channel

		synthdef = SynthDef(\gain, {|in=0, out=0, gain=0, xfade= 0|
			var bus_signal, in_signal;
			in_signal = In.ar(in, 2);
			bus_signal = in_signal * gain;
			bus_signal = (bus_signal * xfade) + (in_signal * (1 - xfade));
			EffectGUI.busOut(in, out, bus_signal, in_signal);
		});

		super.gui("Gain", 430@70); // init super gui w

		w.view.decorator.nextLine;

		order.add(\gain);
		controls[\gain] = EZSlider( w,         // parent
			slbounds,    // bounds
			"gain",  // label
			ControlSpec(0.001, 10, \lin, 0.001, 0.1),     // controlSpec
			{ |ez| synth.set(\gain, ez.value) } // action
		);
		controls[\gain].numberView.maxDecimals = 3 ;
		this.pbut(\gain);

		order.add(\xfade);
		controls[\xfade] = EZSlider( w,         // parent
			slbounds,    // bounds
			"dry/wet",  // label
			ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
			{ |ez| synth.set(\xfade, ez.value) } // action
		).valueAction_(0);
		controls[\xfade].numberView.maxDecimals = 3 ;
		this.pbut(\xfade);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}
}


TremoloGUI : EffectGUI {

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		//midisetup = [[\tremolo, 16], [\xfade, 17]]; // control, MIDI effect channel

		synthdef = SynthDef(\trem, {|in=0, out=0, freq=0, xfade= 0|
			var bus_signal, in_signal;
			in_signal = In.ar(in, 2);
			bus_signal = in_signal * SinOsc.ar(freq);
			bus_signal = (bus_signal * xfade) + (in_signal * (1 - xfade));
			EffectGUI.busOut(in, out, bus_signal, in_signal);
		});

		super.gui("Tremolo", 430@70); // init super gui w

		w.view.decorator.nextLine;

		order.add(\tremolo);
		controls[\tremolo] = EZSlider( w,         // parent
			slbounds,    // bounds
			"freq",  // label
			ControlSpec(0.001, 50, \lin, 0.001, 0.1),     // controlSpec
			{ |ez| synth.set(\freq, ez.value) } // action
		);
		controls[\tremolo].numberView.maxDecimals = 3 ;
		this.pbut(\tremolo);

		order.add(\xfade);
		controls[\xfade] = EZSlider( w,         // parent
			slbounds,    // bounds
			"dry/wet",  // label
			ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
			{ |ez| synth.set(\xfade, ez.value) } // action
		).valueAction_(0);
		controls[\xfade].numberView.maxDecimals = 3 ;
		this.pbut(\xfade);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}
}















////////////////////////////////////////////////
NormalizerGUI : EffectGUI {

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		synthdef = SynthDef(\norm, {|in=0, out=0, level=0, xfade= 0|
			var bus_signal, in_signal;
			in_signal= In.ar(in, 2) ;
			bus_signal = Normalizer.ar(in_signal, level, 0.01);
			bus_signal = (bus_signal * xfade) + (in_signal * (1 - xfade));
			EffectGUI.busOut(in, out, bus_signal, in_signal);
		});

		super.gui("Normalizer", Rect(310,320, 430, 70)); // init super gui w

		w.view.decorator.nextLine;

		controls[\level] = EZSlider( w,         // parent
			slbounds,    // bounds
			"level",  // label
			ControlSpec(0, 1, \lin, 0.001, 1),     // controlSpec
			{ |ez| synth.set(\level, ez.value) } // action
		);
		this.pbut(\level);

		controls[\xfade] = EZSlider( w,         // parent
			slbounds,    // bounds
			"dry/wet",  // label
			ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
			{ |ez| synth.set(\xfade, ez.value) } // action
		).valueAction_(0);
		this.pbut(\xfade);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}
}




LimiterGUI : EffectGUI {

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		synthdef = SynthDef(\lim, {|in=0, out=0, level=0, xfade= 0|
			var bus_signal, in_signal;
			in_signal= In.ar(in, 2) ;
			bus_signal =  Limiter.ar(in_signal, level.asFloat);
			//bus_signal = (bus_signal * xfade) + (in_signal * (1 - xfade));
			EffectGUI.busOut(in, out, bus_signal, in_signal);
		});

		super.gui("Limiter", Rect(310,250, 430, 70)); // init super gui w

		w.view.decorator.nextLine;

		controls[\level] = EZSlider( w,         // parent
			slbounds,    // bounds
			"level",  // label
			ControlSpec(0, 1, \lin, 0.001, 1),     // controlSpec
			{ |ez| synth.set(\level, ez.value.asFloat) } // action
		).valueAction_(1); // 0 would silence everything
		this.pbut(\level);

		controls[\xfade] = EZSlider( w,         // parent
			slbounds,    // bounds
			"dry/wet",  // label
			ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
			{ |ez| synth.set(\xfade, ez.value) } // action
		).valueAction_(0);
		this.pbut(\xfade);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}
}




PatcherGUI : EffectGUI { // just read a bus and send that signal to another bus

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		synthdef = SynthDef(\patcher, {|in=0, out=0, level=0, mode=0|
			Out.ar(out, In.ar(in, 2)*level); // new signal line at out
			Out.ar(in, In.ar(in, 2)*level*mode); // old signal line still at in if mode not 0
		});

		super.gui("Patcher", Rect(310,250, 430, 50)); // init super gui w

		controls[\onoff] = Button(w, 50@20)
		.states_([
			["in|out", Color.white, Color.black],
			["in>out", Color.black, Color.red],
		])
		.action_({ arg bu;
			bu.value.postln;
			synth.set(\mode, bu.value)
		});

		w.view.decorator.nextLine;

		controls[\level] = EZSlider( w,         // parent
			slbounds,    // bounds
			"level",  // label
			ControlSpec(0, 1, \lin, 0.001, 1),     // controlSpec
			{ |ez| synth.set(\level, ez.value.asFloat) } // action
		);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}
}

/*
MultiCompGUI : EffectGUI {

*new {|exepath, preset=\default, autopreset|
^super.new.init(exepath, preset, autopreset);
}

init {|exepath, preset, autopreset|
var compressor;
super.init(exepath);

compressor = { |snd, attack, release, threshold, ratio|
var amplitudeDb, gainDb;
amplitudeDb = Amplitude.ar(snd, attack, release).ampdb;
gainDb = ((amplitudeDb - threshold) * (1 / ratio - 1)).min(0);
snd * gainDb.dbamp;
};

synthdef = SynthDef(\multib, { |in=0, out=0, attack=0.01, release=0.1, threshold= -6,
ratio=4, makeup=1, xfade= 0|
var amplitudeDb, gainDb;
var sig, low, mid, high;
var lowFreq = 300, highFreq = 3200;
sig = In.ar(in, 2);
low = LPF.ar(LPF.ar(sig, lowFreq), lowFreq);
sig = sig - low;
mid = LPF.ar(LPF.ar(sig, highFreq), highFreq);
high = sig - mid;

//low = compressor.(low, attack, release, threshold, ratio);
amplitudeDb = Amplitude.ar(low, attack, release).ampdb;
gainDb = ((amplitudeDb - threshold) * (1 / ratio - 1)).min(0);
low = low * gainDb.dbamp * makeup;

//mid = compressor.(mid, attack, release, threshold, ratio);
amplitudeDb = Amplitude.ar(mid, attack, release).ampdb;
gainDb = ((amplitudeDb - threshold) * (1 / ratio - 1)).min(0);
mid = mid * gainDb.dbamp * makeup;

//high = compressor.(high, attack, release, threshold, ratio);
amplitudeDb = Amplitude.ar(high, attack, release).ampdb;
gainDb = ((amplitudeDb - threshold) * (1 / ratio - 1)).min(0);
high = high * gainDb.dbamp * makeup;

sig = low + mid + high;
XOut.ar(out, xfade, sig);
});

/*		synthdef = SynthDef(\multib, { |in=0, out=0, attack=0.01, release=0.1, threshold= -6,
ratio=4, makeup=1, xfade= 0|
var amplitudeDb, gainDb;
var freqs = [120, 600, 2000, 6000];
var clean, signal, compressed, band, bands=Array.fill(freqs.size+1, {0});
clean = In.ar(in, 2);
signal = clean;
compressed = clean;
freqs.do{|freq, i|
band = LPF.ar(LPF.ar(signal, freq), freq);
bands[i] = band;
signal = signal - band;
};
bands[bands.size-1] = signal - band; // and the last one

bands.do{|ba, i|
amplitudeDb = Amplitude.ar(ba, attack, release).ampdb;
gainDb = ((amplitudeDb - threshold) * (1 / ratio - 1)).min(0);
compressed = compressed + (ba * gainDb.dbamp * makeup);
};

compressed = compressed.sum;
XOut.ar(out, xfade, compressed);
});*/

super.gui("Multiband Compressor", Rect(310,0, 430, 155));

order.add(\attack);
controls[\attack] = EZSlider( w,         // parent
slbounds,    // bounds
"attack",  // label
ControlSpec(0.001, 1, \lin, 0.001, 0.01),     // controlSpec
{ |ez| synth.set(\attack, ez.value) } // action
);
controls[\attack].numberView.maxDecimals = 3 ;
this.pbut(\attack);

order.add(\release);
controls[\release] = EZSlider( w,         // parent
slbounds,    // bounds
"release",  // label
ControlSpec(0.001, 1, \lin, 0.001, 0.1),     // controlSpec
{ |ez| synth.set(\release, ez.value) } // action
);
controls[\release].numberView.maxDecimals = 3 ;
this.pbut(\release);

order.add(\thresh);
controls[\thresh] = EZSlider( w,         // parent
slbounds,    // bounds
"thresh",  // label
ControlSpec(-10, 1, \lin, 0.001, -6),     // controlSpec
{ |ez| synth.set(\thresh, ez.value) } // action
);
//controls[\thresh].numberView.maxDecimals = 3 ;
this.pbut(\thresh);

order.add(\ratio);
controls[\ratio] = EZSlider( w,         // parent
slbounds,    // bounds
"ratio",  // label
ControlSpec(0.1, 6, \lin, 0.001, 4),     // controlSpec
{ |ez| synth.set(\ratio, ez.value) } // action
);
controls[\ratio].numberView.maxDecimals = 3 ;
this.pbut(\ratio);

order.add(\makeup);
controls[\makeup] = EZSlider( w,         // parent
slbounds,    // bounds
\makeup,  // label
ControlSpec(1, 3, \lin, 0.001, 1),     // controlSpec
{ |ez| synth.set(\makeup, ez.value) } // action
);
//controls[\makeup].numberView.maxDecimals = 3 ;
this.pbut(\makeup);

controls[\xfade] = EZSlider( w,         // parent
slbounds,    // bounds
"dry/wet",  // label
ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
{ |ez| synth.set(\xfade, ez.value) } // action
).valueAction_(0);
this.pbut(\xfade);

if (preset.isNil.not, { // not loading a preset file by default
super.preset( w.name, preset ); // try to read and apply the default preset
});

if (autopreset.isNil.not, {
{ this.auto(autopreset) }.defer(1) // not in a hurry
});
}
}*/

SoundGateGUI : EffectGUI {

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);


		synthdef = SynthDef(\soundgate, { |in=0, out=0, attack=0.01, release=0.1, thresh= -6,
			ratio=4, makeup=1, xfade= 0|
			var amplitudeDb, gainDb, sig;
			var bus_signal, in_signal;
			in_signal = In.ar(in, 2);
			amplitudeDb = Amplitude.ar(in_signal, attack, release).ampdb;
			bus_signal = in_signal / (50-amplitudeDb).dbamp;

			//gainDb = ((amplitudeDb - thresh) * (1 / ratio - 1)).min(0);
			//bus_signal = (in_signal / gainDb.dbamp) * (makeup+1);
			bus_signal = (bus_signal * xfade) + (in_signal * (1 - xfade));
			EffectGUI.busOut(in, out, bus_signal, in_signal);
		});

		super.gui("Soundgate", Rect(310,0, 430, 155));

		order.add(\attack);
		controls[\attack] = EZSlider( w,         // parent
			slbounds,    // bounds
			"attack",  // label
			ControlSpec(0.001, 1, \lin, 0.001, 0.01),     // controlSpec
			{ |ez| synth.set(\attack, ez.value) } // action
		);
		controls[\attack].numberView.maxDecimals = 3 ;
		this.pbut(\attack);

		order.add(\release);
		controls[\release] = EZSlider( w,         // parent
			slbounds,    // bounds
			"release",  // label
			ControlSpec(0.001, 1, \lin, 0.001, 0.1),     // controlSpec
			{ |ez| synth.set(\release, ez.value) } // action
		);
		controls[\release].numberView.maxDecimals = 3 ;
		this.pbut(\release);

		order.add(\thresh);
		controls[\thresh] = EZSlider( w,         // parent
			slbounds,    // bounds
			"thresh",  // label
			ControlSpec(-30, 0, \lin, 0.001, -6),     // controlSpec
			{ |ez| synth.set(\thresh, ez.value) } // action
		);
		//controls[\thresh].numberView.maxDecimals = 3 ;
		this.pbut(\thresh);

		order.add(\ratio);
		controls[\ratio] = EZSlider( w,         // parent
			slbounds,    // bounds
			"ratio",  // label
			ControlSpec(1, 10, \lin, 0.01, 4),     // controlSpec
			{ |ez| synth.set(\ratio, ez.value) } // action
		);
		//controls[\ratio].numberView.maxDecimals = 3 ;
		this.pbut(\ratio);

		order.add(\makeup);
		controls[\makeup] = EZSlider( w,         // parent
			slbounds,    // bounds
			\makeup,  // label
			ControlSpec(0, 5, \lin, 0.001, 0),     // controlSpec
			{ |ez| synth.set(\makeup, ez.value) } // action
		);
		//controls[\makeup].numberView.maxDecimals = 3 ;
		this.pbut(\makeup);

		controls[\xfade] = EZSlider( w,         // parent
			slbounds,    // bounds
			"dry/wet",  // label
			ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
			{ |ez| synth.set(\xfade, ez.value) } // action
		).valueAction_(0);
		this.pbut(\xfade);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});

	}
}



CompressorGUI : EffectGUI {

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		synthdef = SynthDef(\comp, { |in=0, out=0, attack=0.01, release=0.1, thresh= -6,
			ratio=4, makeup=1, xfade= 0|
			var amplitudeDb, gainDb, sig;
			var bus_signal, in_signal;
			in_signal = In.ar(in, 2);
			amplitudeDb = Amplitude.ar(in_signal, attack, release).ampdb;
			gainDb = ((amplitudeDb - thresh) * (1 / ratio - 1)).min(0);
			bus_signal = in_signal * gainDb.dbamp * (makeup+1);
			bus_signal = (bus_signal * xfade) + (in_signal * (1 - xfade));
			EffectGUI.busOut(in, out, bus_signal, in_signal);
		});

		super.gui("Compressor", Rect(310,0, 430, 155));

		order.add(\attack);
		controls[\attack] = EZSlider( w,         // parent
			slbounds,    // bounds
			"attack",  // label
			ControlSpec(0.001, 1, \lin, 0.001, 0.01),     // controlSpec
			{ |ez| synth.set(\attack, ez.value) } // action
		);
		controls[\attack].numberView.maxDecimals = 3 ;
		this.pbut(\attack);

		order.add(\release);
		controls[\release] = EZSlider( w,         // parent
			slbounds,    // bounds
			"release",  // label
			ControlSpec(0.001, 1, \lin, 0.001, 0.1),     // controlSpec
			{ |ez| synth.set(\release, ez.value) } // action
		);
		controls[\release].numberView.maxDecimals = 3 ;
		this.pbut(\release);

		order.add(\thresh);
		controls[\thresh] = EZSlider( w,         // parent
			slbounds,    // bounds
			"thresh",  // label
			ControlSpec(-30, 0, \lin, 0.001, -6),     // controlSpec
			{ |ez| synth.set(\thresh, ez.value) } // action
		);
		//controls[\thresh].numberView.maxDecimals = 3 ;
		this.pbut(\thresh);

		order.add(\ratio);
		controls[\ratio] = EZSlider( w,         // parent
			slbounds,    // bounds
			"ratio",  // label
			ControlSpec(1, 10, \lin, 0.01, 4),     // controlSpec
			{ |ez| synth.set(\ratio, ez.value) } // action
		);
		//controls[\ratio].numberView.maxDecimals = 3 ;
		this.pbut(\ratio);

		order.add(\makeup);
		controls[\makeup] = EZSlider( w,         // parent
			slbounds,    // bounds
			\makeup,  // label
			ControlSpec(0, 5, \lin, 0.001, 0),     // controlSpec
			{ |ez| synth.set(\makeup, ez.value) } // action
		);
		//controls[\makeup].numberView.maxDecimals = 3 ;
		this.pbut(\makeup);

		controls[\xfade] = EZSlider( w,         // parent
			slbounds,    // bounds
			"dry/wet",  // label
			ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
			{ |ez| synth.set(\xfade, ez.value) } // action
		).valueAction_(0);
		this.pbut(\xfade);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}
}



CompanderGUI : EffectGUI {

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		//midisetup = [[\thresh, 18], [\slopeBelow, 19], [\slopeAbove, 20], [\clampTime, 21],
		//	[\relaxTime, 22], [\xfade, 23]]; // control, MIDI effect channel

		synthdef = SynthDef(\compexp, {|in=0, out=0, thresh=0.5, slopeBelow=1, slopeAbove=1, clampTime=0.01,
			relaxTime=0.01, xfade= 0|
			var bus_signal, in_signal;
			in_signal = In.ar(in, 2);
			bus_signal = Compander.ar(in_signal, in_signal, thresh, slopeBelow.lag(0.05),
				slopeAbove.lag(0.05), clampTime.lag(0.05), relaxTime.lag(0.05));
			bus_signal = (bus_signal * xfade) + (in_signal * (1 - xfade));
			EffectGUI.busOut(in, out, bus_signal, in_signal);
		});

		super.gui("Compressor_Expander", Rect(310,0, 430, 155));

		//StaticText(w, 20@18);

		SimpleButton(w,"comp",{
			controls[\slopeBelow].valueAction_(1);
			controls[\slopeAbove].valueAction_(0.5);
		});
		SimpleButton(w,"gate",{
			controls[\slopeBelow].valueAction_(5);
			controls[\slopeAbove].valueAction_(1);
		});
		SimpleButton(w,"lim",{
			controls[\slopeBelow].valueAction_(1);
			controls[\slopeAbove].valueAction_(0.1);
		});
		SimpleButton(w,"sust",{
			controls[\slopeBelow].valueAction_(0.1);
			controls[\slopeAbove].valueAction_(1);
		});

		w.view.decorator.nextLine;

		////////////////////////

		order.add(\thresh);
		controls[\thresh] = EZSlider( w,         // parent
			slbounds,    // bounds
			"thresh",  // label
			ControlSpec(0.001, 1, \lin, 0.001, 0.5),     // controlSpec
			{ |ez| synth.set(\thresh, ez.value) } // action
		);
		controls[\thresh].numberView.maxDecimals = 3 ;
		this.pbut(\thresh);

		order.add(\slopeBelow);
		controls[\slopeBelow] = EZSlider( w,         // parent
			slbounds,    // bounds
			"slpBelow",  // label
			ControlSpec(0, 5, \lin, 0.01, 1),     // controlSpec
			{ |ez| synth.set(\slopeBelow, ez.value) } // action
		);
		controls[\slopeBelow].numberView.maxDecimals = 3 ;
		this.pbut(\slopeBelow);

		order.add(\slopeAbove);
		controls[\slopeAbove] = EZSlider( w,         // parent
			slbounds,    // bounds
			"slpAbove",  // label
			ControlSpec(0, 5, \lin, 0.01, 0.5),     // controlSpec
			{ |ez| synth.set(\slopeAbove, ez.value) } // action
		);
		controls[\slopeAbove].numberView.maxDecimals = 3 ;
		this.pbut(\slopeAbove);

		order.add(\clampTime);
		controls[\clampTime] = EZSlider( w,         // parent
			slbounds,    // bounds
			"clpTime",  // label
			ControlSpec(0, 3, \lin, 0.001, 0.01),     // controlSpec
			{ |ez| synth.set(\clampTime, ez.value) } // action
		);
		controls[\clampTime].numberView.maxDecimals = 3 ;
		this.pbut(\clampTime);

		order.add(\relaxTime);
		controls[\relaxTime] = EZSlider( w,         // parent
			slbounds,    // bounds
			"rlxTime",  // label
			ControlSpec(0, 3, \lin, 0.001, 0.01),     // controlSpec
			{ |ez| synth.set(\relaxTime, ez.value) } // action
		);
		controls[\relaxTime].numberView.maxDecimals = 3 ;
		this.pbut(\relaxTime);

		controls[\xfade] = EZSlider( w,         // parent
			slbounds,    // bounds
			"dry/wet",  // label
			ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
			{ |ez| synth.set(\xfade, ez.value) } // action
		).valueAction_(0);
		this.pbut(\xfade);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}
}



AutoMultiNotchGUI : EffectGUI {

	var pitchOSCF, label, uid;

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	send {
		synthdef = SynthDef(\automultinotch, {|in=0, out=0, nodes=4, rq=0.2, db= -24, lag=5, uid=666|
			var freq=1000, has_freq, sig, env, dry;
			dry = In.ar(in, 2);
			sig = dry;

			// nodes.do ran only once (nodes is a control, not a number), so there was always one notch.
			// Build the 8 the slider allows and turn off (0 dB) the ones over nodes
			8.do{|i|
				# freq, has_freq = Pitch.kr( Mix.new(sig), ampThreshold: 0.02, median: 7); // get the main resonant frequency
				sig = BPeakEQ.ar(sig, freq: freq.lag(lag), rq: rq.lag(lag), db: (db * (nodes > i)).lag(lag));
			};

			env = EnvGen.kr(Env.asr(0.05, 1, 0.05), 1, doneAction: 2);
			EffectGUI.busOut(in, out, (sig * env) + (dry * (1 - env)), dry);
		});
		synthdef.load;
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		uid = UniqueID.next;

		this.gui("AutoMultiNotch", 360@115);

		//label = StaticText(w, 40@18).string_("--").resize_(3);

		w.view.decorator.nextLine;

		controls[\nodes] = EZSlider( w,         // parent
			slbounds,    // bounds
			"n",  // label
			ControlSpec(1, 8, \lin, 1, 4),     // controlSpec
			{ |ez| synth.set(\nodes, ez.value)	}, // action
			labelWidth:17
		);
		this.pbut(\nodes);

		controls[\rq] = EZSlider( w,         // parent
			slbounds,    // bounds
			"rq",  // label
			ControlSpec(0.1, 10, \lin, 0.001, 0.1),     // controlSpec
			{ |ez| synth.set(\rq, ez.value)	}, // action
			labelWidth:17
		);
		this.pbut(\rq);

		controls[\db] = EZSlider( w,         // parent
			slbounds,    // bounds
			"db",  // label
			ControlSpec(-100, 20, \lin, 0.001, -24),     // controlSpec
			{ |ez| synth.set(\db, ez.value) }, // action
			labelWidth:17
		);
		this.pbut(\db);

		controls[\lag] = EZSlider( w,         // parent
			slbounds,    // bounds
			"lag",  // label
			ControlSpec(0.1, 10, \lin, 0.001, 0.1),     // controlSpec
			{ |ez| synth.set(\lag, ez.value)	}, // action
			labelWidth:17
		);
		this.pbut(\lag);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}

	audio {
		Server.default.waitForBoot{
			synth.free;
			this.send;
			Server.default.sync;
			Server.default.bind {
				synth = Synth.tail(Server.default, synthdef.name, [\uid, uid]);
			};
			Server.default.sync;
			if (closed, { synth.free; synth = nil }, { // the window was closed while the synth was starting
				{ this.updateSynth }.defer;
				("run"+synth.defName+"synth").postln;
			});
		};
	}

	close { // extend
		pitchOSCF.free;
		super.close;
	}
}



AutoNotchGUI : EffectGUI {

	var pitchOSCF, label, uid;

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	*synthDef { // also used by Feedback1's notch button
		^SynthDef(\autonotch, {|in=0, out=0, rq=0.2, db= -24, lag=5, uid=666|
			var freq=1000, has_freq, sig, env, dry;
			dry = In.ar(in, 2);
			sig = dry;
			# freq, has_freq = Pitch.kr( Mix.new(sig), ampThreshold: 0.02, median: 7); // get the main resonant frequency
			SendReply.kr(Impulse.kr(10), '/pitch', [freq, has_freq], uid);
			sig = BPeakEQ.ar(sig, freq: freq.lag(lag), rq: rq.lag(lag), db: db.lag(lag));
			env = EnvGen.kr(Env.asr(0.05, 1, 0.05), 1, doneAction: 2);
			EffectGUI.busOut(in, out, (sig * env) + (dry * (1 - env)), dry);
		});
	}

	send {
		synthdef = this.class.synthDef;
		synthdef.load;
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		uid = UniqueID.next;

		pitchOSCF = OSCFunc({|msg|
			//synth.set(\uid, uid); // very bad code. make sure it is the right one
			if (msg[2] == uid, {
				{ label.string = msg[3].asString.split($.)[0] }.defer;
			})
		}, '/pitch', Server.default.addr);

		this.gui("AutoNotch", 360@90);

		label = StaticText(w, 40@18).string_("--").resize_(3);

		w.view.decorator.nextLine;

		controls[\rq] = EZSlider( w,         // parent
			slbounds,    // bounds
			"rq",  // label
			ControlSpec(0.1, 10, \lin, 0.001, 0.1),     // controlSpec
			{ |ez| synth.set(\rq, ez.value)	}, // action
			labelWidth:17
		);
		this.pbut(\rq);

		controls[\db] = EZSlider( w,         // parent
			slbounds,    // bounds
			"db",  // label
			ControlSpec(-100, 20, \lin, 0.001, -24),     // controlSpec
			{ |ez| synth.set(\db, ez.value) }, // action
			labelWidth:17
		);
		this.pbut(\db);

		controls[\lag] = EZSlider( w,         // parent
			slbounds,    // bounds
			"lag",  // label
			ControlSpec(0.1, 10, \lin, 0.001, 0.1),     // controlSpec
			{ |ez| synth.set(\lag, ez.value)	}, // action
			labelWidth:17
		);
		this.pbut(\lag);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}

	audio {
		Server.default.waitForBoot{
			synth.free;
			this.send;
			Server.default.sync;
			Server.default.bind {
				synth = Synth.tail(Server.default, synthdef.name, [\uid, uid]);
			};
			Server.default.sync;
			if (closed, { synth.free; synth = nil }, { // the window was closed while the synth was starting
				{ this.updateSynth }.defer;
				("run"+synth.defName+"synth").postln;
			});
		};
	}

	close { // extend
		pitchOSCF.free;
		super.close;
	}
}



FreqShiftGUI : EffectGUI {

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		midisetup[\controls].add( [\freq, 23] );

		synthdef = SynthDef(\fshift, {|in=0, out=0, freq=0, phase=0, xfade= 0| //(0..2pi)
			var bus_signal, in_signal;
			in_signal = In.ar(in, 2);
			bus_signal = FreqShift.ar(in_signal, freq, phase);
			bus_signal = (bus_signal * xfade) + (in_signal * (1 - xfade));
			EffectGUI.busOut(in, out, bus_signal, in_signal);
		});

		super.gui("FreqShift", Rect(310,0, 430, 75));

		w.view.decorator.nextLine;

		////////////////////////

		order.add(\freq);
		controls[\freq] = EZSlider( w,         // parent
			slbounds,    // bounds
			"freq",  // label
			ControlSpec(-100, 100, \lin, 0.001, 0),     // controlSpec
			{ |ez| synth.set(\freq, ez.value) } // action
		);
		controls[\freq].numberView.maxDecimals = 3 ;
		this.pbut(\freq);

		controls[\xfade] = EZSlider( w,         // parent
			slbounds,    // bounds
			"dry/wet",  // label
			ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
			{ |ez| synth.set(\xfade, ez.value) } // action
		).valueAction_(0);
		this.pbut(\xfade);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}

}



PitchShiftDispersionGUI : EffectGUI {

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		midisetup[\controls].add( [\pitchRatio, 23]);

		// own name: PitchShiftGUI uses \pshift with other arguments
		synthdef = SynthDef(\pshiftdisp, {|in=0, out=0, windowSize=0.2, pitchRatio=1, pitchDispersion=0, timeDispersion=0, xfade= 0|
			var bus_signal, in_signal, a_signal, b_signal;
			in_signal = In.ar(in, 2);
			bus_signal = PitchShift.ar(in_signal, windowSize: windowSize, pitchRatio: pitchRatio,pitchDispersion: pitchDispersion, timeDispersion: timeDispersion );
			a_signal = PitchShift.ar(in_signal, windowSize: windowSize, pitchRatio: pitchRatio,pitchDispersion: pitchDispersion, timeDispersion: timeDispersion );
			b_signal = PitchShift.ar(in_signal, windowSize: windowSize, pitchRatio: pitchRatio,pitchDispersion: pitchDispersion, timeDispersion: timeDispersion );
			bus_signal = (bus_signal + a_signal + b_signal) / 3;
			bus_signal = (bus_signal * xfade) + (in_signal * (1 - xfade));
			EffectGUI.busOut(in, out, bus_signal, in_signal);
		});

		super.gui("PitchShiftDispersion", Rect(310,0, 430, 150));

		w.view.decorator.nextLine;

		////////////////////////

		order.add(\windowSize);
		controls[\windowSize] = EZSlider( w,         // parent
			slbounds,    // bounds
			"windowSize",  // label
			ControlSpec(0.01, 3, \lin, 0.001, 0.2),     // controlSpec
			{ |ez| synth.set(\windowSize, ez.value) } // PitchShift reads windowSize only when the synth starts: turn OFF/ON to hear it
		);
		controls[\windowSize].numberView.maxDecimals = 3 ;
		this.pbut(\windowSize);

		order.add(\pitchRatio);
		controls[\pitchRatio] = EZSlider( w,         // parent
			slbounds,    // bounds
			"ratio",  // label
			ControlSpec(0, 4, \lin, 0.001, 1),     // controlSpec
			{ |ez| synth.set(\pitchRatio, ez.value) } // action
		);
		controls[\pitchRatio].numberView.maxDecimals = 3 ;
		this.pbut(\pitchRatio);

		order.add(\pitchDispersion);
		controls[\pitchDispersion] = EZSlider( w,         // parent
			slbounds,    // bounds
			"pitchD",  // label
			ControlSpec(0, 3, \lin, 0.001, 1),     // controlSpec
			{ |ez| synth.set(\pitchDispersion, ez.value) } // action
		);
		controls[\pitchDispersion].numberView.maxDecimals = 3 ;
		this.pbut(\pitchDispersion);


		order.add(\timeDispersion);
		controls[\timeDispersion] = EZSlider( w,         // parent
			slbounds,    // bounds
			"timeD",  // label
			ControlSpec(0, 2, \lin, 0.001, 1),     // controlSpec
			{ |ez| synth.set(\timeDispersion, ez.value) } // action
		);
		controls[\timeDispersion].numberView.maxDecimals = 3 ;
		this.pbut(\timeDispersion);

		controls[\xfade] = EZSlider( w,         // parent
			slbounds,    // bounds
			"dry/wet",  // label
			ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
			{ |ez| synth.set(\xfade, ez.value) } // action
		).valueAction_(0);
		this.pbut(\xfade);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}


	audio {|argarr=#[]|
		super.audio(argarr ++ [\windowSize, controls[\windowSize].value]); // windowSize cannot change later
	}
}



PitchShiftGUI : EffectGUI {

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		midisetup[\controls].add( [\pitchRatio, 23]);

		synthdef = SynthDef(\pshift, {|in=0, out=0, pitchRatio=1, pitchDispersion=0, timeDispersion=0, xfade= 0| //(0..2pi)
			var bus_signal, in_signal;
			in_signal = In.ar(in, 2);
			bus_signal = PitchShift.ar(in_signal, pitchRatio: pitchRatio,pitchDispersion: pitchDispersion, timeDispersion: timeDispersion );
			bus_signal = (bus_signal * xfade) + (in_signal * (1 - xfade));
			EffectGUI.busOut(in, out, bus_signal, in_signal);
		});

		super.gui("PitchShift", Rect(310,0, 430, 115));

		w.view.decorator.nextLine;

		////////////////////////

		order.add(\pitchRatio);
		controls[\pitchRatio] = EZSlider( w,         // parent
			slbounds,    // bounds
			"pitchRatio",  // label
			ControlSpec(0, 4, \lin, 0.001, 1),     // controlSpec
			{ |ez| synth.set(\pitchRatio, ez.value) } // action
		);
		controls[\pitchRatio].numberView.maxDecimals = 3 ;
		this.pbut(\pitchRatio);


		order.add(\pitchDispersion);
		controls[\pitchDispersion] = EZSlider( w,         // parent
			slbounds,    // bounds
			"pitchD",  // label
			ControlSpec(0, 3, \lin, 0.001, 1),     // controlSpec
			{ |ez| synth.set(\pitchDispersion, ez.value) } // action
		);
		controls[\pitchDispersion].numberView.maxDecimals = 3 ;
		this.pbut(\pitchDispersion);


		order.add(\timeDispersion);
		controls[\timeDispersion] = EZSlider( w,         // parent
			slbounds,    // bounds
			"timeD",  // label
			ControlSpec(0, 2, \lin, 0.001, 1),     // controlSpec
			{ |ez| synth.set(\timeDispersion, ez.value) } // action
		);
		controls[\timeDispersion].numberView.maxDecimals = 3 ;
		this.pbut(\timeDispersion);

		controls[\xfade] = EZSlider( w,         // parent
			slbounds,    // bounds
			"dry/wet",  // label
			ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
			{ |ez| synth.set(\xfade, ez.value) } // action
		).valueAction_(0);
		this.pbut(\xfade);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}

}


PitchShiftBrownGUI : EffectGUI {

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);


		synthdef = SynthDef(\pshift4, {|in=0, out=0, freq=1, dev=1.0, xfade= 0| //(0..2pi)
			var bus_signal, in_signal=Array();
			in_signal = Array.fill(4, In.ar(in, 2));
			bus_signal =
			// LFBrownNoise0.kr(freq, dev)
			PitchShift.ar(in_signal[0], pitchRatio: LFBrownNoise0.ar(freq, dev).lag) +
			PitchShift.ar(in_signal[1], pitchRatio: LFBrownNoise0.ar(freq, dev).lag) +
			PitchShift.ar(in_signal[2], pitchRatio: LFBrownNoise0.ar(freq, dev).lag) +
			PitchShift.ar(in_signal[3], pitchRatio: LFBrownNoise0.ar(freq, dev).lag) ;
			bus_signal = (bus_signal * xfade) + (in_signal[0] * (1 - xfade)); // the dry signal once, not 4 times
			EffectGUI.busOut(in, out, bus_signal, in_signal[0]);
		});

		super.gui("PitchShiftBrown", Rect(310,0, 430, 100));

		w.view.decorator.nextLine;

		////////////////////////

		order.add(\freq);
		controls[\freq] = EZSlider( w,         // parent
			slbounds,    // bounds
			"freq",  // label
			ControlSpec(0, 100, \lin, 0.001, 20),     // controlSpec
			{ |ez| synth.set(\freq, ez.value) } // action
		);
		controls[\freq].numberView.maxDecimals = 3 ;
		this.pbut(\freq);


		order.add(\dist);
		controls[\dist] = EZSlider( w,         // parent
			slbounds,    // bounds
			"dist",  // label
			ControlSpec(0, 1, \lin, 0.001, 1),     // controlSpec
			{ |ez| synth.set(\dev, ez.value) } // action
		);
		controls[\dist].numberView.maxDecimals = 3 ;
		this.pbut(\dist);

		controls[\xfade] = EZSlider( w,         // parent
			slbounds,    // bounds
			"dry/wet",  // label
			ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
			{ |ez| synth.set(\xfade, ez.value) } // action
		).valueAction_(0);
		this.pbut(\xfade);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}

}







ChaosPitchShiftGUI : EffectGUI {

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		synthdef = SynthDef(\chaoticPitchShift, {|in=0, out=0, a=1.4, b=0.3, xfade= 0|
			var in_signal, bus_signal;
			in_signal = In.ar(in, 2);
			bus_signal = PitchShift.ar(in_signal, pitchRatio:HenonN.ar(SampleRate.ir, a, b));
			bus_signal = (bus_signal * xfade) + (in_signal * (1 - xfade));
			EffectGUI.busOut(in, out, bus_signal, in_signal);
		}).add;

		super.gui("ChaosPitchShift", Rect(310,0, 430, 100));

		w.view.decorator.nextLine;

		////////////////////////

		order.add(\a);
		controls[\a] = EZSlider( w,         // parent
			slbounds,    // bounds
			"a",  // label
			ControlSpec(1, 1.4, \lin, 0.001, 1),     // controlSpec
			{ |ez| synth.set(\a, ez.value) } // action
		);
		controls[\a].numberView.maxDecimals = 3 ;
		this.pbut(\a);

		order.add(\b);
		controls[\b] = EZSlider( w,         // parent
			slbounds,    // bounds
			"b",  // label
			ControlSpec(0, 0.3, \lin, 0.001, 0.3),     // controlSpec
			{ |ez| synth.set(\b, ez.value) } // action
		);
		controls[\b].numberView.maxDecimals = 3 ;
		this.pbut(\b);

		controls[\xfade] = EZSlider( w,         // parent
			slbounds,    // bounds
			"dry/wet",  // label
			ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
			{ |ez| synth.set(\xfade, ez.value) } // action
		).valueAction_(0);
		this.pbut(\xfade);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}

}



/*
DCompanderGUI : EffectGUI {

var freqs, rqs;

*new {|exepath, preset=\default, autopreset|
^super.new.init(exepath, preset, autopreset);
}

init {|exepath, preset, autopreset|
var numBands = 10; // try with more bands.
var startFreq = 30; // freq of the first band.
var endFreq = 15360; // freq of the last one.

freqs = Array.geom(numBands, startFreq, ((endFreq*2)/startFreq)**(1/numBands));
rqs = 1.0/numBands; // tweak this

super.init(exepath);

midisetup = [[\thresh, 18], [\slopeBelow, 19], [\slopeAbove, 20], [\clampTime, 21],
[\relaxTime, 22], [\numBands, 23]]; // control, MIDI effect channel

synthdef = SynthDef(\dcomp, {|in=0, out=0, thresh=0.5, slopeBelow=1, slopeAbove=1, clampTime=0.01,
relaxTime=0.01, xfade= 0|
var signal = In.ar(in, 2);

signal = BBandPass.ar(
[signal], //needs to be a 2D array: [ [ left, right ] ]
freqs,
rqs
).add;

signal = Compander.ar(signal, signal, thresh, slopeBelow.lag(0.05),
slopeAbove.lag(0.05), clampTime.lag(0.05), relaxTime.lag(0.05));
signal = Mix.fill(2, signal);

XOut.ar(out, xfade, signal);
});

this.audio([\freqs, freqs, \rqs, rqs]);

super.gui("D Compressor_Expander", Rect(310,0, 430, 200));

StaticText(w, 20@18);

SimpleButton(w,"comp",{
controls[\slopeBelow].valueAction_(1);
controls[\slopeAbove].valueAction_(0.5);
});
SimpleButton(w,"gate",{
controls[\slopeBelow].valueAction_(5);
controls[\slopeAbove].valueAction_(1);
});
SimpleButton(w,"lim",{
controls[\slopeBelow].valueAction_(1);
controls[\slopeAbove].valueAction_(0.1);
});
SimpleButton(w,"sust",{
controls[\slopeBelow].valueAction_(0.1);
controls[\slopeAbove].valueAction_(1);
});

w.view.decorator.nextLine;

////////////////////////

order.add(\thresh);
controls[\thresh] = EZSlider( w,         // parent
slbounds,    // bounds
"thresh",  // label
ControlSpec(0.001, 1, \lin, 0.001, 0.5),     // controlSpec
{ |ez| synth.set(\thresh, ez.value) } // action
);
controls[\thresh].numberView.maxDecimals = 3 ;
this.pbut(\thresh);

order.add(\slopeBelow);
controls[\slopeBelow] = EZSlider( w,         // parent
slbounds,    // bounds
"slpBelow",  // label
ControlSpec(-2, 5, \lin, 0.001, 1),     // controlSpec
{ |ez| synth.set(\slopeBelow, ez.value) } // action
);
controls[\slopeBelow].numberView.maxDecimals = 3 ;
this.pbut(\slopeBelow);

order.add(\slopeAbove);
controls[\slopeAbove] = EZSlider( w,         // parent
slbounds,    // bounds
"slpAbove",  // label
ControlSpec(-2, 5, \lin, 0.001, 0.5),     // controlSpec
{ |ez| synth.set(\slopeAbove, ez.value) } // action
);
controls[\slopeAbove].numberView.maxDecimals = 3 ;
this.pbut(\slopeAbove);

order.add(\clampTime);
controls[\clampTime] = EZSlider( w,         // parent
slbounds,    // bounds
"clpTime",  // label
ControlSpec(0, 0.3, \lin, 0.001, 0.01),     // controlSpec
{ |ez| synth.set(\clampTime, ez.value) } // action
);
controls[\clampTime].numberView.maxDecimals = 3 ;
this.pbut(\clampTime);

order.add(\relaxTime);
controls[\relaxTime] = EZSlider( w,         // parent
slbounds,    // bounds
"rlxTime",  // label
ControlSpec(0, 0.3, \lin, 0.001, 0.01),     // controlSpec
{ |ez| synth.set(\relaxTime, ez.value) } // action
);
controls[\relaxTime].numberView.maxDecimals = 3 ;
this.pbut(\relaxTime);

order.add(\numBands);
controls[\numBands] = EZSlider( w,         // parent
slbounds,    // bounds
"numBands",  // label
ControlSpec(1, 20, \lin, 1, 10),     // controlSpec
{ |ez|
var numBands = ez.value; // try with more bands.
var startFreq = 30; // freq of the first band.
var endFreq = 15360; // freq of the last one.
freqs = Array.geom(numBands, startFreq, ((endFreq*2)/startFreq)**(1/numBands));
rqs = controls[\rqs].value/numBands; // tweak this

synth.free;
this.audio;

//synth.set(\freqs, freqs);
//synth.set(\rqs, rqs)
} // action
);
this.pbut(\numBands);

order.add(\rqs);
controls[\rqs] = EZSlider( w,         // parent
slbounds,    // bounds
"rqs",  // label
ControlSpec(0.001, 1, \lin, 0.001, 1),     // controlSpec
{ |ez|
var rqs = ez.value/controls[\numBands].value; // tweak this
synth.set(\rqs, rqs)
} // action
);
controls[\rqs].numberView.maxDecimals = 3 ;
this.pbut(\rqs);

controls[\xfade] = EZSlider( w,         // parent
slbounds,    // bounds
"dry/wet",  // label
ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
{ |ez| synth.set(\xfade, ez.value) } // action
).valueAction_(0);
this.pbut(\xfade);

if (preset.isNil.not, { // not loading a preset file by default
super.preset( w.name, preset ); // try to read and apply the default preset
});

if (autopreset.isNil.not, {
{ this.auto(autopreset) }.defer(1) // not in a hurry
});
}
}*/


GainLimiterGUI : EffectGUI {
	var vlay, levels, inOSCFunc, outOSCFunc;

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		synthdef = 	SynthDef(\gain, {|in=0, out=0, gain=1, limit=1, xfade=1|
			var bus_signal, in_signal, dry;
			dry = In.ar(in, 2);
			in_signal = dry * gain;
			SendPeakRMS.kr(in_signal, 10, 3, '/gaininlvl'); // to monitor incoming feedback signal
			bus_signal = Limiter.ar(in_signal, limit);
			SendPeakRMS.kr(bus_signal, 10, 3, '/gainoutlvl'); // to monitor incoming feedback signal
			bus_signal = (bus_signal * xfade) + (in_signal * (1 - xfade));
			EffectGUI.busOut(in, out, bus_signal, dry);
		}).add;

		super.gui("Gain_Limiter", 430@70); // init super gui w

		levels = List.new;

		inOSCFunc = OSCFunc({|msg| {
			levels[..1].do({|lvl, i| // in levels
				lvl.peakLevel = msg[3..][i*2].ampdb.linlin(-80, 0, 0, 1, \min);
				lvl.value = msg[3..][(i*2)+1].ampdb.linlin(-80, 0, 0, 1);
			});
		}.defer;
		}, '/gaininlvl', Server.default.addr);

		outOSCFunc = OSCFunc({|msg| {
			levels[2..].do({|lvl, i| // out levels
				lvl.peakLevel = msg[3..][i*2].ampdb.linlin(-80, 0, 0, 1, \min);
				lvl.value = msg[3..][(i*2)+1].ampdb.linlin(-80, 0, 0, 1);
			});
		}.defer;
		}, '/gainoutlvl', Server.default.addr);

		vlay = VLayoutView(w, 120@17); // size
		4.do{|i|
			levels.add( LevelIndicator(vlay, 4).warning_(0.9).critical_(1.0).drawsPeak_(true) ); // 5 height each
			if (i==1, {CompositeView(vlay, 1)}); // plus 2px separator
		};

		w.view.decorator.nextLine; //////////////////

		order.add(\gain);
		controls[\gain] = EZSlider( w,         // parent
			slbounds,    // bounds
			"gain",  // label
			ControlSpec(0, 20, \lin, 0.1, 1),     // controlSpec
			{ |ez| synth.set(\gain, ez.value) } // action
		);
		this.pbut(\gain);

		order.add(\limit);
		controls[\limit] = EZSlider( w,         // parent
			slbounds,    // bounds
			"limit",  // label
			ControlSpec(0.001, 1, \lin, 0.01, 1),     // controlSpec
			{ |ez| synth.set(\limit, ez.value) } // action
		);
		this.pbut(\limit);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}

	close {
		inOSCFunc.free;
		outOSCFunc.free;
		super.close;
	}
}





DelayGUI : EffectGUI {

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		//midisetup = [[\freq, 23]];

		synthdef = SynthDef(\delay, {|in=0, out=0, delt=0.25, dect=2, xfade=1|
			var bus_signal, in_signal;
			in_signal = In.ar(in, 2);
			bus_signal = CombL.ar(in_signal, maxdelaytime: 2.5, delaytime: delt, decaytime: dect);
			bus_signal = LeakDC.ar(bus_signal); //Large decay times are sensitive to DC bias, so use a LeakDC
			bus_signal = (bus_signal * xfade) + (in_signal * (1 - xfade));
			EffectGUI.busOut(in, out, bus_signal, in_signal);
		}).add;

		super.gui("Delay", Rect(310,0, 430, 100));

		w.view.decorator.nextLine;

		////////////////////////

		order.add(\delt);
		controls[\delt] = EZSlider( w,         // parent
			slbounds,    // bounds
			"delay",  // label
			ControlSpec(0.01, 1.5, \lin, 0.01, 0.25),     // controlSpec
			{ |ez| synth.set(\delt, ez.value) } // action
		);
		controls[\delt].numberView.maxDecimals = 3 ;
		this.pbut(\delt);

		order.add(\dect);
		controls[\dect] = EZSlider( w,         // parent
			slbounds,    // bounds
			"decay",  // label
			ControlSpec(-50, 50, \lin, 0.01, 2),     // controlSpec
			{ |ez| synth.set(\dect, ez.value) } // action
		);
		controls[\dect].numberView.maxDecimals = 3 ;
		this.pbut(\dect);

		controls[\xfade] = EZSlider( w,         // parent
			slbounds,    // bounds
			"dry/wet",  // label
			ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
			{ |ez| synth.set(\xfade, ez.value) } // action
		).valueAction_(0);
		this.pbut(\xfade);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}

}







FreeverbGUI : EffectGUI {

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);
		//midisetup = [[\freq, 23]];

		synthdef = SynthDef(\freeverb, {|in=0, out=0, mix= 1, room= 0.5, damp= 0.5, xfade=1|
			var bus_signal, in_signal;
			in_signal = In.ar(in, 2);
			bus_signal = FreeVerb2.ar(in_signal[0], in_signal[1], mix, room, damp);
			bus_signal = (bus_signal * xfade) + (in_signal * (1 - xfade));
			EffectGUI.busOut(in, out, bus_signal, in_signal);
		}).add;

		super.gui("Freeverb", Rect(310,0, 430, 100));

		w.view.decorator.nextLine;

		////////////////////////

		order.add(\room);
		controls[\room] = EZSlider( w,         // parent
			slbounds,    // bounds
			"room",  // label
			ControlSpec(0, 1, \lin, 0, 0.5),     // controlSpec
			{ |ez| synth.set(\room, ez.value) } // action
		);
		controls[\room].numberView.maxDecimals = 3 ;
		this.pbut(\room);

		order.add(\damp);
		controls[\damp] = EZSlider( w,         // parent
			slbounds,    // bounds
			"damp",  // label
			ControlSpec(0, 1, \lin, 0, 0),     // controlSpec
			{ |ez| synth.set(\damp, ez.value) } // action
		);
		controls[\damp].numberView.maxDecimals = 3 ;
		this.pbut(\damp);

		controls[\xfade] = EZSlider( w,         // parent
			slbounds,    // bounds
			"dry/wet",  // label
			ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
			{ |ez| synth.set(\xfade, ez.value) } // action
		).valueAction_(0);
		this.pbut(\xfade);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}
}

GVerbGUI : EffectGUI {

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		//midisetup = [[\freq, 23]];

		synthdef = SynthDef(\gverb, {|in=0, out=0, roomsize=10, revtime=3, damping=0.5, inputbw=0.5, spread=15, earlyreflevel=0.7, taillevel=0.5, maxroomsize=300 xfade=1|
			var bus_signal, in_signal;
			in_signal = In.ar(in, 2);
			// GVerb takes a mono input. With the stereo in_signal it gave 2 stereo outputs, so the dry signal was added twice
			bus_signal = GVerb.ar(Mix(in_signal), roomsize, revtime, damping, inputbw, spread, 1, earlyreflevel, taillevel, maxroomsize);
			bus_signal = (bus_signal * xfade) + (in_signal * (1 - xfade));
			EffectGUI.busOut(in, out, bus_signal, in_signal);
		}).add;

		super.gui("GVerb", Rect(310,0, 430, 250));

		w.view.decorator.nextLine;

		////////////////////////

		order.add(\roomsize);
		controls[\roomsize] = EZSlider( w,         // parent
			slbounds,    // bounds
			"roomsize",  // label
			ControlSpec(0, 100, \lin, 0, 10),     // controlSpec
			{ |ez| synth.set(\roomsize, ez.value) } // action
		);
		//controls[\room].numberView.maxDecimals = 3 ;
		this.pbut(\roomsize);

		order.add(\revtime);
		controls[\revtime] = EZSlider( w,         // parent
			slbounds,    // bounds
			"revtime",  // label
			ControlSpec(0, 3, \lin, 0, 2),     // controlSpec
			{ |ez| synth.set(\revtime, ez.value) } // action
		);
		controls[\revtime].numberView.maxDecimals = 3 ;
		this.pbut(\revtime);

		order.add(\damping);
		controls[\damping] = EZSlider( w,         // parent
			slbounds,    // bounds
			"damping",  // label
			ControlSpec(0, 1, \lin, 0, 0),     // controlSpec
			{ |ez| synth.set(\damping, ez.value) } // action
		);
		controls[\damping].numberView.maxDecimals = 3 ;
		this.pbut(\damping);

		order.add(\inputbw);
		controls[\inputbw] = EZSlider( w,         // parent
			slbounds,    // bounds
			"inputbw",  // label
			ControlSpec(0, 1, \lin, 0, 0.5),     // controlSpec
			{ |ez| synth.set(\inputbw, ez.value) } // action
		);
		controls[\inputbw].numberView.maxDecimals = 3 ;
		this.pbut(\inputbw);

		order.add(\spread);
		controls[\spread] = EZSlider( w,         // parent
			slbounds,    // bounds
			"spread",  // label
			ControlSpec(0, 30, \lin, 0, 15),     // controlSpec
			{ |ez| synth.set(\spread, ez.value) } // action
		);
		//controls[\spread].numberView.maxDecimals = 3 ;
		this.pbut(\spread);

		order.add(\earlyreflevel);
		controls[\earlyreflevel] = EZSlider( w,         // parent
			slbounds,    // bounds
			"earlyreflevel",  // label
			ControlSpec(0, 1, \lin, 0, 0.7),     // controlSpec
			{ |ez| synth.set(\earlyreflevel, ez.value) } // action
		);
		controls[\earlyreflevel].numberView.maxDecimals = 3 ;
		this.pbut(\earlyreflevel);

		//earlyreflevel=0.7, taillevel=0.5, maxroomsize=300
		order.add(\taillevel);
		controls[\taillevel] = EZSlider( w,         // parent
			slbounds,    // bounds
			"taillevel",  // label
			ControlSpec(0, 1, \lin, 0, 0.5),     // controlSpec
			{ |ez| synth.set(\taillevel, ez.value) } // action
		);
		controls[\taillevel].numberView.maxDecimals = 3 ;
		this.pbut(\taillevel);

		order.add(\maxroomsize);
		controls[\maxroomsize] = EZSlider( w,         // parent
			slbounds,    // bounds
			"maxroomsize",  // label
			ControlSpec(0, 600, \lin, 0, 300),     // controlSpec
			{ |ez| synth.set(\maxroomsize, ez.value) } // action
		);
		//controls[\maxroomsize].numberView.maxDecimals = 3 ;
		this.pbut(\maxroomsize);

		controls[\xfade] = EZSlider( w,         // parent
			slbounds,    // bounds
			"dry/wet",  // label
			ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
			{ |ez| synth.set(\xfade, ez.value) } // action
		).valueAction_(0);
		this.pbut(\xfade);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}

}

PitchCorrection : EffectGUI {
	classvar <maxDegrees = 12; // size of the degrees array in the SynthDef. Shorter scales are padded
	var button;
	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	// the note of the scale that is closest to note (a midinote, with cents), in any octave.
	// Works with numbers and with UGens: it does not use if or Select.
	*nearestNote {|note, degrees|
		var octave = (note / 12).floor;
		var degree = note - (octave * 12); // 0 to 12, with cents
		var target = degrees[0], dist = (degree - target).abs;
		(degrees ++ (degrees + 12) ++ (degrees - 12)).do{|cand| // the closest note may be in the next or previous octave
			var d = (degree - cand).abs;
			var closer = (dist - d).sign.max(0); // 1 if cand is closer
			target = target + ((cand - target) * closer);
			dist = dist.min(d);
		};
		^(octave * 12) + target
	}

	// the text in the field as an array of maxDegrees numbers, or nil if it is not a list of numbers
	*parseDegrees {|string|
		var deg = string.asString.tr($[, $ ).tr($], $ ).tr($,, $ ).split($ ).reject(_.isEmpty);
		if (deg.isEmpty or: { deg.size > maxDegrees } or: { deg.every{|t| "^-?[0-9]+(\\.[0-9]+)?$".matchRegexp(t) }.not }, { ^nil });
		deg = deg.collect(_.asFloat);
		^deg ++ (deg[0] ! (maxDegrees - deg.size)) // repeating a degree does not change which one is the closest
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		// adapted from greyk47
		// @ https://www.reddit.com/r/supercollider/comments/c9wv9k/vocoders_and_autotune_devices_in_supercollider/
		synthdef = SynthDef(\correct, {|in=0, out=0, xfade=0|
			var degrees = \degrees.kr(PitchCorrection.parseDegrees(Scale.major.degrees.asString));
			var freq, has_freq, pitch_ratio;
			var bus_signal, in_signal;

			in_signal = In.ar(in, 2);
			#freq, has_freq = Pitch.kr(Mix(in_signal));
			pitch_ratio = PitchCorrection.nearestNote(freq.cpsmidi, degrees).midicps / freq;

			bus_signal = PitchShift.ar(in_signal,
				windowSize: 0.2,
				pitchRatio: pitch_ratio,
				pitchDispersion: 0.05,
				timeDispersion: 0.05
			);
			bus_signal = (bus_signal * xfade) + (in_signal * (1 - xfade));
			EffectGUI.busOut(in, out, bus_signal, in_signal);
		}).add;

		super.gui("Pitch Correction", Rect(310,0, 430, 75));

		controls[\xfade] = EZSlider( w,         // parent
			slbounds,    // bounds
			"dry/wet",  // label
			ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
			{ |ez| synth.set(\xfade, ez.value) } // action
		).valueAction_(1); // there was no slider and the SynthDef default (0) only let the dry signal through
		controls[\xfade].numberView.maxDecimals = 3 ;
		this.pbut(\xfade);

		controls[\auto].visible(false); //quick hack. it should be visible = true
		controls[\midi].visible(false);

		controls[\degrees] = TextField(w, 200@20)
		.string_(Scale.major.degrees.asString)
		.action_({|field|
			if (this.class.parseDegrees(field.value).isNil, {
				("PitchCorrection: the scale must be a list of up to" + maxDegrees + "numbers, like [0, 2, 4, 5, 7, 9, 11]").postln;
			}, {
				synth.set(\degrees, this.class.parseDegrees(field.value))
			})
		})
	}

	prUpdateSynth { // when turned ON, send also the scale in the text field
		super.prUpdateSynth;
		this.class.parseDegrees(controls[\degrees].value) !? {|deg| synth.set(\degrees, deg) };
	}
}



NoiseRepellentGUI : EffectGUI {
	var button;
	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		midisetup[\controls].addAll( [ [\reductionAmount, 0], [\noiseRescale, 1], [\whiteningFactor, 2], [\boost, 3] ] );
		midisetup[\buttons].addAll( [ [\learn, 43], [\smoothing, 44], [\trans, 42], [\invert, 41] ]); // control, MIDI effect channel

		//wraps https://github.com/JordanHendersonMusic/NoiseRepellent-supercollider
		synthdef = SynthDef(\noiserepellent, {|in=0, out=0, boost=1, learn=0, reductionAmount=40, smoothingFactor=0, noiseRescale=0.2,
			isTransientProtected=1, whiteningFactor=0, invert=0|
			var bus_signal, in_signal;
			in_signal = In.ar(in, 2);
			bus_signal = NoiseRepellent.ar(
				input: in_signal,
				learner: NRAverage(\isLearning.kr(0)), // off by default
				reductionAmount: reductionAmount,
				smoothingFactor: smoothingFactor,
				noiseRescale: noiseRescale,
				isTransientProtected: isTransientProtected,
				whiteningFactor: whiteningFactor,
				invert: invert
			);
			//bus_signal = (bus_signal * xfade) + (in_signal * (1 - xfade));
			EffectGUI.busOut(in, out, bus_signal*boost, in_signal);
		}).add;

		super.gui("Noise Repellent GUI", Rect(310,0, 310, 135));

		//controls[\auto].visible(false); //quick hack. it should be visible = true
		//controls[\midi].visible(false);

		controls[\learn] = Button(w, 72@20)
		.states_([
			["learn", Color.white, Color.black],
			["learn", Color.black, Color.red]
		])
		.action_({ arg bu;
			synth.set(\isLearning, bu.value)
		});

		controls[\smoothing] = Button(w, 72@20)
		.states_([
			["smoothing", Color.white, Color.black],
			["smoothing", Color.black, Color.red],
		])
		.action_({ arg bu;
			synth.set(\smoothingFactor, bu.value)
		});

		controls[\trans] = Button(w, 72@20)
		.states_([
			["transProtect", Color.white, Color.black],
			["transProtect", Color.black, Color.red],
		])
		.action_({ arg bu;
			synth.set(\isTransientProtected, bu.value)
		});

		controls[\invert] = Button(w, 72@20)
		.states_([
			["invert", Color.white, Color.black],
			["invert", Color.black, Color.red],
		])
		.action_({ arg bu;
			synth.set(\invert, bu.value)
		});

		order.add(\reductionAmount);
		controls[\reductionAmount] = EZSlider( w,         // parent
			slbounds,    // bounds
			"reduction",  // label
			ControlSpec(0, 40, \lin, 0.5, 40),     // controlSpec
			{ |ez| synth.set(\reductionAmount, ez.value) } // action
		).valueAction_(40);
		this.pbut(\reductionAmount);

		order.add(\noiseRescale);
		controls[\noiseRescale] = EZSlider( w,         // parent
			slbounds,    // bounds
			"rescale",  // label
			ControlSpec(-1, 1, \lin, 0.1, 0.2),     // controlSpec
			{ |ez| synth.set(\noiseRescale, ez.value) } // action
		).valueAction_(0.2);
		this.pbut(\noiseRescale);

		order.add(\whiteningFactor);
		controls[\whiteningFactor] = EZSlider( w,         // parent
			slbounds,    // bounds
			"whitening",  // label
			ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
			{ |ez| synth.set(\whiteningFactor, ez.value) } // action
		).valueAction_(0);
		this.pbut(\whiteningFactor);


		controls[\boost] = EZSlider( w,         // parent
			slbounds,    // bounds
			"boost",  // label
			ControlSpec(1, 10, \lin, 0.1, 1),     // controlSpec
			{ |ez| synth.set(\boost, ez.value) } // action
		).valueAction_(1);
		this.pbut(\boost);
	}
}



One2Many : EffectGUI {
	var button;
	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);
		//midisetup = [[\freq, 23]];

		synthdef = SynthDef(\one2many, {|in=0, out= #[1,0,0,0,0,0,0,0,0,0,0,0,0,0,0], amp=0|
			var signal = In.ar(in, 1) * amp; //amp mutes
			signal = Limiter.ar(signal);
			out.asArray.size.do{|i| Out.ar(i, signal * out[i])}; // route to active outs
		}).add;

		super.gui("One2Many", Rect(310,0, 310, 67));

		//controls[\out].postln;

		controls[\out].visible = false;
		controls[\out].destroy; // get rid of the out in this case

		15.do{|i|
			controls[\but++i] = Button(w, 18@20)
			.states_([
				[i.asString, Color.black, Color.red],
				[i.asString, Color.white, Color.black],
			])
			.action_({ arg bu;
				synth.set(\out, Array.fill(15, {|i| controls[\but++i].value.asBoolean.not.asInteger })) //not the best code I guess
			})
			.value_(1);
		};

		controls[\onoff] = Button(w, 300@20)
		.states_([
			["mute", Color.black, Color.red],
			["mute", Color.white, Color.black],
		])
		.action_({ arg bu;
			synth.set(\amp, bu.value) //mute
		});

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}

	go {|flag|
		{ controls[\onoff].valueAction_(flag) }.defer
	}

	audio {|argarr=#[]|
		Server.default.waitForBoot{
			try {
				synth.free;
				synthdef.load;
				Server.default.sync;
				Server.default.bind {
					synth = Synth.head(Server.default, synthdef.name, argarr);
				};
				Server.default.sync;
				("run"+synth.defName+"synth").postln;
			}{|er| ["error starting audio", er].postln};
		}
	}
}



M2stGUI : EffectGUI {
	var button;
	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);
		//midisetup = [[\freq, 23]];

		synthdef = SynthDef(\m2st, {|in=3, out=5, amp=1|
			Out.ar(out, (In.ar(in, 1)*amp)!2);
		}).add;

		super.gui("M2st", Rect(310,0, 310, 45));

		controls[\onoff] = Button(w, 300@20)
		.states_([
			["mute", Color.black, Color.red],
			["mute", Color.white, Color.black],
		])
		.action_({ arg bu;
			synth.set(\amp, bu.value)
		});

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}

	go {|flag|
		{ controls[\onoff].valueAction_(flag) }.defer
	}

	audio {|argarr=#[]|
		Server.default.waitForBoot{
			try{
				synth.free;
				synthdef.load;
				Server.default.sync;
				synth = Synth.head(Server.default, synthdef.name, argarr);
				Server.default.sync;
				("run"+synth.defName+"synth").postln;
			}{|er| ["error starting audio", er].postln};
		}
	}
}



Mirror : EffectGUI {
	var num = 5;
	var maxlen = 5; //secs
	var rate = -1;
	var thr = 0.05;
	var amp=1;
	//var del=0;
	var flash;
	var recbufs;
	var players;
	//var delay, delaybus=30;
	var listener, recorder, index=0, sttime=0;

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);
		//midisetup = [[\freq, 23]];

		recbufs = List.newClear(num);
		players = List.newClear(num);

		listener.free;
		recorder.free;

		listener = nil;
		recorder = nil;

		index=0;
		sttime=0;

		super.gui("Mirror", Rect(310,0, 330, 110));

		flash = Button(w, 18@18).states_([
			["", Color.black, Color.grey],
			["", Color.black, Color.red],
		]);

		controls[\thres] = EZSlider( w,         // parent
			slbounds,    // bounds
			"thres",  // label
			ControlSpec(0, 1, \lin, 0.01, 0.05),     // controlSpec
			{ |ez| thr = ez.value; listener.set(\silen_thres, ez.value) } // action
		);
		this.pbut(\thres);

		/*		controls[\del] = EZSlider( w,         // parent
		slbounds,    // bounds
		"del",  // label
		ControlSpec(0, 0.5, \lin, 0.01, 0.07),     // controlSpec
		{ |ez|
		delay.set(\delay, ez.value)
		} // action
		);
		this.pbut(\del);*/

		controls[\rate] = EZSlider( w,         // parent
			slbounds,    // bounds
			"rate",  // label
			ControlSpec(-1, 1, \lin, 0.01, -1),     // controlSpec
			{ |ez| rate = ez.value } // action
		);
		this.pbut(\rate);

		controls[\amp] = EZSlider( w,         // parent
			slbounds,    // bounds
			"gain",  // label
			ControlSpec(0, 5, \lin, 0.01, amp),     // controlSpec
			{ |ez| amp = ez.value } // action
		);
		this.pbut(\amp);

		// overwrite
		//controls[\in].postln;
		controls[\in].action = {|m|
			m.value.postln;
			in = m.value;
			try{listener.set(\in, in)};
			//try{delay.set(\in, in)}
		};
		//controls[\out].postln;
		controls[\out].action = {|m|
			m.value.postln;
			out = m.value;
			try{listener.set(\out, out)}
		};

		OSCdef(\mirrorsilenceOSCdef).clear;
		OSCdef(\mirrorsilenceOSCdef).free;

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}

	close {
		("freeing").postln;
		OSCdef(\mirrorsilenceOSCdef).free; // otherwise it keeps firing with freed buffers
		listener.free;
		recorder.free;

		recbufs.collect(_.free);
		players.collect(_.free);
		super.close; // frees synth, closes utils and removes this from ~ehu_effects
	}

	audio {
		Server.default.waitForBoot{

			listener.free;
			recorder.free;
			//delay.free;

			recbufs.collect(_.free);
			players.collect(_.free);

			recbufs = List.newClear(num);
			players = List.newClear(num);

			/*			SynthDef(\tempdelay, {|in=0, out=0, delay=0.07|
			Out.ar(out, DelayC.ar(In.ar(in, 2), delaytime:delay))
			}).load;*/

			SynthDef(\ehurecorder,{ arg in=0, bufnum=0, del=0.01;
				var signal = In.ar(in, 2);
				RecordBuf.ar(signal, bufnum, doneAction: Done.freeSelf, loop:0);
			}).add;

			SynthDef(\ehuplayermirror, {|bufnum, rate=1, st=0, out=0, amp=1|
				var len = BufFrames.kr(bufnum);
				Out.ar(out, PlayBuf.ar(2, bufnum, rate, startPos:st, loop:0, doneAction: Done.freeSelf) * amp)
			}).add;

			SynthDef(\sil_listener, { |in=0, gain=1, silen_thres=0.45, falltime=0.03, checkrate=60 |
				var signal, detected;
				signal = In.ar(in, 1)*gain;
				detected = DetectSilence.ar( signal, amp:silen_thres, time:falltime );
				SendReply.kr(Impulse.kr(checkrate), '/mirrorsilence', detected); // report
			}).add;

			recbufs.size.do{|i|
				recbufs[i] = Buffer.alloc(Server.default, Server.default.sampleRate * maxlen, 2 ); // st buffer
			};

			Server.default.sync;
			///////////////////////

			//delay = Synth(\tempdelay, [\in, in, \out, delaybus, \amp, amp]);
			Server.default.bind {
				listener = Synth.tail(Server.default, \sil_listener, [
					\in, in,
					\silen_thres, thr,// usually you just need to tweak this parameter
					\falltime, 0.25,
					\checkrate, 60,
				]);
			};

			// silence
			OSCdef(\mirrorsilenceOSCdef).clear;
			OSCdef(\mirrorsilenceOSCdef).free;
			OSCdef(\mirrorsilenceOSCdef, {|msg, time, addr, recvPort|
				if (msg[3]==0, {
					if (recorder.isNil, {
						sttime = SystemClock.seconds;
						{flash.value=1}.defer;
						recbufs[index].zero;
						recorder = Synth.tail(Server.default, \ehurecorder,
							[\in, in, \bufnum, recbufs[index].bufnum, \loop, 0]);
					})
				},{
					if (recorder.isNil.not, {
						var len = ((SystemClock.seconds - sttime) * recbufs[index].sampleRate).asInteger;
						if (rate>0, {len=0}); // start from start point
						players[index] = Synth.new(\ehuplayermirror, [\out, out, \bufnum, recbufs[index].bufnum,
							\st, len, \rate, rate, \amp, amp]);
						{flash.value=0}.defer;
						recorder.free;
						recorder = nil;
						index = index + 1;
						if (index >= recbufs.size, {index=0})
					})
				});
			}, '/mirrorsilence', Server.default.addr);
		}
	}
}



Shooter : EffectGUI {
	var thr = 0.6;
	var num=5;
	var amp=0.9;

	var flash;
	var players;
	var filepath;
	var files;
	var buffer; // this should be a list preloading all buffers
	var buffers;
	var index = 0;
	var rand=0;

	*new {|exepath, preset=\default, autopreset, filepath=""|
		^super.new.init(exepath, preset, autopreset, filepath);
	}

	init {|exepath, preset, autopreset, afilepath|
		super.init(exepath);

		filepath = afilepath;
		players = List.newClear(num);
		buffers = Dictionary.new;
		// preload all buffers here

		super.gui("Shooter", Rect(310,0, 330, 90));

		flash = Button(w, 18@18).states_([
			["", Color.black, Color.grey],
			["", Color.black, Color.red],
		]);

		controls[\thres] = EZSlider( w,         // parent
			slbounds,    // bounds
			"thres",  // label
			ControlSpec(0, 1, \lin, 0.01, thr),     // controlSpec
			{ |ez|
				thr = ez.value;
				try { synth.set(\thres, ez.value) };
			} // action
		);
		this.pbut(\thres);

		controls[\amp] = EZSlider( w,         // parent
			slbounds,    // bounds
			"gain",  // label
			ControlSpec(0, 20, \lin, 0.01, amp),     // controlSpec
			{ |ez|
				amp = ez.value;
				//try { synth.set(\gain, ez.value) }; // no need
			} // action
		);
		this.pbut(\amp);

		//Server.default.waitForBoot{
		if (PathName.new(filepath).isFolder, { // if a folder apply wildcards
			files = PathName.new(filepath).files.collect(_.fileName);
			/*PathName.new(filepath).files.do{|file, index|
			buffers.put(file.fileName.asSymbol, Buffer.read(Server.default, file));
			};*/
		});
		//};

		StaticText(w, 60@18).align_(\right).string_("file").resize_(7);
		controls[\file] = PopUpMenu(w, Rect(0, 10, 190, 18))
		.items_( files.asArray )
		.action_{|m|
			buffer = buffers[files[m.value].asSymbol]
		}.value_(0); // default to sound in

		// random button
		controls[\rand] = Button(w, 65@18)
		.states_([
			["rand", Color.black, Color.grey],
			["rand", Color.black, Color.red],
		])
		.action_({|but|
			rand=but.value;
			if (but.value==0, { controls[\file].valueAction_(controls[\file].value) }) // back to the selected file
		});

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}

	close {
		("freeing").postln;
		OSCdef(\shootonsetOSCdef).free;
		players.collect(_.free);
		buffers.collect(_.free);
		super.close; // frees synth, closes utils and removes this from ~ehu_effects
	}


	audio {
		Server.default.waitForBoot{
			synth.free;

			"audio shooter".postln;
			buffers.collect(_.free); // do not leak the ones loaded last time

			if (PathName.new(filepath).isFolder, { // if a folder apply wildcards
				PathName.new(filepath).files.do{|file, index|
					buffers.put(file.fileName.asSymbol, Buffer.read(Server.default, file.fullPath));
				};
			});

			players.collect(_.free);
			players = List.newClear(num);

			SynthDef(\onset_listener, { |in=0, gain=1, thres=0.6 |
				var signal, onset, level;
				signal = In.ar(in)*gain;
				level = WAmp.kr(signal);
				signal = FFT(LocalBuf(2048), signal, wintype:1); // threshold
				onset = Onsets.kr(signal, thres, \rcomplex, relaxtime: 2.1, floor: 0.1, mingap: 1,
					medianspan:11, whtype:1, rawodf:0);
				SendReply.kr(onset, '/onsetshooter', level);
			}).add;

			SynthDef(\ehuplayerbasic, {|bufnum, amp=1, rate=1, st=0, out=0|
				Out.ar(out, PlayBuf.ar(2, bufnum, rate, startPos:st, loop:0, doneAction: Done.freeSelf) * amp )
			}).add;

			Server.default.sync; //////////////////////////

			if (files.notNil, { { controls[\file].doAction }.defer }); // buffers are loaded now: select the one in the menu

			synth = Synth.tail(Server.default, \onset_listener, [\in, in, \thres, thr]);

			Server.default.sync; //////////////////////////

			OSCdef(\shootonsetOSCdef).clear;
			OSCdef(\shootonsetOSCdef).free;
			OSCdef(\shootonsetOSCdef, {|msg, time, addr, recvPort|
				{flash.value=1}.defer;
				{flash.value=0}.defer(0.1);
				//players.postln;
				if (rand==1, { buffer = buffers.choose });

				if (buffer.notNil, {
					//try { players[index].free };
					Server.default.bind {
						players.put(index, Synth(\ehuplayerbasic, [\out, out, \bufnum, buffer.bufnum,
							\rate, 1, \amp, amp * msg[3]]));
					};
					index = index + 1;
					if (index >= players.size, {index=0})
				});
			}, '/onsetshooter', Server.default.addr);
		}
	}
}








BuffersGUI : EffectGUI {
	var thr = 0.6;
	var num=5;
	var amp=0.9;

	var flash;
	var players;
	var filepath;
	var files;
	var buffer; // this should be a list preloading all buffers
	var buffers;
	var index = 0;
	var rand=0;
	var time=10, task, timerand=0;

	*new {|exepath, preset=\default, autopreset, filepath=""|
		^super.new.init(exepath, preset, autopreset, filepath);
	}

	init {|exepath, preset, autopreset, afilepath|
		super.init(exepath);

		filepath = afilepath;
		players = List.newClear(num);
		buffers = Dictionary.new;
		// preload all buffers here

		super.gui("Buffers", Rect(310,0, 330, 120));

		//Server.default.waitForBoot{
		if (PathName.new(filepath).isFolder, { // if a folder apply wildcards
			files = PathName.new(filepath).files.collect(_.fileName);
			/*PathName.new(filepath).files.do{|file, index|
			buffers.put(file.fileName.asSymbol, Buffer.read(Server.default, file));
			};*/
		});
		//};

		StaticText(w, 60@18).align_(\right).string_("file").resize_(7);
		controls[\file] = PopUpMenu(w, Rect(0, 10, 190, 18))
		.items_( files.asArray )
		.action_{|m|
			buffer = buffers[files[m.value].asSymbol]
		}.value_(0); // default to sound in

		// random button
		controls[\rand] = Button(w, 32@18)
		.states_([
			["rnd", Color.black, Color.grey],
			["rnd", Color.black, Color.red],
		])
		.action_({|but|
			rand=but.value;
			if (but.value==0, { controls[\file].valueAction_(controls[\file].value) }) // back to the selected file
		});


		controls[\play] = Button(w, 32@18)
		.states_([
			["play", Color.black, Color.grey],
		])
		.action_({|but|
			if (rand==1, { buffer = buffers.choose });

			if (buffer.notNil, {
				//try { players[index].free };
				Server.default.bind {
					players.add( Synth(\ehuplayerbasic, [\out, out, \bufnum, buffer.bufnum,
						\rate, 1, \amp, amp ]) );
				};
				/*players.put(index, Synth(\ehuplayerbasic, [\out, out, \bufnum, buffer.bufnum,
				\rate, 1, \amp, amp ]));
				index = index + 1;
				if (index >= players.size, {index=0})*/
			});
			//rand=but.value;
			///if (but.value==1, controls[\file].valueAction_(controls[\file].value)) // back
		});

		w.view.decorator.nextLine;




		controls[\amp] = EZSlider( w,         // parent
			slbounds,    // bounds
			"amp",  // label
			ControlSpec(0, 2, \lin, 0.01, amp),     // controlSpec
			{ |ez|
				amp = ez.value;
				try {
					players.collect(_.set(\amp, ez.value)) }
				//synth.set(\amp, ez.value) }; // no need?
			} // action
		);
		this.pbut(\amp);




		w.view.decorator.nextLine;

		controls[\time] = EZSlider( w,         // parent
			slbounds,    // bounds
			"time",  // label
			ControlSpec(0, 120, \lin, 1, time),     // controlSpec
			{ |ez|
				time = ez.value;
			} // action
		);
		this.pbut(\time);

		controls[\timerand] = Button(w, 65@18)
		.states_([
			["rand", Color.black, Color.grey],
			["rand", Color.black, Color.red],
		])
		.action_({|but|
			timerand=but.value;
			//if (but.value==1, controls[\file].valueAction_(controls[\file].value)) // back
		});
		//this.pbut(\timerand); // need this?


		controls[\task] = Button(w, 65@18)
		.states_([
			["task", Color.black, Color.grey],
			["task", Color.black, Color.red],
		])
		.action_({|but|
			task.stop;

			if (but.value==1, {
				task = Task({
					inf.do{
						if (rand==1, { buffer = buffers.choose });

						if (buffer.notNil, {
							//try { players[index].free };
							Server.default.bind {
								players.add(Synth(\ehuplayerbasic, [\out, out, \bufnum, buffer.bufnum,
									\rate, 1, \amp, amp ]));
							};
							/*							players.put(index, Synth(\ehuplayerbasic, [\out, out, \bufnum, buffer.bufnum,
							\rate, 1, \amp, amp ]));
							index = index + 1;
							if (index >= players.size, {index=0})*/
						});
						// never wait 0 secs: that would hang the clock
						if (timerand.asBoolean, {
							rrand(0.0, time.asFloat).max(0.05).wait
						}, {
							time.max(0.05).wait
						});
					}
				}).start
			})

		});


		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}

	close {
		("freeing").postln;
		task.stop;
		players.collect(_.free);
		buffers.collect(_.free);
		super.close; // frees synth, closes utils and removes this from ~ehu_effects
	}

	audio {
		Server.default.waitForBoot{
			synth.free;
			buffers.collect(_.free); // do not leak the ones loaded last time

			if (PathName.new(filepath).isFolder, { // if a folder apply wildcards
				PathName.new(filepath).files.do{|file, index|
					buffers.put(file.fileName.asSymbol, Buffer.read(Server.default, file.fullPath));
				};
			});

			players.collect(_.free);
			players = List.newClear(num);

			SynthDef(\ehuplayerbasic, {|bufnum, amp=1, rate=1, st=0, out=0|
				Out.ar(out, PlayBuf.ar(2, bufnum, rate, startPos:st, loop:0, doneAction: Done.freeSelf) * amp )
			}).add;

			Server.default.sync; //////////////////////////

			if (files.notNil, { { controls[\file].doAction }.defer }); // buffers are loaded now: select the one in the menu
		}
	}
}




JPverbGUI : EffectGUI {

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		//midisetup = [[\freq, 23]];

		synthdef = SynthDef(\jpverb, {|in=0, out=0, xfade=1,
			t60=1.0, damp=0.0, size=1.0, earlyDiff=0.707, modDepth=0.1,
			modFreq=2.0, low=1.0, mid=1.0, high=1.0, lowcut=500.0, highcut=2000.0|
			var bus_signal, in_signal;
			in_signal = In.ar(in, 2); // stereo input
			bus_signal = JPverb.ar(
				in_signal, t60, damp, size, earlyDiff, modDepth, modFreq, low, mid, high, lowcut, highcut
			);

			bus_signal = (bus_signal * xfade) + (in_signal * (1 - xfade));
			EffectGUI.busOut(in, out, bus_signal, in_signal);
		}).add;

		super.gui("JPverb", Rect(310,0, 430, 300));

		w.view.decorator.nextLine;

		////////////////////////
		order.add(\t60);
		controls[\t60] = EZSlider( w,         // parent
			slbounds,    // bounds
			"t60",  // label
			ControlSpec(0.1, 60, \lin, 0.1, 5),     // controlSpec
			{ |ez| synth.set(\t60, ez.value) } // action
		);
		//controls[\room].numberView.maxDecimals = 3 ;
		this.pbut(\t60);

		order.add(\damp);
		controls[\damp] = EZSlider( w,         // parent
			slbounds,    // bounds
			"damp",  // label
			ControlSpec(0, 1, \lin, 0, 1),     // controlSpec
			{ |ez| synth.set(\damp, ez.value) } // action
		);
		//controls[\damp].numberView.maxDecimals = 3 ;
		this.pbut(\damp);

		order.add(\size);
		controls[\size] = EZSlider( w,         // parent
			slbounds,    // bounds
			"size",  // label
			ControlSpec(0.5, 5, \lin, 0.01, 2),     // controlSpec
			{ |ez| synth.set(\size, ez.value) } // action
		);
		//controls[\size].numberView.maxDecimals = 3 ;
		this.pbut(\size);

		order.add(\earlyDiff);
		controls[\earlyDiff] = EZSlider( w,         // parent
			slbounds,    // bounds
			\earlyDiff,  // label
			ControlSpec(0, 1, \lin, 0, 0.5),     // controlSpec
			{ |ez| synth.set(\earlyDiff, ez.value) } // action
		);
		controls[\earlyDiff].numberView.maxDecimals = 3 ;
		this.pbut(\earlyDiff);

		order.add(\modDepth);
		controls[\modDepth] = EZSlider( w,         // parent
			slbounds,    // bounds
			\modDepth,  // label
			ControlSpec(0, 1, \lin, 0, 1),     // controlSpec
			{ |ez| synth.set(\modDepth, ez.value) } // action
		);
		//controls[\spread].numberView.maxDecimals = 3 ;
		this.pbut(\modDepth);

		order.add(\modFreq);
		controls[\modFreq] = EZSlider( w,         // parent
			slbounds,    // bounds
			\modFreq,  // label
			ControlSpec(0, 1, \lin, 0, 0.5),     // controlSpec
			{ |ez| synth.set(\modFreq, ez.value) } // action
		);
		//controls[\modFreq].numberView.maxDecimals = 3 ;
		this.pbut(\modFreq);

		//earlyreflevel=0.7, taillevel=0.5, maxroomsize=300
		order.add(\low);
		controls[\low] = EZSlider( w,         // parent
			slbounds,    // bounds
			\low,  // label
			ControlSpec(0, 1, \lin, 0, 0.5),     // controlSpec
			{ |ez| synth.set(\low, ez.value) } // action
		);
		//controls[\low].numberView.maxDecimals = 3 ;
		this.pbut(\low);

		order.add(\mid);
		controls[\mid] = EZSlider( w,         // parent
			slbounds,    // bounds
			\mid,  // label
			ControlSpec(0, 1, \lin, 0, 0.5),     // controlSpec
			{ |ez| synth.set(\mid, ez.value) } // action
		);
		//controls[\mid].numberView.maxDecimals = 3 ;
		this.pbut(\mid);

		order.add(\high);
		controls[\high] = EZSlider( w,         // parent
			slbounds,    // bounds
			\high,  // label
			ControlSpec(0, 1, \lin, 0, 0.5),     // controlSpec
			{ |ez| synth.set(\high, ez.value) } // action
		);
		//controls[\high].numberView.maxDecimals = 3 ;
		this.pbut(\high);

		order.add(\lowcut);
		controls[\lowcut] = EZSlider( w,         // parent
			slbounds,    // bounds
			\lowcut,  // label
			ControlSpec(20, 20000, \exp, 0, 500),     // controlSpec
			{ |ez| synth.set(\lowcut, ez.value) } // action
		);
		//controls[\lowcut].numberView.maxDecimals = 3 ;
		this.pbut(\lowcut);

		order.add(\highcut);
		controls[\highcut] = EZSlider( w,         // parent
			slbounds,    // bounds
			\highcut,  // label
			ControlSpec(20, 20000, \exp, 0, 2000),     // controlSpec
			{ |ez| synth.set(\highcut, ez.value) } // action
		);
		//controls[\highcut].numberView.maxDecimals = 3 ;
		this.pbut(\highcut);

		controls[\xfade] = EZSlider( w,         // parent
			slbounds,    // bounds
			"dry/wet",  // label
			ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
			{ |ez| synth.set(\xfade, ez.value) } // action
		).valueAction_(0);
		this.pbut(\xfade);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}

}



DetectorGUI : EffectGUI {
	var button;
	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);
		//midisetup = [[\freq, 23]];

		synthdef = SynthDef(\ampfollow, {|in=3, out=25, mute=0|
			var amp = Amplitude.ar(In.ar(in, 1));
			Out.ar(out, amp * (1 - mute).lag(0.02));
		}).add;

		super.gui("Amp follower", Rect(310,0, 310, 45));

		controls[\onoff] = Button(w, 300@20)
		.states_([
			["mute", Color.black, Color.red],
			["muted", Color.white, Color.black],
		])
		.action_({ arg bu;
			synth.set(\mute, bu.value) // it used to set \ampfollow, which the SynthDef does not have
		});

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}

	prUpdateSynth { // when turned ON, send also the mute button
		super.prUpdateSynth;
		synth.set(\mute, controls[\onoff].value);
	}

	go {|flag|
		{ controls[\onoff].valueAction_(flag) }.defer
	}

	/*	audio {|argarr=#[]|
	Server.default.waitForBoot{
	synth.free;
	synthdef.load;
	Server.default.sync;
	synth = Synth.head(Server.default, synthdef.name, argarr);
	Server.default.sync;
	("run"+synth.defName+"synth").postln;
	}
	}*/
}




FollowerSynth : EffectGUI {
	var button;
	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		//synth adapted from \organReed by Nathan Ho aka Snappizz"
		synthdef = SynthDef(\pitchfollower, {
			arg
			//Standard Values
			in=2, out = 0, pan = 0, freq = 440, amp = 0.3, gate = 1, att = 0.3, rel = 0.3,
			//Depth and Rate Controls (pwmDepth and amDepth range from 0 to 1)
			ranDepth = 0.04, pwmRate = 0.06, pwmDepth = 0.1, amDepth = 0.05, amRate=5,
			//Other Controls
			nyquist = 18000, fHarmonic = 0.82, fFreq = 2442, rq = 0.3, hiFreq = 1200, hirs = 1, hidb = 1;
			var snd, env, hasf, insignal;

			var freqX=440, signal;
			insignal = In.ar(in, 1);
			#freqX, hasf = Pitch.kr(insignal);
			freqX = freqX.clip(20, 500);

			// The same envelope controls both the resonant freq and the amplitude
			env = Env.asr(
				attackTime: att,
				sustainLevel: amp,
				releaseTime: rel).ar(gate: gate, doneAction: 2);
			// pulse with modulating width
			snd = Pulse.ar(
				freq: TRand.ar(lo: 2.pow(-1 * ranDepth), hi: 2.pow(ranDepth), trig: gate) * freqX,
				width: LFNoise1.kr(freq: pwmRate, mul: pwmDepth).range(0, 1),
				mul: 0.0625);  //Incereasing this lessens the impact of the BPF
			// add a little "grit" to the reed
			//original used
			//snd = Disintegrator.ar(snd, 0.5, 0.7);
			snd = Latch.ar(snd, Impulse.ar(nyquist * 2));
			// a little ebb and flow in volume
			snd = snd * LFNoise2.kr(freq: amRate).range((1 - amDepth), 1);
			//Filtering (BHiShelf intensifies the buzzing)
			snd = snd + BPF.ar(in: snd, freq: env.linexp(0, amp, fFreq * fHarmonic, fFreq), rq: rq);
			snd = BHiShelf.ar(in: snd, freq: hiFreq, rs: hirs, db: hidb);
			//Output
			snd = Mix.ar(snd * env *1.1 * amp);
			Out.ar(out, Pan2.ar(snd, pan));

		}).add;

		super.gui("FollowerSynth", Rect(310,0, 310, 155));

		//controls[\auto].visible(false); //quick hack. it should be visible = true
		//controls[\midi].visible(false);

		order.add(\ranDepth);
		controls[\ranDepth] = EZSlider( w,         // parent
			slbounds,    // bounds
			\ranDepth,  // label
			ControlSpec(0, 1, \lin, 0.001, 1),     // controlSpec
			{ |ez| synth.set(\ranDepth, ez.value) } // action
		);
		//controls[\lowcut].numberView.maxDecimals = 3 ;
		this.pbut(\ranDepth);

		order.add(\pwmRate);
		controls[\pwmRate] = EZSlider( w,         // parent
			slbounds,    // bounds
			\pwmRate,  // label
			ControlSpec(0, 1, \lin, 0.001, 1),     // controlSpec
			{ |ez| synth.set(\pwmRate, ez.value) } // action
		);
		//controls[\lowcut].numberView.maxDecimals = 3 ;
		this.pbut(\pwmRate);

		order.add(\pwmDepth);
		controls[\pwmDepth] = EZSlider( w,         // parent
			slbounds,    // bounds
			\pwmDepth,  // label
			ControlSpec(0, 1, \lin, 0.001, 1),     // controlSpec
			{ |ez| synth.set(\pwmDepth, ez.value) } // action
		);
		//controls[\lowcut].numberView.maxDecimals = 3 ;
		this.pbut(\pwmDepth);

		order.add(\amDepth);
		controls[\amDepth] = EZSlider( w,         // parent
			slbounds,    // bounds
			\amDepth,  // label
			ControlSpec(0, 1, \lin, 0.001, 1),     // controlSpec
			{ |ez| synth.set(\amDepth, ez.value) } // action
		);
		//controls[\lowcut].numberView.maxDecimals = 3 ;
		this.pbut(\amDepth);

		order.add(\amRate);
		controls[\amRate] = EZSlider( w,         // parent
			slbounds,    // bounds
			\amRate,  // label
			ControlSpec(0, 100, \lin, 0.001, 5),     // controlSpec
			{ |ez| synth.set(\amRate, ez.value) } // action
		);
		//controls[\lowcut].numberView.maxDecimals = 3 ;
		this.pbut(\amRate);


		order.add(\amp);
		controls[\amp] = EZSlider( w,         // parent
			slbounds,    // bounds
			\amp,  // label
			ControlSpec(0.01, 1, \lin, 0.001, 1),     // controlSpec
			{ |ez| synth.set(\amp, ez.value) } // action
		);
		//controls[\lowcut].numberView.maxDecimals = 3 ;
		this.pbut(\amp);


	}
}





////////////////////////////////////////////////
// TO BE DONE
////////////////////////////////////////////////
EQGUI : EffectGUI {

	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		synthdef = SynthDef(\simpleeq, {|in=0, out=0, hia=1, mia=1, loa=1, xfade= 0|
			var bus_signal, in_signal;
			in_signal= In.ar(in, 2) ;
			// low shelf, mid peak and high shelf one after the other. A level of 1 is 0 dB, so with every level
			// at 1 the signal does not change, and 0 is -40 dB.
			// The 3 filters used to overwrite each other and only the last one (LPF 70Hz) was heard
			bus_signal = BLowShelf.ar(in_signal, 200, 1, loa.max(0.01).ampdb);
			bus_signal = BPeakEQ.ar(bus_signal, 1000, 1, mia.max(0.01).ampdb);
			bus_signal = BHiShelf.ar(bus_signal, 3000, 1, hia.max(0.01).ampdb);

			bus_signal = (bus_signal * xfade) + (in_signal * (1 - xfade));
			EffectGUI.busOut(in, out, bus_signal, in_signal);
		});

		super.gui("Simpleeq", Rect(310,320, 430, 140)); // init super gui w

		w.view.decorator.nextLine;

		controls[\hilevel] = EZSlider( w,         // parent
			slbounds,    // bounds
			"hi",  // label
			ControlSpec(0, 2, \lin, 0.001, 1),     // controlSpec
			{ |ez| synth.set(\hia, ez.value) } // action
		);
		this.pbut(\hilevel);
		controls[\midlevel] = EZSlider( w,         // parent
			slbounds,    // bounds
			"mid",  // label
			ControlSpec(0, 2, \lin, 0.001, 1),     // controlSpec
			{ |ez| synth.set(\mia, ez.value) } // action
		);
		this.pbut(\midlevel);
		controls[\lowlevel] = EZSlider( w,         // parent
			slbounds,    // bounds
			"low",  // label
			ControlSpec(0, 2, \lin, 0.001, 1),     // controlSpec
			{ |ez| synth.set(\loa, ez.value) } // action
		);
		this.pbut(\lowlevel);

		controls[\xfade] = EZSlider( w,         // parent
			slbounds,    // bounds
			"dry/wet",  // label
			ControlSpec(0, 1, \lin, 0.01, 0),     // controlSpec
			{ |ez| synth.set(\xfade, ez.value) } // action
		).valueAction_(0);
		this.pbut(\xfade);

		if (preset.isNil.not, { // not loading a preset file by default
			super.preset( w.name, preset ); // try to read and apply the default preset
		});

		if (autopreset.isNil.not, {
			{ this.auto(autopreset) }.defer(1) // not in a hurry
		});
	}
}

