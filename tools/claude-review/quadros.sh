#!/usr/bin/env bash
# Conta os quadros que a barra do verso pede e quantas vezes ela é desenhada, com a função do app
# já compilada neste diretório e as bibliotecas que o Gradle baixou:
#   bash tools/claude-review/quadros.sh
set -euo pipefail

here="$(cd "$(dirname "$0")" && pwd)"
cd "$here/../.."
[[ -n "${JAVA_HOME:-}" ]] && PATH="$JAVA_HOME/bin:$PATH"
wear=wear/build/tmp/kotlin-classes/githubDebug
out=build/claude-review/quadros
cache="${GRADLE_USER_HOME:-$HOME/.gradle}/caches/modules-2/files-2.1"
if ! javap -cp "$wear" com.svartifoss.snfell.watch.view.DrawnProgressKt 2>/dev/null | grep -q rememberLineProgress; then
    echo 'Compile antes com ./gradlew :wear:compileGithubDebugKotlin' >&2
    exit 1
fi

newest() { find "$cache/$1" -name "$2" | grep -v sources | sort -V | tail -1; }
kotlin="$(awk -F'"' '/^kotlin *=/ {print $2; exit}' libs.toml)"
rm -rf "$out"
mkdir -p "$out/lib" "$out/classes" "$out/stubs/android/os" "$out/stubs/android/util"

libraries=""
for library in runtime/runtime runtime/runtime-annotation animation/animation-core \
        ui/ui ui/ui-util ui/ui-geometry ui/ui-graphics ui/ui-unit; do
    name="${library#*/}"
    unzip -p "$(newest "androidx.compose.${library%/*}/$name-android" "$name.aar")" classes.jar > "$out/lib/$name.jar"
    libraries+="$out/lib/$name.jar:"
done
libraries+="$(newest androidx.collection/collection-jvm '*.jar'):"
libraries+="$(newest org.jetbrains.kotlinx/kotlinx-coroutines-core-jvm '*.jar'):"
libraries+="$(newest "org.jetbrains.kotlin/kotlin-stdlib/$kotlin" '*.jar')"
sdk="$(sed -n 's/^sdk.dir=//p' local.properties)/platforms/android-36/android.jar"

# Fora do Android, estas duas classes só lançam exceção.
cat > "$out/stubs/android/os/Trace.java" <<'JAVA'
package android.os;
public final class Trace {
    public static void beginSection(String name) {}
    public static void endSection() {}
    public static boolean isEnabled() { return false; }
}
JAVA
cat > "$out/stubs/android/util/Log.java" <<'JAVA'
package android.util;
public final class Log {
    public static int e(String tag, String text) { System.err.println(text); return 0; }
    public static int e(String tag, String text, Throwable error) { error.printStackTrace(); return 0; }
    public static int w(String tag, String text) { return 0; }
}
JAVA
javac -d "$out/classes" "$out"/stubs/android/*/*.java

compiler="$(newest "org.jetbrains.kotlin/kotlin-compiler-embeddable/$kotlin" '*.jar')"
for part in kotlin-stdlib kotlin-script-runtime kotlin-daemon-embeddable; do
    compiler+=":$(newest "org.jetbrains.kotlin/$part/$kotlin" '*.jar')"
done
compiler+=":$(newest org.jetbrains.kotlin/kotlin-reflect '*.jar')"
compiler+=":$(newest org.jetbrains/annotations '*.jar')"
compiler+=":$(newest org.jetbrains.kotlinx/kotlinx-coroutines-core-jvm '*.jar')"
java -Xmx700m -XX:TieredStopAtLevel=1 -cp "$compiler" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler \
    -no-stdlib -no-reflect -nowarn -jvm-target 21 \
    -Xplugin="$(newest "org.jetbrains.kotlin/kotlin-compose-compiler-plugin-embeddable/$kotlin" '*.jar')" \
    -Xfriend-paths="$wear" -classpath "$wear:$libraries:$sdk" -d "$out/classes" "$here/LyricLineFrames.kt"

java -Xmx400m -Duser.language=pt -Duser.country=BR \
    -cp "$out/classes:$wear:$libraries:$sdk" LyricLineFramesKt
rm -rf "$out"
