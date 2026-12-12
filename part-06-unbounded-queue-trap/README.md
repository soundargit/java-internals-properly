# Part 6: the unbounded-queue trap

Code for **[Green Dashboards, Zero Errors, and a Java Service About to Fall Over](https://medium.com/@contactsogi/java-internals-part-6-the-unbounded-queue-trap-how-a-java-thread-pool-hides-overload-until-it-4275e527b862)**.

## Build

```bash
mvn -q -pl part-06-unbounded-queue-trap package -DskipTests
```

## Experiment

```bash
java -Xmx256m -cp part-06-unbounded-queue-trap/target/classes properly.part06.OverloadSimulation
```

The article's scenario: 8 workers, a downstream that slowed to 500 ms, and 160 requests a second. On JDK 21:

```
newFixedThreadPool(8)        t= 1s  queued=  144  threads=8  rejected=    0  heap used=  11 MB
...
newFixedThreadPool(8)        t=10s  queued= 1440  threads=8  rejected=    0  heap used= 102 MB
newFixedThreadPool(8)        a task submitted now waits about 90,000 ms before it starts

bounded queue of 16, abort   t=10s  queued=   16  threads=8  rejected= 1424  heap used=  11 MB
bounded queue of 16, abort   a task submitted now waits about 1,000 ms before it starts

core 8, max 64, unbounded    t= 3s  queued=  432  threads=8  rejected=    0
```

About 144 tasks a second pile up, the heap grows, nothing fails, and a new request would wait 90 seconds. The bounded queue turns the same overload into rejections you can see. With an unbounded queue, a maximum of 64 threads is never used.

## Tests

`ThreadPoolDecisionTest` checks the decision order with tasks that block on a latch:

- new thread up to core, then queue, then extra threads up to max, then reject
- an unbounded queue never grows past core
- `newFixedThreadPool` has an unbounded queue and `newCachedThreadPool` unbounded threads
- `CallerRunsPolicy` runs the task on the caller
- `DiscardOldestPolicy` drops the oldest queued task silently
- the article's pool names its threads and counts rejections

`Pools` holds the copy-paste pool and the saturation metrics.
