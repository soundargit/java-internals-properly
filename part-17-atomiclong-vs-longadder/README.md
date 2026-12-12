# Part 17: AtomicLong vs LongAdder vs locks

Code for **[Your Lock-Free Counter Is Slowing You Down: AtomicLong vs LongAdder, Measured](https://medium.com/@contactsogi/atomiclong-vs-longadder-vs-locks-a-contended-counter-measured-d22a960d21d6)**.

The claim: single-thread benchmarks lie, contention is a cache-line problem, non-fair `ReentrantLock` beats a fair one by orders of magnitude, `LongAdder` stays flat under contention, and it pays for that on reads and with a `sum()` that isn't a snapshot.

## Build

```bash
mvn -q -pl part-17-atomiclong-vs-longadder package -DskipTests
```

## Experiments

| Class | What it shows |
|---|---|
| `CounterHarness` | The article's table: 4 counters at 1, 2, 4 and 8 threads, then the read cost |
| `FairnessHarness` | Non-fair vs fair `ReentrantLock` (Finding 3) |
| `BrokenCounters` | `volatile ++`, `set(get() + 1)`, and `LongAdder` used for IDs |

```bash
java -cp part-17-atomiclong-vs-longadder/target/classes properly.part17.CounterHarness
java -XX:-EliminateLocks -cp part-17-atomiclong-vs-longadder/target/classes properly.part17.CounterHarness
java -cp part-17-atomiclong-vs-longadder/target/classes properly.part17.FairnessHarness
java -cp part-17-atomiclong-vs-longadder/target/classes properly.part17.BrokenCounters
```

A run on JDK 21 (2 vCPUs) printed:

```
millions of increments per second (median of 7 runs)
1 thread(s): synchronized 140   ReentrantLock 47   AtomicLong 103   LongAdder 82
2 thread(s): synchronized 15   ReentrantLock 12   AtomicLong 30   LongAdder 170
4 thread(s): synchronized 12   ReentrantLock 35   AtomicLong 26   LongAdder 161
8 thread(s): synchronized 7   ReentrantLock 38   AtomicLong 24   LongAdder 162
read 10M times: LongAdder.sum() 37 ms, AtomicLong.get() 3 ms

4 threads x 500k: non-fair 75 ms (27 M/s), fair 14405 ms (0.1 M/s), fair/non-fair 191x

volatile long ++, 4 threads x 1M:        1,981,683 (expected 4,000,000)
AtomicLong set(get() + 1), 4 threads x 1M: 1,932,097 (expected 4,000,000)
LongAdder increment(); sum() as IDs:      21,389 duplicates in 1,000,000
AtomicLong incrementAndGet() as IDs:      0 duplicates in 1,000,000
```

Your numbers will differ; the shape should not. One caution: the races in `BrokenCounters` need the threads to really run at the same time. On a busy machine, the same program once printed `4,000,000` for `set(get() + 1)` and only 6 duplicate IDs, because the threads rarely overlapped. Run it on an idle machine with at least two cores.

## Benchmarks (JMH)

```bash
java -jar part-17-atomiclong-vs-longadder/target/benchmarks.jar CounterBenchmark -t 1
java -jar part-17-atomiclong-vs-longadder/target/benchmarks.jar CounterBenchmark -t 4
java -jar part-17-atomiclong-vs-longadder/target/benchmarks.jar CounterReadBenchmark
```

`CounterBenchmark` scores are operations per microsecond across all threads: 1 op/µs is 1 million increments per second.

## Tests

- `CounterCorrectnessTest`: every correct counter is exact under contention, `AtomicLong` IDs are unique, and the copy-paste kit's limiter, transfer and metrics classes keep their invariants.
- `RaceReproductionTest`: the three broken patterns really break. A race is allowed, not guaranteed, so each test makes up to five attempts and needs one to fail. These tests are skipped on a single-core machine.

`CounterKit` holds the article's copy-paste kit as real classes.
