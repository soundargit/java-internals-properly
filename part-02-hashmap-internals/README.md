# Part 2: HashMap internals

Code for **[What Really Happens When You Call HashMap.put()](https://medium.com/@contactsogi/inside-javas-hashmap-what-really-happens-when-you-call-put-b1b7498fd3d1)**.

The article explains the numbers 16, 0.75, 8, 64 and 6. This module shows them, by reading `HashMap`'s private bucket table while you add entries.

## Build

```bash
mvn -q -pl part-02-hashmap-internals package -DskipTests
```

## Experiments

`HashMapInspector` reads OpenJDK's private `HashMap` fields by reflection, so these need `--add-opens`:

```bash
java --add-opens java.base/java.util=ALL-UNNAMED \
     -cp part-02-hashmap-internals/target/classes properly.part02.PutWalkthrough
java -cp part-02-hashmap-internals/target/classes properly.part02.UnsafeSharedHashMap
```

`PutWalkthrough` on JDK 21 printed:

```
== Step 1: spread the hash
12 keys whose hash codes differ only above bit 16: without the spread they would all use bucket 0;
with it, they occupy 12 of 16 buckets

== Step 4: long chains turn into trees (8 in a bucket, 64+ buckets)
   8 colliding keys:  16 buckets, bucket 10 is a list of 8
   9 colliding keys:  32 buckets, bucket 10 is a list of 9
  10 colliding keys:  64 buckets, bucket 42 is a list of 10
  11 colliding keys:  64 buckets, bucket 42 is a tree of 11

== Step 5: resizing at 75% full, each entry stays or moves by the old capacity
  after   1 entries:  16 buckets
  after  13 entries:  32 buckets
  after  25 entries:  64 buckets
  after  49 entries: 128 buckets
  after  97 entries: 256 buckets
  key 3 and key 19 at 16 buckets: 3 and 3; at 32 buckets: 3 and 19
  100 entries: HashMap.newHashMap(100) -> 256 buckets, no resize; new HashMap<>(100) -> 256 buckets after 1 resize(s)

== The bug: mutating a key after it was stored
  contains: false, remove: false, size: 1
```

Step 4 shows both halves of the treeify rule. The ninth and tenth colliding keys make the map *resize* (16 to 32 to 64), because the table is under 64 buckets. Only the eleventh, with 64 buckets, turns the chain into a tree.

`UnsafeSharedHashMap` had four threads put 100,000 distinct keys into one `HashMap`. Three runs kept 95,411, 94,637 and 96,179 entries. A `ConcurrentHashMap` kept all 100,000.

## Benchmarks (JMH)

```bash
java -jar part-02-hashmap-internals/target/benchmarks.jar CollisionBenchmark
```

This compares a lookup among well-spread keys, among 1,000 colliding keys that are `Comparable`, and among 1,000 colliding keys that aren't. That's the article's caveat that a tree bin works best with `Comparable` keys.

## Tests

`HashMapInternalsTest` checks every mechanic against the real table:

- the spread
- power-of-two capacity
- the resize points
- the stay-or-move-by-old-capacity split
- `newHashMap` against the constructor
- treeify on the ninth entry once there are 64 buckets (a resize below that)
- a resize split turning the half with 6 or fewer entries back into a list
- the stranded mutable key
- the null key in bucket 0

`UnsafeSharingTest` shows shared writes losing entries (up to five attempts) and `ConcurrentHashMap` keeping them all.

These tests read implementation details, not API. They hold for OpenJDK 8 to 25, and CI will flag it if a future JDK changes them.
