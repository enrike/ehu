/*
Who owns each MIDI CC.
Each window registers its MIDIdefs through EhuMIDI, with a name of its own, so two windows never overwrite
each other's MIDIdefs (MIDIdef(\xfade) used to be shared by every effect).
If a window asks for a CC that another window already uses, it takes it: the CC moves the last window
that asked for it, never two at once. Press "midi" again in a window to get its CCs back.
*/
EhuMIDI {
	classvar <defs; // [owner, key, ccNum] for each MIDIdef made here. ccNum is nil for noteOn

	*initClass { defs = List.new }

	*key {|owner, name| ^(name.asString ++ "_" ++ owner.identityHash).asSymbol }

	*init {
		if (MIDIClient.initialized.not, {
			// without a MIDI system (no device, no ALSA...) init throws: keep going, so the MIDIdefs are still made
			try { MIDIClient.init; MIDIIn.connectAll } {|er| ("MIDI could not start:" + er.errorString).postln };
		})
	}

	*cc {|owner, name, func, ccNum|
		var key = this.key(owner, name);
		this.prFreeKey(key);
		defs.select{|d| d[2] == ccNum and: { d[0] !== owner } }.do{|d|
			("MIDI CC" + ccNum + "moves from" + d[0].class + "to" + owner.class).postln;
			this.prFree(d);
		};
		defs.add([owner, key, ccNum]);
		^MIDIdef.cc(key, func, ccNum)
	}

	*noteOn {|owner, name, func|
		var key = this.key(owner, name);
		this.prFreeKey(key);
		defs.add([owner, key, nil]);
		^MIDIdef.noteOn(key, func)
	}

	*ccsOf {|owner| ^defs.select{|d| d[0] === owner and: { d[2].notNil } }.collect(_[2]).asArray.sort }

	*release {|owner| // free all the MIDIdefs of a window, when it closes
		defs.select{|d| d[0] === owner }.do{|d| this.prFree(d) }
	}

	*prFreeKey {|key| defs.select{|d| d[1] == key }.do{|d| this.prFree(d) } }

	*prFree {|d|
		MIDIdef.all[d[1]] !? (_.free);
		defs.remove(d);
	}
}
