#!/usr/bin/env bash
# Part 10, steps 1 and 2 from the command line: find the busiest thread of a JVM with top,
# then find its stack in a jcmd thread dump. Since JDK 18 (JDK-8268425) the nid in the dump is
# decimal and matches top's thread id directly; on JDK 17 and older, convert it to hex.
#
#   bash part-10-high-cpu/scripts/find-hot-thread.sh <pid>
set -euo pipefail
pid=${1:?usage: find-hot-thread.sh <pid>}

# Step 1: one batch iteration of top, threads mode, for this pid. Skip the header lines.
read -r tid cpu < <(top -H -b -n 1 -p "$pid" | awk 'NR>7 && $1 ~ /^[0-9]+$/ {print $1, $9; exit}')
echo "hottest thread: tid=$tid at ${cpu}% CPU"

# Step 2: match it to a stack.
jcmd "$pid" Thread.print > /tmp/dump-$pid.txt
java_major=$(jcmd "$pid" VM.version | awk -F'[ .]' '/JDK/ {for (i=1;i<=NF;i++) if ($i ~ /^[0-9]+$/) {print $i; exit}}')
if [ "${java_major:-18}" -ge 18 ]; then nid="nid=$tid"; else nid="nid=$(printf '0x%x' "$tid")"; fi
grep -A 12 " $nid " /tmp/dump-$pid.txt || echo "no thread with $nid in the dump (taken a moment later; try again)"
