# Part 7: choosing a garbage collector

Code for **[Which Garbage Collector Is Your Java Service Running? Probably Not the One You Think](https://medium.com/@contactsogi/java-internals-part-7-choosing-a-java-garbage-collector-in-2026-g1-zgc-parallel-or-shenandoah-dd6c9f9dc0b7)**.

## Build

```bash
mvn -q -pl part-07-choosing-a-gc package -DskipTests
```

## Experiments

```bash
java -cp part-07-choosing-a-gc/target/classes properly.part07.WhichGc
java -XX:ActiveProcessorCount=1 -cp part-07-choosing-a-gc/target/classes properly.part07.WhichGc
bash part-07-choosing-a-gc/scripts/compare-collectors.sh 5
```

`WhichGc` prints the collector the JVM picked and the heap size it chose. `compare-collectors.sh` runs the same allocation load under each collector with a 512 MB heap. On JDK 21 (2 CPUs) it printed:

```
Serial    pauses=  197  p99=  41.329 ms  max=  48.992 ms
Parallel  pauses=  214  p99=  22.698 ms  max=  24.077 ms
G1        pauses=  682  p99=  12.495 ms  max=  15.473 ms
Z         pauses=  291  p99=   0.023 ms  max=   0.028 ms
```

ZGC's pauses are its short stop-the-world phases. Its real work runs concurrently and costs CPU instead, which a pause count doesn't show.

## The memory half of the default rule needs a container

Up to Java 26 the JVM picks Serial with 1 CPU **or** under 1,792 MB of memory. The CPU half can be tested with `-XX:ActiveProcessorCount=1`. The memory half can't be: `-XX:MaxRAM` sizes the heap but doesn't change the machine's physical memory, which is what the rule reads. The [containers workflow](../.github/workflows/containers.yml) runs `WhichGc` in 1 GB and 2 GB containers on JDK 21 and 25 and checks for Serial and G1.

## Tests

`CollectorChoiceTest`, each in a child JVM:

- One CPU gets Serial up to Java 26.
- `MaxRAM` doesn't make the machine count as small.
- `MaxRAMPercentage=70` of 1 GB gives a heap of about 718 MB.
- Every collector can be chosen explicitly.
- G1's pause goal defaults to 200 ms.
- `-XX:+ZGenerational` is ignored with a warning on Java 24 and 25, and from Java 26 (JDK-8369983) the JVM refuses to start: "Unrecognized VM option 'ZGenerational'".
- `-XX:+UseConcMarkSweepGC` is an unrecognised option.
