/* to do
- samplear txalaparta ibon AKG148?

auto: play/pause all button?

-- auto delay txala impro amaieran?
*/

{SinOsc.ar(333)!2}.play


//-------------------------
// 01 pomolimikimi (txala ohol bakarra)
// ------------------------






//-------------------------
// 02 edipo berriari (omorrumu)
// ------------------------
// load kroma kontrola ibon
(// TXALA INTERACTIVE. erdian sartzen naiz. nahiko kaotikoa. AMAIERAN URRENGOAREKIN LOTU
s.waitForBoot{
	TxalaInteractive.new(s, "/home/r2d2/ownCloud/ixi/supercollider/txalaparta/interactive_txalaparta");
	StageLimiter.activate
}
)





//-------------------------
// 03 txala interaktiboa
// ------------------------
(// TXALA INTERACTIVE.
// load kroma kontrola ibon //
/*s.waitForBoot{
TxalaInteractive.new(s, "/home/r2d2/ownCloud/ixi/supercollider/txalaparta/interactive_txalaparta")
}*/
)





///////////////////////////////////////////////////
( //LAUAXETA
s.waitForBoot{
	Pads("/home/r2d2/ownCloud/audio/omorrumu/berriak/lauaxeta/landa_grabaketak/*.flac",
		col:3, amp:0, midif:1, tail:0); //tail 0 NOT create BEFORE ChannelEQ
	{
		ChannelEQ.new;
		StageLimiter.activate;
		{s.meter}.defer(0.5);
	}.defer(3);
}
)
///////////////////////////////////////////////////




//-------------------------
//04 chori kayolatic (IBON)
// ------------------------




//-------------------------
//05 collagea
// ------------------------
(
Pads("/home/r2d2/ownCloud/audio/omorrumu/collagea/*.flac", col:3, midif:0, amp:0.8)
)




// OFF txalaparta // ON linein //


////////////////////////////////////////
// aurkezpena // tartea behar du enrikek
////////////////////////////////////////



// ------------------------
// 06 O Donostia.
// ------------------------
// LINE IN PIANO. midi autoinit
(
M2stGUI.new(preset:"linein"); // line in is channel 3! to 5-6
f = Feedback1.new(preset: "odonostia"); // in  5
f.chord( [ 40, 45, 52, 55, 60, 64 ]);// chord Am7
{f.notch;f.midi}.defer(3);
{
	ChannelEQ.new;
	StageLimiter.activate;
	{s.meter}.defer(0.5);
}.defer(3);
)





//-------------------------
// 07 euria bezain garden (IBON)
// ------------------------
( // AMP starts at 0
s.waitForBoot{ //FIRST
	// bigarren samplea sartzen da "Hemen naukazu zain" eta 10s geroago
	Pads("/home/r2d2/ownCloud/audio/omorrumu/euria_giroak/*.flac", col:3, amp:0);
	StageLimiter.activate
};
)





// ------------------------
// 08 zenbakiak 6452174
// ------------------------
/*- lehen kontrolatzen. piztu errena. igo tempoa eta swinga
- gero ni txalaparta nahiko kaotiko
AMAIERA: berriz kontrolatzen. igo tempoa eta swinga eta kolpe handi bat sortzen denean itzali batbatean
*/
// LOAD preset ibon / kaos
(// AUTOTXALA. START VOL 0
s.waitForBoot{
	TxalaAuto.new(s, "/home/r2d2/ownCloud/ixi/supercollider/txalaparta/auto_txalaparta", \ibon);
	StageLimiter.activate
}
)









//-------------------------
// 09 atsoa otsoa luzaide
// ------------------------
// maurizia preset LOAD
// AUTOTXALA + PADS


(
s.waitForBoot{ //FIRST run this
	Pads("/home/r2d2/ownCloud/audio/omorrumu/luzaide/*.flac", col:3);
	StageLimiter.activate
}
)


// SECOND run this. bestela MIDIa ez dabil ondo
(
TxalaAuto.new(s, "/home/r2d2/ownCloud/ixi/supercollider/txalaparta/auto_txalaparta", \maurizia) ;
)







// ON txalaparta // OFF linein //



//-------------------------
// 10 miran (cage)
// ------------------------
(
s.waitForBoot{ //FIRST
	M2stGUI.new; //chan 2 mic
	FreeverbGUI.new(preset:\miran_cage);
	Pads("/home/r2d2/ownCloud/audio/omorrumu/miran_cage/*.flac",
		col:4, midif:0, amp:1, tail:1); // tail to bypass reverb
	{ ChannelEQ.new; }.defer(2);
	StageLimiter.activate
};
)






//-------------------------
// 11 amaren zabela
// ------------------------




//-------------------------
// 12 emepeme... (txala biok)
// ------------------------








///////////////////////////////////
// BIS ////////////////////////////
///////////////////////////////////





//-------------------------
// BIS 1: TXINA. delay+reverb- 3 min
// ------------------------
// play Arce track // + radio china
(
//BufferPlayerGUI.new("/home/r2d2/ownCloud/audio/omorrumu/arce_txina/x_asierrena_norm_comp_ST.flac");
M2stGUI.new; // chan 2 mic
DelayGUI.new;//(autopreset:\echodelay);
Pads("/home/r2d2/ownCloud/audio/omorrumu/arce_txina/*.flac", col:3, amp:0, tail:1);
//Mirror.new
{StageLimiter.activate}.defer(1)
)



//-------------------------
// BIS 2: Mikel Laboa. feedback.
// ------------------------
// LINE IN PIANO ! AUTONITCH!!!
( //Em + Bm
M2stGUI.new(preset:"linein"); //line in is channel 3! //2 presets
f = Feedback1.new(preset:\laboa);
f.chord( [ 40, 47, 52, 55, 59, 64 ]);
{ ChannelEQ.new; f.midi }.defer(1);
{ f.notch; StageLimiter.activate }.defer(3);
)






