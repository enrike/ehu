#!/bin/bash
# Runs tests/run_tests.scd without opening windows on screen.
# Needs sclang. The audio tests also need scsynth and a running audio backend
# (on a machine without a sound card: jackd -d dummy &).
# Usage: tests/run_tests.sh   -> exit code 0 if everything passed
DIR=$(cd "$(dirname "$0")/.." && pwd)
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
printf 'includePaths:\n  - %s\nexcludePaths: []\n' "$DIR" > "$TMP/conf.yaml"

export QT_QPA_PLATFORM=${QT_QPA_PLATFORM:-offscreen}
export QTWEBENGINE_DISABLE_SANDBOX=1   # needed when running as root (CI, containers)

TIMEOUT=""
command -v timeout >/dev/null && TIMEOUT="timeout 300"

EHU_TEST_EXIT=1 $TIMEOUT sclang -l "$TMP/conf.yaml" "$DIR/tests/run_tests.scd" 2>&1 | tee "$TMP/out.txt"
status=${PIPESTATUS[0]}

# errors thrown inside deferred functions do not make any test fail, so look for them in the output too
if grep -q "^ERROR:" "$TMP/out.txt"; then
	echo "ERRORS were posted during the tests:"
	grep "^ERROR:" "$TMP/out.txt" | sort | uniq -c
	status=1
fi
exit $status
