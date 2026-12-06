/*
p=ParamWinGUI.new(size: (400@100), name:"test", func:{|value|
      value.postln; // 0-1 value
      ControlSpec(20, 10000, \lin, 0.001, 0).map(value.asFloat).postln; // controlspec to adapt it to your needs
});
p.data // you can also pull the value at any point
*/

ParamWinGUI : BaseGUI {

	var main, ldata, loopf, lfield, lmsl, <data;

	*new {|amain=nil, path="", preset="", name="ParamControl", size= (360@205), func|
		^super.new.init(amain, path, preset, name, size, func);
	}

	init {|amain, path, preset, name, size, func|
		super.init(path);

		main = amain;

		if (func.isNil, { func={|data| data.postln} });

		this.gui(name, size);

		w.onClose = {
			loopf.stop;
			this.close; // removes the window from ~ehuws
		};

		StaticText(w, 10@20);

		StaticText(w, 50@20).string = "Duration";
		lfield = TextField(w, 20@20).string = "10";

		StaticText(w, 10@20);

		Button(w, 70@20)
		.states_([
			["play/pause", Color.white, Color.black],
			["play/pause", Color.black, Color.green],
		])
		.action_({ arg butt;
			if (butt.value==0, {loopf.pause}, {loopf.resume});
		});

		SimpleButton(w,"reset",{
			{loopf.reset}.defer(0.2);  // otherwise wont stop
		});

		SimpleButton(w,"rand",{
			lmsl.value_(Array.fill(w.bounds.width/6, {1.0.rand}));
		});

		StaticText(w, 10@20);

		ldata = StaticText(w, 40@20).string = "0";

		w.view.decorator.nextLine;

		lmsl = MultiSliderView(w,  (w.bounds.width-10)@(w.bounds.height-30));
		lmsl.value_(Array.fill(w.bounds.width/6, {0}));
		lmsl.isFilled_(true); // width in pixels of each stick
		lmsl.indexThumbSize_(2.0); // spacing on the value axis
		lmsl.gap_(4);
		lmsl.showIndex_(true); // cursor mode


		loopf = Task {
			var index = 0;
			inf.do({
				data = lmsl.value.at(lmsl.index).asStringPrec(3);

				ldata.string = data.asString;
				func.value(data); // use this to operate with the data
				lmsl.index_(index%lmsl.size); //next step
				index = index + 1;

				(lfield.value.asFloat.max(0.1)/lmsl.size).wait; // each cycle takes as many secs as the lfield says. 0 would hang the clock
			});
		};
		loopf.play(AppClock); //START
		loopf.pause;
	}
}