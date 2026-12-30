#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
sdk=${ANDROID_HOME:?Set ANDROID_HOME to your Android SDK directory}
tools="${BUILD_TOOLS:-$sdk/build-tools/35.0.0}"
jar="$sdk/platforms/android-35/android.jar"
mkdir -p build
out=$(mktemp -d build/dayleaf.XXXXXXXX)
mkdir "$out/classes"
"$tools/aapt2" compile --dir res -o "$out/resources.zip"
"$tools/aapt2" link -I "$jar" --manifest AndroidManifest.xml -o "$out/base.apk" "$out/resources.zip"
sources=(Main.java Undo.java Dashboard.java Planner.java Reminder.java Rule.java Holiday.java Entry.java Archive.java Widgets.java)
if [[ -f Bell.java ]]; then sources+=(Bell.java); fi
java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -encoding UTF-8 -classpath "$jar" -d "$out/classes" "${sources[@]}"
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -cp "$out/classes" -d "$out/tests" Test.java
java -cp "$out/classes:$out/tests" cn.dayleaf.plan.Test
if [[ -n "${JSON_JAR:-}" ]]; then
  testcp="$out/classes:$JSON_JAR:$jar"
  java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -cp "$testcp" -d "$out/tests" tests/*.java
  java -cp "$out/tests:$testcp" cn.dayleaf.plan.ArchiveTest "$out/export.xlsx"
  java -cp "$out/tests:$testcp" cn.dayleaf.plan.PlannerTest
fi
"$tools/d8" --lib "$jar" --min-api 26 --output "$out" "$out"/classes/cn/dayleaf/plan/*.class
zip -jq "$out/base.apk" "$out/classes.dex"
"$tools/zipalign" -f 4 "$out/base.apk" "$out/unsigned.apk"
if [[ -n "${KEYSTORE:-}" ]]; then
  "$tools/apksigner" sign --ks "$KEYSTORE" --out "$out/DayLeaf.apk" "$out/unsigned.apk"
  "$tools/apksigner" verify "$out/DayLeaf.apk"
  echo "$out/DayLeaf.apk"
else
  echo "$out/unsigned.apk"
fi
