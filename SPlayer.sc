

SPlayerGUI : BaseGUI {
	/*
	c = SPlayerGUI.new();
	c.notes;

	master is an optional instance of an object that contains a <chord variable. it will be updated each time chord changes in the ChordGUI
	*/

	var chord, main;

	*new {|amain, path, chord, preset|
		^super.new.init(amain, path, chord, preset);
	}

	init {|amain, path, achord, preset|
		super.init(path);

		main = amain;

		this.gui("Splayer", 260@205);

		w.view.decorator.nextLine;

		6.do{|i|
			//order.add((i+1).asString++"_oct");
			controls[(i+1).asString++"_file"] = EZPopUpMenu(w, 50@20, nil,  [],
				{|m|
					chord[i][0] = m.value;
					this.updatemain;
			}, 3, false, 10);


			order.add((i+1).asString++"_amp");
			controls[(i+1).asString++"_bend"] = EZSlider( w,         // parent
				155@20,    // bounds
				nil,  // label
				ControlSpec(-0.9, 0.9, \lin, 0.01, 0),     // controlSpec
				{ |m|
					chord[i][2] = m.value;
					this.updatemain;
				} // action
			);

			Button(w, 50@20).states_([
				[">", Color.black, Color.red],
				["||", Color.white, Color.black],
			])
			.action_({ arg butt;
				butt.value.postln;
			});

			w.view.decorator.nextLine;
		};


		if (preset.isNil, { // not loading a config file by default
			// if no default it should get the chord and base from main and display it in the widgets
			if (achord.isNil.not, { this.setnotes(achord) });
		}, {
			super.preset( w.name, preset ); // try to read and apply the default preset
		});


		w.front
	}




}





SPlayerGUI2  {
	var <controls, <w;
	var synthdef, synths;
	var plotview, drawview, plotwinrefresh, buffers, uid, posOSCF, pos;

	*new {
		^super.new.init;
	}

	init {
		controls = Dictionary.new;

		//uid = UniqueID.next;

		buffers = List.new;
		synths = List.new;

		synthdef = SynthDef(\play, {|out = 0, rate = 0, trig = 0, start=0, end=1, reset=0,
			loop=0, amp=1, uid=0, bufnum|
			var dur, phasor;
			dur = BufFrames.kr(bufnum);
			phasor = Phasor.ar( trig, rate * BufRateScale.kr(bufnum), start*dur, end*dur, resetPos: reset*dur);
			SendReply.kr(Impulse.kr(12), '/pos', phasor, uid);
			Out.ar(out, BufRd.ar( 2, bufnum, phasor, loop:loop ) * amp);
		});

		this.audio([\uid, uid]);

		/*		posOSCF = OSCFunc({|msg|
		if (msg[2] == uid, { pos = msg[3].asInteger })
		}, '/pos', Server.default.addr);*/

		Server.default.waitForBoot{
			w = Window.new("Player", 450@220).alwaysOnTop=true;
			w.view.decorator = FlowLayout(w.view.bounds);
			w.view.decorator.gap=2@2;

			w.onClose = {
				this.close;
			};

			w.front;

			StaticText(w, 20@18).align_(\right).string_("Out").resize_(7);
			controls[\out] = PopUpMenu(w, Rect(10, 10, 45, 17))
			.items_( Array.fill(16, { arg i; i }) )
			.action_{|m|
				synths.collect(_.set(\out, m.value));
			}
			.value_(0); // default to sound in

			controls[\on] = Button(w, 22@18)
			.states_([
				["on", Color.white, Color.black],
				["off", Color.black, Color.red]
			])
			.action_({ arg butt;
				synths.collect(_.free);
				synths = List.new;
				if (butt.value==1, {
					this.audio
				}, {
					("kill"+synthdef.name+"synth").postln;
				})
			}).value=1;


			w.view.decorator.nextLine;

			6.do{|index|
				controls[index][\play] = Button(w, 22@18)
				.states_([
					[">", Color.white, Color.black],
					["||", Color.black, Color.red]
				])
				.action_({ arg butt;
					if (butt.value==0, {
						synths[index].set(\rate, 0);
						synths[index].set(\amp, 0);
					},{
						if (synths[index].isNil, {
							synths[index] = Synth.new(synthdef.name, [\bufnum, buffers[index],
								//\loop, controls[\loop].value,
								\out, controls[index][\out].value,
								\rate, controls[index][\pitch].value,
								\amp, controls[index][\amp].value]);
						}, { // already there
							synths[index].set(\rate, controls[index][\pitch].value);
							synths[index].set(\amp, controls[index][\amp].value);
						});

					})
				}).valueAction=0;


				SimpleButton(w,"LOAD",{
					this.choosefile;
				});


				controls[\amp] = Slicer();

				controls[\amp] = EZSlider( w,         // parent
					130@20,    // bounds
					nil,  // label
					ControlSpec(0, 2, \lin, 0.01, 0.6),     // controlSpec
					{ |ez| synths[index].set(\amp, ez.value) },
					labelWidth: 30,
					numberWidth:30
				);
			}
		}
	}

	close {
		w.close;
		//posOSCF.free;
		synths.collect(_.free);
		buffers.collect(_.free);
	}

	choosefile {
		FileDialog({ |apath|
			this.load(apath)
		},
		fileMode: 0,
		stripResult: true
		);
	}

	load {|path, index|
		synths[index].free;
		synths[index] = nil;
		buffers[index].free;
		buffers[index] = Buffer.read(Server.default, path);
		/*		, action: {
		if (w.isNil.not, {
		var f = { |b,v|
		b.loadToFloatArray(action: { |a| { v.setData(a, channels:b.numChannels) }.defer });
		//v.gridResolution(b.duration/10); // I would like to divide the window in 10 parts no matter what the sound dur is. Cannot change gridRes on the fly?
		};
		if (b.isNil.not, {
		f.(b, plotview)}); // only if a buf is provided
		});
		});*/
	}

	audio {|argarr=#[]|
		Server.default.waitForBoot{
			synthdef.load;
			Server.default.sync;
			//synth = Synth(synthdef.name, argarr);
			//Server.default.sync;
			//("run"+synth.defName+"synth").postln;
		}
	}
}