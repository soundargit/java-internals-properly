#!/usr/bin/env bash
# Part 8 for real: a container with a 512 MB memory limit and a 256 MB heap, committed and
# touched up front (-Xms = -Xmx with AlwaysPreTouch), the way a busy service's heap ends up
# counted by the kernel even when "heap used" looks calm. Direct buffers
# grow outside the heap with no MaxDirectMemorySize, so the JVM thinks it may use another
# 256 MB. The kernel kills the container first: exit code 137, OOMKilled=true, and no
# OutOfMemoryError in the logs. Then the same run with -XX:MaxDirectMemorySize=96m, where the
# JVM refuses the allocation itself and says so.
#
#   mvn -q -pl part-08-oomkilled-healthy-heap package -DskipTests
#   bash part-08-oomkilled-healthy-heap/docker/oomkill-demo.sh
set -uo pipefail
cd "$(dirname "$0")/.."
docker build -q -t part08-demo -f docker/Dockerfile . >/dev/null

echo "== 512 MB container, -Xmx256m, no MaxDirectMemorySize"
docker rm -f part08-oom >/dev/null 2>&1
docker run --name part08-oom --memory=512m --memory-swap=512m part08-demo \
  -Xmx256m -Xms256m -XX:+AlwaysPreTouch properly.part08.OffHeapGrowth 40
echo "exit code: $(docker inspect part08-oom --format '{{.State.ExitCode}}')"
echo "OOMKilled: $(docker inspect part08-oom --format '{{.State.OOMKilled}}')"
echo "OutOfMemoryError in the logs: $(docker logs part08-oom 2>&1 | grep -c OutOfMemoryError)"
docker rm part08-oom >/dev/null

echo
echo "== same container, -XX:MaxDirectMemorySize=96m"
docker run --rm --memory=512m --memory-swap=512m part08-demo \
  -Xmx256m -Xms256m -XX:+AlwaysPreTouch -XX:MaxDirectMemorySize=96m properly.part08.OffHeapGrowth 40 2>&1 \
  | grep -E 't=|OutOfMemoryError' | tail -3
