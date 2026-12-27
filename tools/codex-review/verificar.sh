#!/usr/bin/env bash
set -euo pipefail

here="$(cd "$(dirname "$0")" && pwd)"
cd "$here/../.."
common=common/build/tmp/kotlin-classes/debug
wear=wear/build/tmp/kotlin-classes/githubDebug
out=build/codex-review
if [[ ! -f "$common/com/svartifoss/snfell/common/FontTransferKt.class" ||
      ! -f "$wear/com/svartifoss/snfell/watch/communication/PreferenceSnapshotReconciler.class" ]]; then
    echo 'Compile antes com ./gradlew :common:compileDebugKotlin :wear:compileGithubDebugKotlin' >&2
    exit 1
fi

version="$(awk -F'"' '/^kotlin *=/ {print $2; exit}' libs.toml)"
cache="${GRADLE_USER_HOME:-$HOME/.gradle}/caches/modules-2/files-2.1/org.jetbrains.kotlin/kotlin-stdlib"
stdlib="$(find "$cache/$version" -name "kotlin-stdlib-$version.jar" -print -quit)"
if [[ -z "$stdlib" ]]; then
    echo "A biblioteca do Kotlin $version está ausente no cache do Gradle." >&2
    exit 1
fi

mkdir -p "$out"
classpath="$common:$wear:$stdlib:$out"
javac -encoding UTF-8 -cp "$classpath" -d "$out" \
    "$here/SyncExercise.java" "$here/FontCopyAllocation.java" "$here/LyricsProbeAllocation.java"
java -cp "$classpath" SyncExercise
java -Xms48m -Xmx112m -cp "$classpath" FontCopyAllocation "$out"
java -Xms48m -Xmx112m -cp "$classpath" LyricsProbeAllocation
