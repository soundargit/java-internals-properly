# Part 14: dumps from locked-down Kubernetes pods

Code for **[No Shell, No jcmd: Getting Dumps Out of a Locked-Down Kubernetes Pod](https://medium.com/@contactsogi/no-jcmd-in-the-pod-thread-and-heap-dumps-from-locked-down-kubernetes-containers-cf2fa3122c06)**.

## Build

```bash
mvn -q -pl part-14-kubernetes-dumps package -DskipTests
```

## Route 1: the app serves its own dumps

`OrdersApp` stands in for a service, with dump endpoints like Spring Boot Actuator's:

```bash
java -cp part-14-kubernetes-dumps/target/classes properly.part14.OrdersApp
curl localhost:8081/threaddump              # classic dump: platform threads only
curl localhost:8081/threads.json            # new-style dump: includes virtual threads
curl -o heap.hprof.gz localhost:8081/heapdump
```

Keep the management port inside the cluster: a heap dump contains secrets and customer data.

## On a real cluster

`k8s/kind-demo.sh` builds a distroless image (no shell, no tar, no jcmd), runs it as a pod on a kind cluster, and walks the article's routes:

1. `kubectl exec ... jcmd` fails: the executable isn't in the image.
2. Route 1 through `kubectl port-forward`.
3. Route 2: `kubectl debug --image=eclipse-temurin:21-jdk --target=app` runs `jcmd 1 Thread.print` and `Thread.dump_to_file` from an ephemeral container, and `kubectl cp -c debugger` copies the files out of it.

The [containers workflow](../.github/workflows/containers.yml) runs this on GitHub.

## Tests

`DumpEndpointsTest`:

- The classic dump misses parked virtual threads.
- The JSON dump includes them.
- The heap dump comes back as a gzipped HPROF file.
