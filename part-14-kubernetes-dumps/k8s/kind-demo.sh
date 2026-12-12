#!/usr/bin/env bash
# Part 14 on a real cluster (kind). Builds the distroless image, runs it as a pod, and walks the
# article's three routes:
#   1. kubectl exec ... jcmd fails: no jcmd in the image
#   2. Route 1, the app's own dump endpoint, through kubectl port-forward
#   3. Route 2, kubectl debug: an ephemeral container with a JDK, targeting the app container,
#      runs jcmd 1 Thread.print and Thread.dump_to_file, then kubectl cp copies the file out
#      of the debug container (which has tar)
#
# Needs docker, kind and kubectl. Run from the repository root after:
#   mvn -q -pl part-14-kubernetes-dumps package -DskipTests
set -euo pipefail
cd "$(dirname "$0")/.."

docker build -q -t orders:demo . >/dev/null
kind get clusters | grep -qx part14 || kind create cluster --name part14 --wait 120s
kind load docker-image orders:demo --name part14
kubectl delete pod orders --ignore-not-found --wait=true
kubectl apply -f k8s/orders-pod.yaml
kubectl wait --for=condition=Ready pod/orders --timeout=180s

echo "== 1. kubectl exec jcmd on a distroless image"
if kubectl exec orders -c app -- jcmd 1 Thread.print 2>&1 | tee /tmp/exec.txt; then
  echo "UNEXPECTED: jcmd ran inside the distroless image"; exit 1
fi
grep -q 'executable file not found' /tmp/exec.txt && echo "-> fails as the article says: no jcmd in the image"

echo "== 2. Route 1: the app's own dump endpoint"
kubectl port-forward pod/orders 18081:8081 >/dev/null 2>&1 &
pf=$!
sleep 3
curl -sf localhost:18081/threads.json | grep -o '"order-worker-0"' | head -1
kill $pf

echo "== 3. Route 2: kubectl debug with a JDK, targeting the app container"
kubectl debug orders --image=eclipse-temurin:21-jdk --target=app -c debugger --attach=false -- \
  bash -c 'jcmd 1 Thread.print > /tmp/dump1.txt && jcmd 1 Thread.dump_to_file -format=json /tmp/threads.json && echo dumped && sleep 300'
for i in $(seq 1 60); do
  kubectl logs orders -c debugger 2>/dev/null | grep -q dumped && break
  sleep 2
done
kubectl logs orders -c debugger
kubectl cp orders:/tmp/dump1.txt ./dump1.txt -c debugger
kubectl cp orders:/tmp/threads.json ./threads.json -c debugger
head -3 dump1.txt
grep -c '"order-worker-' threads.json | xargs echo "virtual threads in the JSON dump:"
rm -f dump1.txt threads.json
