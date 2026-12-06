

"lsp-plugins-mb-compressor-stereo -c ~/ownCloud/audio/configs/mbc_atope.cfg".unixCmd; //MULTIBAND COMPRESSION

"SC_JACK_DEFAULT_OUTPUTS".setenv(Array.fill(2/2,
	{ "mb_compressor_stereo:in_l,mb_compressor_stereo:in_r," }).join);


f = Feedback1.new.on; //1!!!

(
t = Task({
	var notes=Array.new(6), base=64, time=0;
	//{f.chord(notes)}.defer;
	inf.do({ arg i;
		~mel = [10.1, 10.9, 19];//
		//~chord = [ 0, 6, 10, 15, 22, 24 ];
		~chord = [0, 6.1, 10, 15.2, 22, 24 ]; // chord
		~times = [1, 12.1, 19.5];
		//~chord = [0, 0.1, 0.15, 0.25, 0.5 ]; // chord
		{f.chord(~mel.choose+~chord.scramble )}.defer;
		time = ~times.choose;
		//[time, base.midiname, base, (notes+64).midiname].postln;
		time.wait;
	});
});
t.start
)
t.stop


f.auto(config:"231003_113456")


// other utils I use
s.waitForBoot({
	ChannelEQ.new;
	CompanderGUI.new;
	s.meter(2,10);
})



// test a ver si sale
(
t = Task({
	var notes=Array.new(6), base=64, time=0;
	//{f.chord(notes)}.defer;
	inf.do({ arg i;
		~mel = [10, 10.9, 19]-10;//
		//~chord = [ 0, 6, 10, 15, 22, 24 ];
		// dm, em
		~chord = [ 0, 7, 12, 15, 19, 24 ]; // mi m
		//~chord = [0, 6.1, 10, 15.2, 22, 24 ]; // chord
		~times = [30, 22.1, 19.5];
		//~chord = [0, 0.1, 0.15, 0.25, 0.5 ]; // chord
		//{f.chord(~mel.choose+~chord.scramble )}.defer;
		{f.chord(~mel.wrapAt(i)+~chord )}.defer;
		time = ~times.choose;
		//[time, base.midiname, base, (notes+64).midiname].postln;
		time.wait;
	});
});
t.start
)