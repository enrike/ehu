BaseGUI {

	//classvar effectsGroup;

	var <controls, path, <w, <order, slbounds;

	/*
	a base class for a GUI window with widgets that can save/restore the configuration of the widgets.
	To be extended adding widgets after calling this.gui and finally calling w.front

	widgets must be added to controls dictionary like this

	controls[\gainin] = EZSlider( w,         // parent
	420@20,    // bounds
	"in gain",  // label
	ControlSpec(0, 2, \lin, 0.001, 0, \amp),     // controlSpec
	{ |ez| synth.set(\gain, ez.value) } // action
	);
	*/

	/*	*new {|exepath|
	^super.new.initBaseGUI(exepath);
	}*/

	init {|exepath|
		controls = Dictionary.new;
		order = List.new;

		if (exepath.isNil, {
			try { path = thisProcess.nowExecutingPath.dirname} { path=Platform.userHomeDir}
		},{
			path = exepath;
		});
	}

	gui { |name="", bounds=#[0,0, 310, 120]| // run this if you want to have open and save buttons in the window

		name = name.replace(" ", "_").toLower;
		w = Window.new(name, bounds).alwaysOnTop=true;
		w.view.decorator = FlowLayout(w.view.bounds);
		w.view.decorator.gap=2@2;

		slbounds = (w.bounds.width-30)@20;

		w.onClose = {
			this.close;
		};

		SimpleButton(w,"S",{
			this.save;
		});
		SimpleButton(w,"O",{
			this.open;
		});
		w.front;

		if (~ehuws.isNil, {~ehuws=List.new});
		~ehuws.add(this)
	}

	loc {|x=0, y=0|
		var dtime=0;
		if (w.isNil, { dtime = 5 }); // not ready yet? give some time
		{ w.bounds = Rect(x,y, w.bounds.width, w.bounds.height) }.defer(dtime)

	}

	preset {|name="", default=\default|
		var thepath = "";

		name = name.replace(" ", "_").toLower;
		thepath = PathName.new(path ++ Platform.pathSeparator ++ "presets"
			++ Platform.pathSeparator ++ name ++ "_" ++ default.asString ++ ".preset");

		thepath.postln;

		if (thepath.isFile==true, {
			this.read(thepath.fullPath);
		}, {
			("no preset for"+name).postln;
			thepath.postln;
		});
	}

	update {|name, value| // control widgets remotely
		//[name, value].postln;
		{ controls[name].valueAction_(value) }.defer
	}

	save {|aname|
		var data = Dictionary.new, wname="", filename;
		if (w.isNil.not, {wname=w.name.replace(" ", "_").toLower}); //prepend the windows name
		if (aname.isNil, {aname = Date.getDate.stamp});
		filename = wname++"_"++aname++".preset";

		data.put(\bounds, w.bounds);

		controls.keysValuesDo { |key, widget|
			if (widget.isKindOf(SimpleButton).not, { // midi/auto buttons have no value to save
				data.put(key, widget.value)
			})
		};

		("saving preset into" + path ++ Platform.pathSeparator ++ "presets" ++ Platform.pathSeparator ++ filename).postln;

		data.writeArchive(path ++ Platform.pathSeparator ++ "presets" ++ Platform.pathSeparator ++ filename);
	}

	close {
		~ehuws.remove(this);
		w !? { w.close }; // some windows are made after the server boots: close may come before
	}

	open {
		FileDialog({ |apath|
			this.read(apath)
		},
		fileMode: 0,
		stripResult: true,
		path: path);
	}

	read {|apath|
		var	data = Object.readArchive(apath);
		("reading preset"+apath).postln;

		[\bounds, data[\bounds]].postln; //make sure it first deals with ON
		{
			var b = data[\bounds];
			w.bounds = Rect(b.left, b.top, w.width, w.height);
		}.defer; // wait for QT
		data.removeAt(\bounds); // we are done with this

		data.keysValuesDo{ |key, value|
			//[key, value].postln; // we must first run ON button to trigger the synth. then do the rest.
			try {
				if(key==\drywet, { // this is for backwards compatibility
					{controls[\xfade].valueAction = value}.defer // wait for QT
				}, {
					{controls[key].valueAction = value}.defer // wait for QT
				});

			}{|er| er.postln; "error loading value for control".postln}
		};
	}
}


SimpleButton {
	var but;
	*new {|parent, label, action|
		^super.new.init(parent, label, action);
	}

	init {|parent, label, action|
		var skin=GUI.skin;
		var font = GUI.font.new(*skin.fontSpecs);
		var w = (label.bounds(font).width + 10).max(20); // (optimalWidth + 10).max(minWidth?20)
		but = Button.new(parent, w@GUI.skin.buttonHeight)
		.states_([
			[label, Color.black, Color.grey(0.5, 0.2)]
		])
		.action_(action);
	}

	state {|flag|
		but.value = flag
	}

	visible {|flag=true|
		but.visible = flag
	}
}


EffectGUI : BaseGUI {
	var <synth, midisetup, synthdef, utils, in=0, out=0, closed=false;

	// Use it instead of Out.ar at the end of an effect's SynthDef. sig is the output of the effect, already mixed
	// with the dry signal, and dry is what the effect read from 'in'.
	// If in and out are the same bus the effect replaces what was there. Out.ar alone would add sig to the
	// dry signal that is already in the bus, so the dry signal would be there twice (+6dB with each effect).
	// If they are different buses sig is added to whatever other synths write to 'out', as Out.ar does.
	*busOut {|in, out, sig, dry|
		^Out.ar(out, sig - (dry * BinaryOpUGen('==', in, out)))
	}

	/*		*new {|exepath=""|
	^super.new.init(exepath);
	}*/

	init {|exepath|
		midisetup = Dictionary[\controls -> List.new, \buttons -> List.new];
		synthdef = SynthDef(\default, {});
		super.init(exepath);

		utils = List.new;
		if (~ehu_effects.isNil, {~ehu_effects=List.new})
	}

	close {
		("freeing"+synth).postln;
		try { synth.free; }{|er| ["freeing synth", er].postln};
		synth = nil; // close can be called twice (by us and by the window's onClose)
		closed = true; // a synth that audio is still starting is freed as soon as it exists
		EhuMIDI.release(this); // otherwise the MIDIdefs keep calling the controls of a closed window
		super.close;
		utils.do{|ut|
			ut.close
		};
		~ehu_effects.remove(this)
	}

	pbut {|controlname| // opens a window to draw how the control changes over time
		SimpleButton(w,"p",{
			ParamWinGUI.new(path:path, name:controls[controlname].label, func:{|data|
				controls[controlname].valueAction = controls[controlname].controlSpec.map(data.asFloat);
			} );
		});
	}

	gui {|name, bounds|
		super.gui(name, bounds);

		StaticText(w, 14@18).align_(\right).string_("In").resize_(7);
		controls[\in] = PopUpMenu(w, Rect(10, 10, 45, 17))
		.items_( Array.fill(16, { arg i; i }) )
		.action_{|m|
			in = m.value;
			synth.set(\in, m.value);
		}.value_(0); // default to sound in

		StaticText(w, 20@18).align_(\right).string_("Out").resize_(7);
		controls[\out] = PopUpMenu(w, Rect(10, 10, 45, 17))
		.items_( Array.fill(16, { arg i; i }) )
		.action_{|m|
			out = m.value;
			synth.set(\out, m.value);
		}.value_(out); // default to sound in

		controls[\midi] = SimpleButton(w,"midi",{
			this.midi(midisetup);
		});

		controls[\auto] = SimpleButton(w,"auto",{
			utils.add( AutoGUI.new(this, path) ); // keep a ref so it gets closed with the effect
		});

		controls[\on] = Button(w, 22@18)
		.states_([
			["on", Color.white, Color.black],
			["off", Color.black, Color.red]
		])
		.action_({ arg butt;
			if (butt.value==1, {
				("running audio:"+name).postln;
				this.audio;
				~ehu_effects.add(this);
			}, {
				try{
					synth.free;
				};
				synth = nil;
				~ehu_effects.remove(this);
				("kill"+synthdef.name+"synth").postln;
			})
		}).value=0;

		controls[\up] = Button(w, 11@18)
		.states_([ ["<", Color.white, Color.black]])
		.action_({ this.move(-1) });

		controls[\down] = Button(w, 11@18)
		.states_([ [">", Color.white, Color.black]])
		.action_({ this.move(1) });

		controls[\tree] = Button(w, 8@18)
		.states_([ ["t", Color.white, Color.black]])
		.action_({ arg butt;
			Server.local.queryAllNodes;
		});
	}

	// move this effect one position up (-1) or down (+1) in the processing chain
	move {|dir|
		var i = ~ehu_effects.indexOf(this);
		var j;
		if (i.isNil, { ^this }); // not running
		j = i + dir;
		if ((j < 0) or: { j >= ~ehu_effects.size }, { ^this });
		if (~ehu_effects[j].respondsTo(\synth).not, { ^this }); // Pads are in the list too, but have no single synth
		if (dir < 0, {
			synth.moveBefore(~ehu_effects[j].synth)
		}, {
			synth.moveAfter(~ehu_effects[j].synth)
		});
		~ehu_effects.swap(i, j);
		Server.local.queryAllNodes;
	}

	// send the current state of the GUI to the synth.
	// sliders and in/out menus already know which synth argument they control in their action
	updateSynth {
		// in a bundle like the synth creation (Server.bind), so the values get there after the synth exists
		Server.default.bind {
			this.prUpdateSynth
		}
	}

	prUpdateSynth {
		controls.keysValuesDo{|key, widget|
			if (widget.isKindOf(EZSlider) or: { [\in, \out].includes(key) and: { widget.isClosed.not } }, { // One2Many destroys \out
				widget.doAction
			})
		}
	}

	audio {|argarr=#[]|
		Server.default.waitForBoot{
			try{
				synth.free;
				synthdef.load;
				Server.default.sync;
				if (closed.not, {
					Server.default.bind {
						synth = Synth.tail(Server.default, synthdef.name, argarr);
					};
					Server.default.sync;
				});
				if (closed, { // the window was closed while the synth was starting
					synth.free; synth = nil;
				}, {
					{ this.updateSynth }.defer; // otherwise the synth runs with the SynthDef defaults, not with what the GUI shows
					("run"+synth.defName+"synth").postln;
				});
			}{|er| ["error starting audio", er].postln};
		}
	}

	auto {|config=\default|
		utils.add( AutoGUI.new(this, path, config) )
	}

	midi {|setup|
		"Connecting MIDI...".postln;
		EhuMIDI.init;

		"CONTROLS".postln;
		midisetup[\controls].postln;
		"BUTTONS".postln;
		midisetup[\buttons].postln;

		midisetup[\controls].do{|pair, i|
			("MIDI Control"+pair[1].asString+">"+pair[0].asString).postln;
			this.setupControl(pair[0], pair[1]);
		};
		midisetup[\buttons].do{|pair, i|
			("MIDI Button"+pair[1].asString+">"+pair[0].asString).postln;
			this.setupButton(pair[0], pair[1]);
		}
	}

	on {controls[\on].valueAction_(1)}
	off {controls[\on].valueAction_(0)}

	setupHoldButton { |control, channel| // on when down, off when up
		EhuMIDI.cc(this, control, {arg ...args;
			{
				controls[control].valueAction_(controls[control].value.asBoolean.not.asInteger) // toogle
			}.defer;
		}, channel); // match cc
	}

	setupButton { |control, channel| // toogles on down
		EhuMIDI.cc(this, control, {arg ...args;
			{
				if (args[0] > 0, { //only down
					controls[control].valueAction_(controls[control].value.asBoolean.not.asInteger) // toogle
				});
			}.defer;
		}, channel); // match cc
	}

	setupControl {|control, channel| // sliders, knobs...
		EhuMIDI.cc(this, control, {arg ...args;
			{
				controls[control].valueAction_( controls[control].controlSpec.map(args[0]/127) )
			}.defer;
		}, channel); // match cc
	}

	read {|apath| //overwrite super.read
		var	data = Object.readArchive(apath);
		("reading preset"+apath).postln;
		synth.postln;

		[\on, data[\on]].postln; //make sure it first deals with ON
		try {
			{ controls[\on].valueAction = data[\on] }.defer; // wait for QT
		}{|er| er.postln};
		data.removeAt(\on); // we are done with this

		//[\bounds, data[\bounds]].postln; //bounds

		if (data[\bounds].isNil.not, { // position
			{ w.bounds = data[\bounds] }.defer; // wait for QT
		});
		data.removeAt(\bounds); // we are done with this

		{
			data.keysValuesDo{ |key, value|
				[key, value].postln;
				try {
					if(key==\drywet, { // backwards compatibility. remove when all presets are updated
						{controls[\xfade].valueAction = value}.defer // wait for QT
					}, {
						{controls[key].valueAction = value}.defer // wait for QT
					});
				}{|er| er.postln;}
			};
		}.defer(2)
	}
}
