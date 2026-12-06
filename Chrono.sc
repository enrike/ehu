// to do: size as argument, adjust when window resized
Chrono {
	var label, sttime, task, w;
	*new {|width=130|
		^super.new.initChrono(width);
	}

	initChrono {|width|
		w = Window("Chrono", width@(width/4)).front.alwaysOnTop=true;
		w.view.decorator = FlowLayout(w.view.bounds);
		w.view.decorator.gap=2@2;
		label = StaticText(w, (width*0.66)@((width/4)-5));
		label.string = "00:00";
		label.font = Font("Monaco", (width/4)-5);
		sttime = Process.elapsedTime;
		task = Task({
			inf.do{
				var current = Process.elapsedTime - sttime;
				var mins = (current/60).asInteger;
				var secs = (current%60).asInteger;
				if (mins < 10, {mins = "0"++mins});
				if (secs < 10, {secs = "0"++secs});
				current = mins.asString ++":"++ secs.asString;
				{label.string = current}.defer;
				1.wait;
			}
		});
		Button(w, (width*0.25)@((width/4)-5)).states_([["Start", Color.white, Color.black]])
		.action_({|but|
			this.start
		});
		/*		Button(w, 40@30).states_([["Reset", Color.white, Color.black]])
		.action_({|but|
		sttime = Process.elapsedTime;
		});*/
	}

	loc {|x=0, y=0|
		w.bounds = Rect(x,y, w.bounds.width, w.bounds.height)
	}

	start {
		sttime = Process.elapsedTime;
		task.start
	}
}


