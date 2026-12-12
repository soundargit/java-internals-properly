# Part 3: ConcurrentHashMap

Code for **[ConcurrentHashMap Is Thread-Safe. Your Code Using It Probably Isn't.](https://medium.com/@contactsogi/concurrenthashmap-explained-how-it-stays-thread-safe-and-the-bug-it-cant-fix-for-you-128941369aef)**.

The claim: each `ConcurrentHashMap` call is atomic, but a sequence of calls isn't. Use `merge`, `computeIfAbsent` and `putIfAbsent`, keep their functions short, and never touch the map from inside them.

## Build

```bash
mvn -q -pl part-03-concurrenthashmap package -DskipTests
```

## Experiments

```bash
java -cp part-03-concurrenthashmap/target/classes properly.part03.CheckThenAct
java -cp part-03-concurrenthashmap/target/classes properly.part03.MapRules
```

Output on JDK 21:

```
containsKey then put, 4 threads: the loader ran 4 times
computeIfAbsent, 4 threads:      the loader ran 1 time(s)
get then put, 4 threads x 100,000:  count = 202,470 (expected 400,000)
merge, 4 threads x 100,000:         count = 400,000
LongAdder value, 4 threads x 100,000: count = 400,000

put(null, v): NullPointerException
put(k, null): NullPointerException
HashMap: changing the map while iterating -> ConcurrentModificationException
ConcurrentHashMap: no exception; the iterator saw 12 keys while the map grew to 15
updating the map inside computeIfAbsent: IllegalStateException: Recursive update
```

The loader in `CheckThenAct` takes 50 ms, like a database call. All four threads saw the key missing before any of them stored it, so the expensive load ran four times.

The iterator line shows what "weakly consistent" means. It neither failed nor gave a snapshot: it saw some of the keys added while it ran, and not others.

## Tests

- `ConcurrentHashMapTest`:
  - `computeIfAbsent` loads once.
  - `merge` and a `LongAdder` value lose nothing.
  - `putIfAbsent` keeps the first value.
  - Nulls are rejected.
  - Iterators don't throw.
  - A nested update inside `computeIfAbsent` throws `IllegalStateException: Recursive update`.
  - A transfer under one lock always shows the right total.
- `RaceReproductionTest`: the broken sequences break. Check-then-act loads twice, get-then-put loses increments, and a transfer built from two atomic `merge` calls lets a reader see money in flight ("atomic per key, not across keys"). Each makes up to five attempts and is skipped on one core.
