/*
Regression tests for ehu. Run them with tests/run_tests.sh (headless) or open this file in the IDE and evaluate it.
Each test checks a bug that has been fixed. The audio tests boot the default server; Feedback1 is
started with vol 0 so it should not make noise.
*/
(
var pass = 0, fail = 0, s = Server.default;
var check = {|name, cond|
	if (cond == true, {
		pass = pass + 1; ("PASS " ++ name).postln
	}, {
		fail = fail + 1; ("FAIL " ++ name ++ "  (got: " ++ cond ++ ")").postln
	})
};
var noError = {|name, func| // the function must run without throwing
	var ok = try { func.value; true } {|e| e.errorString };
	check.(name, ok);
};
// returns the defNames of the synths in the default group, in node order
var synthsInOrder = {
	var c = Condition.new, names = List.new;
	OSCFunc({|msg|
		var i = 4; // [ /g_queryTree.reply, flag, nodeID, numChildren, ...children ]
		while { i < msg.size } {
			if (msg[i+1] == -1, { names.add(msg[i+2]); i = i + 3 }, { i = i + 2 });
		};
		c.unhang
	}, '/g_queryTree.reply').oneShot;
	s.sendMsg("/g_queryTree", 1, 0);
	c.hang;
	names
};
var getArg = {|synth, name|
	var c = Condition.new, val;
	synth.get(name, {|v| val = v; c.unhang });
	c.hang;
	val
};
var closeAll = { Window.allWindows.copy.do(_.close); 0.3.wait };

Routine {
	var a, b, c, f, g, n, p, q, x, before, names;

	"\n======== GUI tests (no server) ========".postln;

	// AutoGUI.reset used to call controlSpec on the play buttons
	a = TremoloGUI.new(preset:nil);
	x = AutoGUI.new(a, nil, nil);
	noError.("AutoGUI.reset does not crash", { x.reset });
	// random ranges: max was min + rrand(min, top), so it went over the top and got clipped there most of the time
	check.("AutoGUI random ranges: max is not stuck at the top", 200.collect{
		var r;
		x.randsliders;
		r = x.controls.values.detect(_.isKindOf(EZRanger));
		r.value[1] >= r.controlSpec.clipHi
	}.count(_ == true) < 20);
	x.close;
	check.("AutoGUI removes itself from ~ehuws when closed", ~ehuws.includes(x).not);
	closeAll.();

	// ChordGUI showed C instead of B in the 5th string
	c = ChordGUI.new(nil, nil, [40,45,50,55,59,64]);
	check.("ChordGUI shows standard tuning as E A D G B E",
		6.collect{|i| c.controls[(i+1).asString++"_note"].item.asString } == ["E","A","D","G","B","E"]);
	check.("ChordGUI.notes gives back the chord it was given", c.notes == [40,45,50,55,59,64]);
	closeAll.();

	// GNeck did not open with stock SC (asSortedArgsArray) and labelled the B string as C
	noError.("GNeck opens", { g = GNeckGUI.new(nil, nil) });
	check.("GNeck: B string, fret 1 is C", g.instVarAt(\buttons)[4][0].states[0][0].asString == "C");
	g.controls[\chord].valueAction = g.controls[\chord].items.collect(_.key).indexOf(\EM);
	check.("GNeck: choosing EM gives the EM chord", g.chord == (GuitarChords.chords[\EM] + 40));
	closeAll.();

	// Feedback1.gneck / .ch passed the arguments in the wrong order
	f = Feedback1.new(preset:nil);
	noError.("Feedback1.ch opens a ChordGUI connected to the feedback unit", { f.ch(nil) });
	check.("ChordGUI.main is the feedback unit", f.instVarAt(\utils).last.instVarAt(\main) === f);
	noError.("Feedback1.gneck opens a GNeck connected to the feedback unit", { f.gneck(nil) });
	check.("GNeck.main is the feedback unit", f.instVarAt(\utils).last.instVarAt(\main) === f);
	check.("Feedback1 reverb has 5 allpasses per channel (revtimes.do ran once)",
		f.instVarAt(\synthdef).children.count(_.isKindOf(AllpassN)) == (5 * 2));
	f.controls[\deltime].valueAction = 0;
	check.("Feedback1 deltime cannot go below 10 (1/0 and max delay)", f.controls[\deltime].value >= 10);
	f.controls[\notch].valueAction = 1; // synth is not running
	check.("Feedback1 notch with the unit OFF does nothing", f.controls[\notch].value == 0);

	// the 'p' buttons called ParamWinGUI, which does not exist
	before = Window.allWindows.size;
	a = NormalizerGUI.new(preset:nil);
	before = Window.allWindows.size;
	noError.("'p' button opens the parameter window", {
		a.w.view.children.detect{|v| v.isKindOf(Button) and: { v.states[0][0] == "p" } }.doAction
	});
	check.("'p' button opened a window", Window.allWindows.size == (before + 1));
	closeAll.();

	// every slider must control an argument that exists in its SynthDef, and MIDI must point to existing controls
	(EffectGUI.allSubclasses.reject{|cl| cl.name.asString.contains("OLD") }).do{|cl|
		var e, probe, defnames, wrong, midiwrong;
		e = try { cl.new(preset:nil) } { nil }; // effects that need plugins that are not installed do not open
		0.1.wait;
		if (e.isNil or: { e.controls.isNil }, {
			("SKIP " ++ cl ++ " (does not open here: missing plugin?)").postln
		}, {
			midiwrong = (e.instVarAt(\midisetup)[\controls] ++ e.instVarAt(\midisetup)[\buttons])
			.collect(_[0]).reject{|k| e.controls[k].notNil };
			check.(cl.name ++ ": MIDI points to existing controls", midiwrong.isEmpty or: { midiwrong });
			defnames = (e.instVarAt(\synthdef).allControlNames ? []).collect(_.name).asSet;
			if (e.instVarAt(\synthdef).name.asSymbol != \default, { // some effects define their SynthDef when turned on
				probe = EhuTestSetProbe.new;
				e.instVarPut(\synth, probe);
				e.controls.do{|w| if (w.isKindOf(EZSlider), { try { w.doAction } }) };
				e.instVarPut(\synth, nil);
				wrong = probe.names.reject{|n| defnames.includes(n) };
				check.(cl.name ++ ": sliders control arguments of the SynthDef", wrong.isEmpty or: { wrong.asArray });
			});
		});
		closeAll.();
	};

	// MIDI: each effect used MIDIdef(<control name>) and never freed it, and two windows could move with the same CC
	a = FreqShiftGUI.new(preset:nil); b = PitchShiftGUI.new(preset:nil); // both use CC 23
	a.controls[\freq].value = a.controls[\freq].controlSpec.map(0.5);
	b.controls[\pitchRatio].value = b.controls[\pitchRatio].controlSpec.map(0.5);
	a.midi(nil); b.midi(nil);
	MIDIIn.doControlAction(1, 0, 23, 127); 0.2.wait; // the actions are deferred
	check.("MIDI: a CC moves only the last window that asked for it",
		(b.controls[\pitchRatio].value == b.controls[\pitchRatio].controlSpec.clipHi)
		and: { a.controls[\freq].value == a.controls[\freq].controlSpec.map(0.5) });
	a.midi(nil);
	MIDIIn.doControlAction(1, 0, 23, 0); 0.2.wait;
	check.("MIDI: pressing midi again takes the CC back",
		(a.controls[\freq].value == a.controls[\freq].controlSpec.clipLo)
		and: { b.controls[\pitchRatio].value == b.controls[\pitchRatio].controlSpec.clipHi });
	b.midi(nil);
	a.close; 0.2.wait;
	check.("MIDI: closing a window frees its MIDIdefs", EhuMIDI.defs.any{|d| d[0] === a }.not);
	MIDIIn.doControlAction(1, 0, 23, 0); 0.2.wait;
	check.("MIDI: closing a window does not free the MIDI of other windows",
		b.controls[\pitchRatio].value == b.controls[\pitchRatio].controlSpec.clipLo);
	b.close; 0.2.wait;
	check.("MIDI: no MIDIdefs left after closing every window", EhuMIDI.defs.isEmpty);
	closeAll.();

	// PitchCorrection spread the 12 notes proportionally over the scale instead of going to the closest note of the scale
	x = Scale.minor.degrees; // A minor if 0 is A: [0, 2, 3, 5, 7, 8, 10]
	check.("PitchCorrection: a note of the scale does not change",
		(57..69).select{|n| x.includes(n % 12) }.every{|n| PitchCorrection.nearestNote(n, x) == n });
	check.("PitchCorrection: a note goes to the closest note of the scale",
		[[1, 0], [1.6, 2], [4, 3], [6.4, 7], [9.4, 10], [11, 10], [11.6, 12], [-0.4, 0], [60.3, 60]]
		.every{|pair| (PitchCorrection.nearestNote(pair[0], x) - pair[1]).abs < 1e-9 }
		or: { [1, 1.6, 4, 6.4, 9.4, 11, 11.6, -0.4, 60.3].collect{|n| PitchCorrection.nearestNote(n, x) } });
	check.("PitchCorrection: scales with fewer than 7 notes work",
		PitchCorrection.nearestNote(66, [0, 2, 4, 7, 9]) == 67 and: { PitchCorrection.nearestNote(70.6, [0, 2, 4, 7, 9]) == 72 });
	check.("PitchCorrection: the scale is padded to 12 numbers",
		PitchCorrection.parseDegrees("[0, 2, 4, 7, 9]") == [0, 2, 4, 7, 9, 0, 0, 0, 0, 0, 0, 0]);
	check.("PitchCorrection: text that is not a scale is refused",
		["hello", "[]", "[0, \\a]", (0..12).asString].every{|t| PitchCorrection.parseDegrees(t).isNil });

	// presets used to store the midi/auto SimpleButton objects
	a = TremoloGUI.new(PathName.tmp, nil);
	File.mkdir(PathName.tmp +/+ "presets");
	a.save("ehutest");
	x = Object.readArchive(PathName.tmp +/+ "presets" +/+ "tremolo_ehutest.preset");
	File.delete(PathName.tmp +/+ "presets" +/+ "tremolo_ehutest.preset");
	check.("presets do not store the midi/auto buttons", x.values.any(_.isKindOf(SimpleButton)).not);
	closeAll.();

	"\n======== audio tests ========".postln;
	s.boot;
	x = 0;
	while { s.serverRunning.not and: { x < 200 } } { 0.1.wait; x = x + 1 }; // give up after 20 secs
	if (s.serverRunning, { s.sync });
	if (s.serverRunning.not, {
		"Server did not boot: skipping audio tests".postln;
	}, {
		~ehu_effects = List.new;

		// turning ON used to start the synth with the SynthDef defaults, not with the GUI values
		a = TremoloGUI.new(preset:nil);
		a.controls[\in].valueAction = 5;
		a.controls[\tremolo].valueAction = 7;
		a.controls[\on].valueAction = 1;
		1.wait;
		check.("ON sends the GUI 'in' to the synth", getArg.(a.synth, \in) == 5);
		check.("ON sends the GUI slider values to the synth", getArg.(a.synth, \freq) == 7);
		a.close; 0.3.wait;

		// '>' used to send the effect to the end of the chain
		~ehu_effects = List.new;
		a = FreqShiftGUI.new(preset:nil); b = DelayGUI.new(preset:nil); c = PitchShiftGUI.new(preset:nil);
		[a, b, c].do{|e| e.controls[\on].valueAction = 1; 0.5.wait };
		1.wait;
		a.controls[\down].valueAction = 1; 0.5.wait;
		check.("'>' moves the effect one step down", ~ehu_effects.collect(_.class).asArray == [DelayGUI, FreqShiftGUI, PitchShiftGUI]);
		check.("'>' moves the synth one step down in the server", synthsInOrder.().asArray.select{|n| [\delay, \fshift, \pshift].includes(n) } == [\delay, \fshift, \pshift]);
		c.controls[\up].valueAction = 1; 0.5.wait;
		check.("'<' moves the effect one step up", ~ehu_effects.collect(_.class).asArray == [DelayGUI, PitchShiftGUI, FreqShiftGUI]);
		check.("'<' moves the synth one step up in the server", synthsInOrder.().asArray.select{|n| [\delay, \fshift, \pshift].includes(n) } == [\delay, \pshift, \fshift]);
		[a, b, c].do(_.close); 0.5.wait;

		// AutoNotch called Server.sync inside a defer (error) and created a synth nobody could turn off
		noError.("AutoNotchGUI opens", { n = AutoNotchGUI.new(preset:nil) });
		1.5.wait;
		check.("AutoNotch: no synth until ON", synthsInOrder.().includes(\autonotch).not);
		n.controls[\on].valueAction = 1; 1.5.wait;
		check.("AutoNotch: one synth after ON", synthsInOrder.().count(_ == \autonotch) == 1);
		n.controls[\on].valueAction = 0; 0.5.wait;
		check.("AutoNotch: no synth after OFF", synthsInOrder.().includes(\autonotch).not);
		n.close; 0.3.wait;

		// effects used Out.ar, so when in == out the dry signal was added to the bus that already had it:
		// with dry/wet at 0 the effect doubled the volume instead of doing nothing
		x = Bus.control(s, 2);
		(EffectGUI.allSubclasses.reject{|cl| cl.name.asString.contains("OLD") }).do{|cl|
			var e, src, src2, probe, readBus = {|bus|
				var c = Condition.new, val;
				probe = Synth.tail(s, \ehutestprobe, [\in, bus, \out, x]);
				0.5.wait;
				x.get{|...v| val = v.flat; c.unhang };
				c.hang;
				probe.free;
				val
			};
			e = try { cl.new(preset:nil) } { nil };
			if (e.notNil and: { e.controls.notNil and: { e.controls[\xfade].notNil } }, {
				SynthDef(\ehutestdc, {|out, val| Out.ar(out, DC.ar(val ! 2)) }).add;
				SynthDef(\ehutestprobe, {|in, out| Out.kr(out, A2K.kr(In.ar(in, 2))) }).add;
		s.sync;
				~ehu_effects = List.new;
				src = Synth.head(s, \ehutestdc, [\out, 10, \val, 0.5]);
				e.controls[\xfade].valueAction = 0;
				e.controls[\in].valueAction = 10;
				e.controls[\out].valueAction = 10;
				e.controls[\on].valueAction = 1; 1.wait;
				check.(cl.name ++ ": dry/wet 0 and in == out does not change the signal",
					readBus.(10).every{|v| (v - 0.5).abs < 0.01 } or: { readBus.(10) });
				// with different buses the effect adds to what other synths write to 'out'
				src2 = Synth.head(s, \ehutestdc, [\out, 12, \val, 0.25]);
				e.controls[\out].valueAction = 12; 0.3.wait;
				check.(cl.name ++ ": in != out adds to the out bus and leaves the in bus alone",
					(readBus.(12) ++ readBus.(10)).every{|v, i| (v - [0.75, 0.75, 0.5, 0.5][i]).abs < 0.01 }
					or: { readBus.(12) ++ readBus.(10) });
				e.close; src.free; src2.free; 0.3.wait;
			}, { closeAll.() }); // effects without dry/wet: just close their windows
		};
		x.free;
		closeAll.();

		// PitchCorrection: the synth used the SynthDef's scale (minor) until the text field was edited
		SynthDef(\ehutestsine, {|out, freq| Out.ar(out, SinOsc.ar(freq, 0, 0.3) ! 2) }).add;
		s.sync;
		~ehu_effects = List.new;
		b = Synth.head(s, \ehutestsine, [\out, 10, \freq, 450]);
		a = PitchCorrection.new(preset:nil);
		a.controls[\in].valueAction = 10; a.controls[\out].valueAction = 12; a.controls[\xfade].valueAction = 1;
		a.controls[\on].valueAction = 1; 1.5.wait;
		c = Condition.new; a.synth.getn(\degrees, 12, {|v| q = v; c.unhang }); c.hang;
		check.("PitchCorrection ON sends the scale in the text field (C major)", q.asArray == [0, 2, 4, 5, 7, 9, 11, 0, 0, 0, 0, 0]);
		a.controls[\degrees].valueAction = "[1, 3, 6, 8, 10]"; 0.5.wait;
		c = Condition.new; a.synth.getn(\degrees, 12, {|v| q = v; c.unhang }); c.hang;
		check.("PitchCorrection: the scale typed in the text field goes to the synth", q.asArray == [1, 3, 6, 8, 10, 1, 1, 1, 1, 1, 1, 1]);
		b.free; a.close; 0.3.wait;

		// a level meter on a control bus: RMS of the audio bus 'in' over the last half second
		SynthDef(\ehutestrms, {|in, out| Out.kr(out, RunningSum.rms(Mix(In.ar(in, 2)) * 0.5, 24000)) }).add;
		x = Bus.control(s, 1);
		s.sync;
		n = {|bus| // reads the level of an audio bus
			var c = Condition.new, val, probe = Synth.tail(s, \ehutestrms, [\in, bus, \out, x]);
			1.wait;
			x.get{|v| val = v; c.unhang }; c.hang;
			probe.free;
			val
		};

		// EQGUI: the 3 filters overwrote each other and only the last one (LPF 70Hz) was heard
		~ehu_effects = List.new;
		b = Synth.head(s, \ehutestsine, [\out, 10, \freq, 1000]);
		a = EQGUI.new(preset:nil);
		a.controls[\in].valueAction = 10; a.controls[\out].valueAction = 10; a.controls[\xfade].valueAction = 1;
		a.controls[\on].valueAction = 1; 1.wait;
		q = n.(10);
		check.("EQ: with every level at 1 the signal does not change", (q - (0.3 / 2.sqrt)).abs < 0.01 or: { q });
		a.controls[\midlevel].valueAction = 0; 0.5.wait;
		q = n.(10);
		check.("EQ: mid at 0 removes most of a 1000 Hz sine", q < 0.06 or: { q });
		a.controls[\midlevel].valueAction = 1; a.controls[\lowlevel].valueAction = 0; a.controls[\hilevel].valueAction = 0; 0.5.wait;
		q = n.(10);
		check.("EQ: low and hi at 0 keep most of a 1000 Hz sine", q > 0.1 or: { q }); // the shelves take ~4 dB at 1000 Hz
		b.free; a.close; 0.3.wait;

		// AutoMultiNotch: nodes.do ran once, so the 'n' slider did nothing
		a = AutoMultiNotchGUI.new(preset:nil);
		a.controls[\on].valueAction = 1; 1.5.wait;
		check.("AutoMultiNotch: the SynthDef has 8 notches", a.instVarAt(\synthdef).children.count(_.isKindOf(BPeakEQ)) == 16); // 8 per channel
		a.controls[\nodes].valueAction = 2; 0.3.wait;
		check.("AutoMultiNotch: the 'n' slider sets nodes", getArg.(a.synth, \nodes) == 2);
		a.close; 0.3.wait;

		// DetectorGUI: the mute button set \ampfollow, which the SynthDef does not have
		b = Synth.head(s, \ehutestsine, [\out, 10, \freq, 440]);
		a = DetectorGUI.new(preset:nil);
		a.controls[\in].valueAction = 10; a.controls[\out].valueAction = 12;
		a.controls[\onoff].valueAction = 1; // muted before turning on
		a.controls[\on].valueAction = 1; 1.wait;
		check.("Detector: ON sends the mute button", getArg.(a.synth, \mute) == 1);
		check.("Detector: muted, nothing comes out", n.(12) < 0.001);
		a.controls[\onoff].valueAction = 0; 0.3.wait;
		q = n.(12);
		check.("Detector: not muted, the amplitude comes out", q > 0.05 or: { q });
		b.free; a.close; x.free; 0.3.wait;

		// ChaosPlayer starts its synth when it opens: closing the window right away left that synth playing
		a = ChaosPlayerGUI.new(preset:nil);
		while { a.w.isNil } { 0.01.wait }; // the window is made once the server is ready
		a.w.close; 2.wait;
		check.("ChaosPlayer closed right after opening leaves no synth", synthsInOrder.().includes(\chaosplayer).not);

		// Feedback1 sends the GUI state when turned on (updateall used \damp instead of \damping)
		f = Feedback1.new(preset:nil);
		f.controls[\vol].value = 0; // silence
		f.controls[\damp].value = 3000;
		f.controls[\on].valueAction = 1; 1.5.wait;
		check.("Feedback1 ON sends damp to the synth", getArg.(f.synth, \damping) == 3000);
		check.("Feedback1 ON sends vol to the synth", getArg.(f.synth, \vol) == 0);
		f.controls[\notch].valueAction = 1; 1.wait;
		check.("Feedback1 notch starts an autonotch synth", synthsInOrder.().includes(\autonotch));
		f.close; 0.5.wait;

		// Pads used OSCdef.freeAll when closed and shared OSCdef names between windows
		x = PathName.tmp +/+ "ehu_tests";
		File.mkdir(x);
		2.do{|i|
			var buf = Buffer.alloc(s, 4800, 2);
			s.sync;
			buf.write(x +/+ "s"++i++".wav", "wav", "float");
			s.sync;
			buf.free;
		};
		OSCdef(\ehutest_foreign, {}, '/ehutest');
		p = Pads.new(x +/+ "*.wav", midif:0, loop:1); // loop, so the pads keep playing
		q = Pads.new(x +/+ "*.wav", midif:0, loop:1);
		3.wait;
		check.("two Pads windows use different OSCdef names", p.oscKey(\loop, 0) != q.oscKey(\loop, 0));
		p.play(0); q.play(0); 1.wait;
		check.("both Pads have their own OSCdef", OSCdef.all[p.oscKey(\pos, 0)].notNil and: { OSCdef.all[q.oscKey(\pos, 0)].notNil });
		// Pads and Feedback1 share the nanoKONTROL faders: the last one that connects MIDI moves them
		p.w.view.children.detect{|v| v.isKindOf(Button) and: { v.states[0][0] == "midi" } }.doAction;
		1.wait; // Pads.midi is deferred
		check.("Pads 'midi' button maps the nanoKONTROL", EhuMIDI.ccsOf(p).includesAll([0, 7, 32, 41]));
		f = Feedback1.new(preset:nil);
		f.midi;
		check.("Feedback1 MIDI takes the faders it uses from Pads",
			EhuMIDI.ccsOf(f).includesAll((0..6)) and: { EhuMIDI.ccsOf(p).includesAny((0..6)).not });
		check.("Pads keeps the controls that Feedback1 does not use", EhuMIDI.ccsOf(p).includesAll([7, 32, 41]));
		p.w.view.children.detect{|v| v.isKindOf(Button) and: { v.states[0][0] == "midi" } }.doAction;
		1.wait;
		check.("Pads 'midi' button takes the faders back", EhuMIDI.ccsOf(p).includesAll((0..7)));
		f.close; 0.3.wait;
		check.("closing Feedback1 keeps the MIDI of Pads", EhuMIDI.ccsOf(p).includesAll((0..7)));

		p.instVarAt(\w).close; 0.5.wait;
		check.("closing Pads keeps other OSCdefs", OSCdef.all[\ehutest_foreign].notNil);
		check.("closing Pads keeps the other Pads' OSCdefs", OSCdef.all[q.oscKey(\pos, 0)].notNil);
		check.("closing Pads frees its own OSCdefs", OSCdef.all[p.oscKey(\pos, 0)].isNil);
		check.("closing Pads frees its MIDIdefs", EhuMIDI.defs.any{|d| d[0] === p }.not);
		q.instVarAt(\w).close; 0.5.wait;
		OSCdef(\ehutest_foreign).free;
	});

	closeAll.();
	("\n======== " ++ pass ++ " passed, " ++ fail ++ " failed ========").postln;
	if ("EHU_TEST_EXIT".getenv.notNil, { // set by run_tests.sh
		0.5.wait;
		if (fail > 0, { 1.exit }, { 0.exit });
	});
}.play(AppClock);
)
