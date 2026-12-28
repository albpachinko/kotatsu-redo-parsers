#!/usr/bin/env bash
# Build in an isolated working copy. Original sources stay unchanged.
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"
out="$PWD/kototoro/out"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir -p "$work/redo" "$out"
git archive HEAD | tar x -C "$work/redo"
git clone -q https://github.com/skepsun/k-parsers-r.git "$work/builder"
git -C "$work/builder" checkout -q 40c2f4a5fcef9b5098d39c49e84d75ca13292b32
cd "$work/redo"
python3 ../builder/ci/make_compatible.py .
bash gradlew --no-daemon -I ../builder/ci/source-catalog-classpath.gradle -PsourceCatalogClasspathFile="$work/runtime.txt" jar writeSourceCatalogClasspath
j=$(find build/libs -name '*.jar' ! -name '*-contract.jar' -print -quit)
python3 ../builder/ci/verify_plugin.py "$j" .
cp="$j:$(cat "$work/runtime.txt")"
kotlinc -jvm-target 17 -cp "$cp" kototoro/GroupleCheck.kt -d "$work/check.jar"
java -cp "$work/check.jar:$cp" GroupleCheckKt
d8=$(find "${ANDROID_HOME:?}/build-tools" -name d8 |sort -V|tail -1)
mkdir "$work/dex"
"$d8" --release --lib "$ANDROID_HOME/platforms/android-34/android.jar" --output "$work/dex" "$j"
jar cf "$out/Kotatsu-Redo-Grouple.jar" -C "$work/dex" classes.dex
