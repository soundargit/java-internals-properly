#!/usr/bin/env bash
# Runs the same AllocationChurn load under Serial, Parallel, G1 and ZGC and prints, for each,
# how many pauses there were, the p99 and the maximum, read from its GC log.
# Pauses are what -Xlog:gc,gc+phases reports as "Pause ...". ZGC's pauses are its short stop-the-world
# phases; its work happens concurrently and costs CPU instead.
#
#   mvn -q -pl part-07-choosing-a-gc package -DskipTests
#   bash part-07-choosing-a-gc/scripts/compare-collectors.sh [seconds]
set -euo pipefail
seconds=${1:-10}
cp=part-07-choosing-a-gc/target/classes
work=$(mktemp -d)
for gc in Serial Parallel G1 Z; do
  log="$work/$gc.log"
  java -Xms512m -Xmx512m -XX:+Use${gc}GC -Xlog:gc,gc+phases:file="$log" -cp "$cp" properly.part07.AllocationChurn "$seconds" >/dev/null
  # Lines look like: [1.234s][info][gc] GC(12) Pause Young (Normal) (G1 Evacuation Pause) 120M->20M(512M) 3.456ms
  grep -o 'Pause.*[0-9.]*ms$' "$log" | grep -o '[0-9.]*ms$' | tr -d 'ms' | sort -n > "$work/$gc.pauses" || true
  n=$(wc -l < "$work/$gc.pauses")
  if [ "$n" -eq 0 ]; then printf '%-9s no pauses logged\n' "$gc"; continue; fi
  p99=$(awk -v n="$n" 'NR==int(n*0.99+0.999){print; exit}' "$work/$gc.pauses")
  max=$(tail -1 "$work/$gc.pauses")
  printf '%-9s pauses=%5d  p99=%8.3f ms  max=%8.3f ms\n' "$gc" "$n" "$p99" "$max"
done
rm -rf "$work"
