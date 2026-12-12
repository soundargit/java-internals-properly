# Part 4: volatile and happens-before

Code for **[volatile Is Half the Answer. Here's the Half That Breaks Production.](https://medium.com/@contactsogi/java-internals-part-4-javas-volatile-keyword-what-it-guarantees-what-it-doesn-t-and-why-076075fc850c)**.

The claim: `volatile` gives visibility and ordering, not atomicity. A volatile write publishes everything written before it. Double-checked locking needs `volatile`; the holder idiom doesn't need anything.

## Build

```bash
mvn -q -pl part-04-volatile-happens-before package -DskipTests
```

## Experiments

| Class | What it shows |
|---|---|
| `StopFlag` | The loop that never ends: a plain boolean the JIT reads once |
| `Publication` | A volatile flag publishing a plain field: the reader always sees 42 |
| `Atomicity` | `volatile ++` losing updates, atomics that don't, and 64-bit tearing |
| `Singletons` | Double-checked locking, the holder idiom and an enum singleton |

```bash
java -cp part-04-volatile-happens-before/target/classes properly.part04.StopFlag
java -Xint -cp part-04-volatile-happens-before/target/classes properly.part04.StopFlag
java -cp part-04-volatile-happens-before/target/classes properly.part04.Publication
java -cp part-04-volatile-happens-before/target/classes properly.part04.Atomicity
```

`StopFlag` printed the same result in every run on JDK 21 and JDK 25:

```
plain boolean:    still running 2 s after stop()
volatile boolean: stopped
```

With `-Xint` (interpreter only, no JIT) both loops stop. That's the article's point: once the JIT compiles the loop, it may read `running` once and never again. The code is wrong either way; the JIT just makes it visible.

`Atomicity` printed:

```
volatile int ++, 4 threads x 1M: 1,936,905 (expected 4,000,000)
AtomicInteger, 4 threads x 1M:   4,000,000
AtomicIntegerArray, 4 threads x 1M over 16 elements: 4,000,000
torn reads of a plain long in 100M reads:    0 (allowed by the JLS; rare on 64-bit JVMs)
torn reads of a volatile long in 100M reads: 0 (never allowed)
```

The plain-long result matches the article: the JLS allows a non-volatile `long` to tear, but a 64-bit JVM on modern hardware doesn't do it in practice.

## What isn't here

The half-built object that escapes from double-checked locking *without* `volatile` is real, but it's rare enough on x86 that a plain harness won't catch it. It needs a tool like jcstress (see Part 20's module). This module tests that the correct versions are correct.

## Tests

- `VolatileTest`:
  - A volatile flag stops the loop.
  - A volatile write publishes earlier plain writes (2,000 hand-offs, 0 stale).
  - Double-checked locking and the holder idiom each build exactly one fully built instance across threads.
  - The holder isn't initialised until first use.
  - Atomics are exact.
  - A volatile `long` never tears.
- `RaceReproductionTest`: `volatile ++` loses updates (up to five attempts).

The plain-boolean hang isn't a test. It depends on the JIT, and a stuck thread would burn a CPU for the rest of the run.
