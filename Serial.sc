Serial {
	var port, routine;

	*new {|device="/dev/ttyUSB0", rate=9600|
		^super.new.init(device, rate);
	}

	init {|device, rate|

		try{ port.close };

		SerialPort.devices.select{|dev| dev.find("USB").notNil}.postln;
		SerialPort.devices.do{|dev|
			if (dev.find("USB").notNil, {device=dev})
		};

		device.postln;

		this.stop;
		port = SerialPort(
			device, // your arduino's name
			baudrate: rate, // must match arduino rate
			crtscts: true
		);
	}

	run {|action|
		try{ routine.stop };
		routine = Routine {
			var byte, str, val;
			inf.do { |i|
				0.05.wait;
				if(port.read == Char.nl.asInteger, { // return to finish each message
					str = "";
					while( // read
						{ byte = port.read; byte != Char.ret.asInteger },
						{ str = str ++ byte.asAscii }
					);
					action.value(str); // run this code
				});
			};
		}.play;
	}

	stop {
		try{
			port.close;
			routine.stop;
		}
	}
}


Pedal : BaseGUI { // NEW
	var port, routine, serial;
	var <controls, path, <w, <order, slbounds;


	*new {|exepath, preset=\default, autopreset|
		^super.new.init(exepath, preset, autopreset);
	}

	init {|exepath, preset, autopreset|
		super.init(exepath);

		super.gui("Serial", 430@70); // init super gui w

		//w.view.decorator.nextLine;

		// GUI
		// pulldown menu
		controls[\serial] = PopUpMenu(w, Rect(10, 10, 45, 17))
		.items_( SerialPort.devices.select{|dev| dev.find("USB").notNil} )
		.action_{|m|
			serial = m.value;
		}.value_(0); // default to sound in

		// onoff button
		controls[\onoff] = Button(w, 20@20).states_([
			["On", Color.white, Color.black],
			["Off", Color.black, Color.red]
		])
		.action_({ arg butt;
			/*	if (butt.value==1, {
			this.run
			},{
			this.stop
			})*/
		});

		w.front;
	}
}