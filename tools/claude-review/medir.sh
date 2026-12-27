#!/usr/bin/env bash
# Mede a cópia das preferências para o relógio com as classes já compiladas neste diretório.
# Com o caminho de outra cópia do projeto, compilada antes das mudanças, repete a medição com ela
# e compara os dois interpretadores de letras:
#   bash tools/claude-review/medir.sh [outra cópia do projeto]
set -euo pipefail

here="$(cd "$(dirname "$0")" && pwd)"
cd "$here/../.."
[[ -n "${JAVA_HOME:-}" ]] && PATH="$JAVA_HOME/bin:$PATH"
mobile=mobile/build/tmp/kotlin-classes/githubDebug
common=common/build/tmp/kotlin-classes/debug
# As constantes dos recursos, que as listas de layouts citam.
resources=common/build/intermediates/compile_and_runtime_not_namespaced_r_class_jar/debugUnitTest/generateDebugUnitTestStubRFile/R.jar
out=build/claude-review
if [[ ! -f "$mobile/com/svartifoss/snfell/WatchPreferenceSyncCoordinatorKt.class" || ! -f "$resources" ]]; then
    echo 'Compile antes com ./gradlew :mobile:compileGithubDebugKotlin :common:compileDebugUnitTestKotlin' >&2
    exit 1
fi

version="$(awk -F'"' '/^kotlin *=/ {print $2; exit}' libs.toml)"
stdlib="$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches/modules-2/files-2.1/org.jetbrains.kotlin/kotlin-stdlib/$version" \
    -name "kotlin-stdlib-$version.jar" -print -quit)"
sdk="$(sed -n 's/^sdk.dir=//p' local.properties)"
utils=wearutils/build
libraries="$utils/tmp/kotlin-classes/debug:$utils/intermediates/javac/debug/compileDebugJavaWithJavac/classes"
libraries+=":$stdlib:$sdk/platforms/android-36/android.jar"

mkdir -p "$out"
python3 - "$out/preferencias.tsv" <<'PYTHON'
import json, sys
stored = json.load(open('mobile/src/main/res/raw/default_config.json'))['preferences']
with open(sys.argv[1], 'w') as file:
    for key, entry in stored.items():
        value = entry['value']
        file.write(f"{key}\t{entry['type']}\t{str(value).lower() if isinstance(value, bool) else value}\n")
PYTHON
javac -encoding UTF-8 -cp "$mobile:$common:$libraries" -d "$out" \
    "$here/SnapshotCost.java" "$here/RetiredValuesCost.java" "$here/LyricsParserComparison.java"

if [[ -n "${1:-}" ]]; then
    echo 'Antes'
    java -cp "$out:$1/$mobile:$1/$common:$1/$resources:$libraries" SnapshotCost "$out/preferencias.tsv"
fi
echo 'Agora'
java -cp "$out:$mobile:$common:$resources:$libraries" SnapshotCost "$out/preferencias.tsv"

echo 'Busca de valores antigos na abertura do app, mediana de 9 processos novos para cada versão'
for _ in 1 2 3 4 5 6 7 8 9; do
    for version in before after; do
        java -cp "$out:$common:$resources:$libraries" RetiredValuesCost "$out/preferencias.tsv" "$version"
    done
done | python3 -c '
import statistics, sys
runs = {}
for line in sys.stdin:
    version, *numbers = line.split()
    runs.setdefault(version, []).append([float(number) for number in numbers])
for version, name in (("before", "antes"), ("after", "agora")):
    time, size, found = (statistics.median(column) for column in zip(*runs[version]))
    print(f"  {name}: {time:.1f} ms de CPU, {size:,.0f} bytes, {found:.0f} chaves encontradas")
'
if [[ -n "${1:-}" ]]; then
    java -cp "$out" LyricsParserComparison "$1/$common" "$common" "$stdlib" 400000
fi
