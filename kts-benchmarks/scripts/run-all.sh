#!/usr/bin/env bash
# Runs every implementation of the benchmarks one after the other and writes results/<implementation>.jsonl and
# results/machine.json, which the website reads (www/www-kts in the Macrofocus repository).
#
#   scripts/run-all.sh [rounds]        (default 5; the data in data/, see scripts/prepare-data.py)
#
# Needs a Python with polars, polars-st, shapely and numpy in $PYTHON (default python3).
set -euo pipefail
cd "$(dirname "$0")/.."
ROUNDS="${1:-5}"
DATA="$PWD/data"
PYTHON="${PYTHON:-python3}"
OUT="$PWD/results"
mkdir -p "$OUT"
for f in admin1.tsv admin0.tsv points.tsv; do
  [[ -f "$DATA/$f" ]] || { echo "Missing $DATA/$f: run scripts/prepare-data.py $DATA" >&2; exit 1; }
done

(cd .. && ./gradlew -q :kts-benchmarks:jvmJar :kts-benchmarks:jsProductionExecutableCompileSync \
  :kts-benchmarks:wasmJsProductionExecutableCompileSync :kts-benchmarks:linkReleaseExecutableMacosArm64)
NODE="${NODE:-$(ls -d "$HOME"/.gradle/nodejs/node-v*/bin/node 2>/dev/null | sort -V | tail -1)}"
NODE="${NODE:-node}"

only_json() { grep '^{' || true; }

echo "JVM: KTS" >&2
(cd .. && ./gradlew -q :kts-benchmarks:benchmarkKtsJvm -Pkts.benchmark.rounds="$ROUNDS" -Pkts.benchmark.data="$DATA") | only_json > "$OUT/kts-jvm.jsonl"
echo "JVM: JTS" >&2
(cd .. && ./gradlew -q :kts-benchmarks:benchmarkJts -Pkts.benchmark.rounds="$ROUNDS" -Pkts.benchmark.data="$DATA") | only_json > "$OUT/jts-jvm.jsonl"
echo "Kotlin/JS" >&2
(cd build/compileSync/js/main/productionExecutable/kotlin && "$NODE" --max-old-space-size=8192 kts-kts-benchmarks.js "$DATA" "KTS (Kotlin/JS)" all "$ROUNDS") | only_json > "$OUT/kts-js.jsonl"
echo "Kotlin/Wasm" >&2
(cd build/compileSync/wasmJs/main/productionExecutable/optimized && "$NODE" --max-old-space-size=8192 kts-kts-benchmarks.mjs "$DATA" "KTS (Kotlin/Wasm)" all "$ROUNDS") | only_json > "$OUT/kts-wasm.jsonl"
echo "Kotlin/Native" >&2
build/bin/macosArm64/releaseExecutable/kts-benchmarks.kexe "$DATA" "KTS (Kotlin/Native)" all "$ROUNDS" | only_json > "$OUT/kts-native.jsonl"
echo "polars-st (all threads)" >&2
"$PYTHON" -I scripts/python_benchmarks.py "$DATA" polars "$ROUNDS" > "$OUT/polars-st.jsonl"
echo "polars-st (1 thread)" >&2
POLARS_MAX_THREADS=1 "$PYTHON" -I scripts/python_benchmarks.py "$DATA" polars "$ROUNDS" > "$OUT/polars-st-1.jsonl"
echo "Shapely" >&2
"$PYTHON" -I scripts/python_benchmarks.py "$DATA" shapely "$ROUNDS" > "$OUT/shapely.jsonl"

cat > "$OUT/machine.json" <<JSON
{"date": "$(date +%Y-%m-%d)", "cpu": "$(sysctl -n machdep.cpu.brand_string 2>/dev/null || uname -m)", "cores": $(sysctl -n hw.ncpu 2>/dev/null || nproc), "memoryGb": $(( $(sysctl -n hw.memsize 2>/dev/null || echo 0) / 1073741824 )), "os": "$(sw_vers -productName 2>/dev/null || uname -s) $(sw_vers -productVersion 2>/dev/null || uname -r)", "rounds": $ROUNDS, "kts": "$(grep '^version' ../kts-core/build.gradle.kts | cut -d'"' -f2)"}
JSON
echo "Results in $OUT" >&2
