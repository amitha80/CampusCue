#!/bin/sh
# macOS/Linux build: produces CampusCue.jar. Run with: java -jar CampusCue.jar
set -e
cd "$(dirname "$0")"
rm -rf out && mkdir out
REL="--release 8"
javac --release 8 -version >/dev/null 2>&1 || REL=""
javac $REL -encoding UTF-8 -sourcepath src -d out src/campuscue/app/Main.java
(cd src && find . -name '*.png' -o -name '*.jpg' | while read f; do mkdir -p "../out/$(dirname "$f")"; cp "$f" "../out/$f"; done)
jar cfe CampusCue.jar campuscue.app.Main -C out .
echo "Built CampusCue.jar"
# Tests: javac -encoding UTF-8 -sourcepath src:test -d out-test test/campuscue/CampusCueTests.java src/campuscue/app/Main.java && java -cp out-test campuscue.CampusCueTests
