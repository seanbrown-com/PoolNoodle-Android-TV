#!/usr/bin/env bash
# Build only from the public configuration in an isolated CI checkout.
set -euo pipefail
cd "$(dirname "$0")/.."
[[ $# == 1 && ( $1 == check || $1 == release ) ]] || exit 2
./scripts/test-release.sh
# Ubuntu runners set ANDROID_HOME without adding the command-line tools to PATH.
export PATH="${ANDROID_HOME:?}/cmdline-tools/latest/bin:$PATH"
sdkmanager 'platforms;android-37.0' 'build-tools;37.0.0'
config=app/src/main/res/values/strings_other.xml
test ! -e "$config"
test ! -e app/src/main/res/values/strings-other.xml
test ! -e app/google-services.json
cp app/strings_other.xml.example "$config"
trap 'rm -f "$config"' EXIT
gradle=(./gradlew --no-daemon --max-workers=3 -Dorg.gradle.jvmargs=-Xmx4g -Pkotlin.compiler.execution.strategy=in-process)
# Use the Google mirror for Robolectric's large Android runtime downloads.
export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Drobolectric.dependency.repo.url=https://maven-central.storage-download.googleapis.com/maven2"
"${gradle[@]}" assembleDebug test detekt
if [[ $1 == release ]]; then
  ./scripts/test-sign-apk.sh
  mkdir -p build
  "${gradle[@]}" :app:dependencies --configuration releaseRuntimeClasspath > build/dependencies.txt
  # Play Billing brings in serialization-only encoders via Android DataTransport.
  if grep -E 'com\.google\.firebase:|play-services-measurement| FAILED' build/dependencies.txt \
    | grep -Ev 'com\.google\.firebase:firebase-encoders(-json|-proto)?:[0-9]'; then
    echo "Telemetry or unresolved dependencies found in release" >&2
    exit 1
  fi
  "${gradle[@]}" :app:assembleRelease
fi
