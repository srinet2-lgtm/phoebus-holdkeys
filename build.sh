#!/bin/sh
# Build holdkeys.jar and run its self test.
#
#   ./build.sh <folder with the Phoebus and JavaFX jars, e.g. /opt/phoebus/lib>
set -e
HERE=$(cd "$(dirname "$0")" && pwd)
LIB=${1:?usage: build.sh <phoebus lib folder>}
OUT="$HERE/build"
rm -rf "$OUT" && mkdir -p "$OUT/classes" "$OUT/test"
javac --release 17 -Xlint:all,-path -cp "$LIB/*" -d "$OUT/classes" "$HERE"/src/holdkeys/*.java
javac --release 17 -Xlint:-path -cp "$OUT/classes:$LIB/*" -d "$OUT/test" "$HERE"/test/holdkeys/*.java
java -cp "$OUT/classes:$OUT/test" holdkeys.SelfTest
java -cp "$OUT/classes:$OUT/test:$LIB/*" holdkeys.TextFocusTest
jar cf "$HERE/holdkeys.jar" -C "$OUT/classes" .
echo "wrote $HERE/holdkeys.jar"
