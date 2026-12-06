// used by tests/run_tests.scd: stands in for a Synth and remembers the names it was asked to set
EhuTestSetProbe {
	var <names;
	*new { ^super.new.init }
	init { names = Set.new }
	set {|...args| args.pairsDo{|name| names.add(name.asSymbol) } }
	free {}
	get {}
	moveBefore {}
	moveAfter {}
}
