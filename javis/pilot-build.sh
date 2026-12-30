#!/usr/bin/env bash
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
src="$here/../app/src/main/java/vn/javis/iii"
: "${BUILD_TOOLS:?}" "${ANDROID_JAR:?}" "${ECJ_JAR:?}"
mkdir -p pilotbuild/classes pilotbuild/dex
java -jar "$ECJ_JAR" -1.8 -proc:none -bootclasspath "$ANDROID_JAR:$BUILD_TOOLS/core-lambda-stubs.jar" -d pilotbuild/classes "$src"/*.java
"$BUILD_TOOLS/d8" --lib "$ANDROID_JAR" --min-api 34 --output pilotbuild/dex pilotbuild/classes/vn/javis/iii/*.class
cp pilotbuild/dex/classes.dex decoded/classes2.dex
