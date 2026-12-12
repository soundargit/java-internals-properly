# Part 8: OOMKilled with a healthy heap

Code for **[Kubernetes Killed Your Java Pod. The Heap Was Fine.](https://medium.com/@contactsogi/oom-killed-with-a-healthy-heap-where-your-java-pods-memory-really-goes-aed2c4edc7c5)**.

## Build

```bash
mvn -q -pl part-08-oomkilled-healthy-heap package -DskipTests
```

## Experiments

```bash
java -Xmx256m -Xms256m -cp part-08-oomkilled-healthy-heap/target/classes properly.part08.OffHeapGrowth
java -Xmx256m -cp part-08-oomkilled-healthy-heap/target/classes properly.part08.DirectMemoryLimit
java -Xmx256m -XX:MaxDirectMemorySize=64m -cp part-08-oomkilled-healthy-heap/target/classes properly.part08.DirectMemoryLimit
java -XX:NativeMemoryTracking=summary -cp part-08-oomkilled-healthy-heap/target/classes properly.part08.NativeMemorySnapshot
```

`OffHeapGrowth` on JDK 21:

```
t= 1s  heap used=   2 MB  direct=   32 MB  process RSS=   74 MB
t= 2s  heap used=   2 MB  direct=   64 MB  process RSS=  107 MB
t= 3s  heap used=   2 MB  direct=   96 MB  process RSS=  139 MB
t= 4s  heap used=   2 MB  direct=  128 MB  process RSS=  171 MB
```

The heap graph stays flat while the process grows. `DirectMemoryLimit` shows the default: with `-Xmx256m` the JVM allows exactly 256 MB of direct buffers, and with `-XX:MaxDirectMemorySize=64m` it allows 64 MB. `NativeMemorySnapshot` shows where Native Memory Tracking puts them: under "Other".

## The OOM kill itself

`docker/oomkill-demo.sh` runs the article's incident in a 512 MB container with a 256 MB heap. The kernel kills the process (exit code 137, `OOMKilled=true`) with no `OutOfMemoryError` in the logs. With `-XX:MaxDirectMemorySize=96m` the JVM refuses the allocation itself and says why. The [containers workflow](../.github/workflows/containers.yml) runs it on GitHub and checks all four facts.

## Tests

`OffHeapTest`, in child JVMs:

- Direct memory defaults to the max heap.
- `MaxDirectMemorySize` caps it.
- NMT counts direct buffers under "Other".
- RSS grows by the new buffers while the heap barely moves.
