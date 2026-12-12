# Part 12: the shared-pool trap

Code for **[One Blocking Call Can Stall Your Whole JVM: The Shared-Pool Trap](https://medium.com/@contactsogi/java-the-shared-pool-trap-how-parallel-streams-and-completablefuture-stall-your-whole-jvm-e1fe3f9aa722)**.

The claim: executor-less `CompletableFuture` methods and parallel streams share one small pool for the whole JVM. One job that blocks in it stalls unrelated work. Always pass an executor.

## Build

```bash
mvn -q -pl part-12-shared-pool-trap package -DskipTests
```

## Experiments

```bash
java -XX:ActiveProcessorCount=8 -cp part-12-shared-pool-trap/target/classes properly.part12.SharedPoolTrap
java -XX:ActiveProcessorCount=2 -cp part-12-shared-pool-trap/target/classes properly.part12.AsyncThreadName
```

`SharedPoolTrap` with 8 CPUs visible, on JDK 21:

```
availableProcessors=8, common pool parallelism=7
supplyAsync with no executor ran on: ForkJoinPool.commonPool-worker-1
while the export ran: parallel stream 3 ms (sum 332833500), supplyAsync on the common pool 900 ms, supplyAsync on its own executor 10 ms
the export itself took 2006 ms
```

These are the article's numbers. A trivial `supplyAsync` waited 900 ms for a free worker, while the same call on its own executor took 10 ms. The parallel stream didn't wait, because the calling thread runs the stream itself when the pool is busy.

`AsyncThreadName` with 2 CPUs (parallelism 1) shows the Java 25 change:

```
JDK 21: parallelism=1 thread=Thread-0                          (a new thread per task)
JDK 25: parallelism=1 thread=ForkJoinPool.commonPool-worker-1  (the common pool)
```

## Tests

`CommonPoolTest`:

- **Pool size:** parallelism is CPUs minus one, checked in child JVMs with 8, 4 and 2 CPUs.
- **The Java 25 change:** on 2 CPUs, `supplyAsync` gets a new thread before JDK 25 and a pool worker from 25 on.
- **The trap, without timing:** the test occupies every common-pool worker, then shows that `supplyAsync` waits, a parallel stream still finishes, and `supplyAsync` on its own executor runs at once. On a 2-CPU machine with JDK 24 or earlier this test is skipped, because there `supplyAsync` doesn't use the pool at all.
- **Timeouts:** `orTimeout` fails with `TimeoutException`; `completeOnTimeout` falls back.
- **The copy-paste kit:** `PricingCall` never lets more than 5 calls reach the downstream service, and times out.

`RaceReproductionTest` shows the `java.util.stream` docs' anti-pattern, `forEach(list::add)` from a parallel stream, giving wrong results. `toList()` is always right.
