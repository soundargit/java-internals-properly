# Part 1: virtual threads

Code for **[Virtual Threads Won't Save You From These Four Problems](https://medium.com/@contactsogi/java-virtual-threads-what-they-fix-and-four-things-they-dont-314bbffc3a9d)**.

The claim: virtual threads make waiting cheap, not faster. Never pool them; put limits back with a Semaphore. Blocking inside `synchronized` pinned the carrier on Java 21 to 23, and stopped pinning from Java 24 (JEP 491).

## Build

```bash
mvn -q -pl part-01-virtual-threads package -DskipTests
```

## Experiments

```bash
java -cp part-01-virtual-threads/target/classes properly.part01.CheapWaiting
java -Djdk.virtualThreadScheduler.parallelism=2 -cp part-01-virtual-threads/target/classes properly.part01.Pinning
```

`CheapWaiting` on JDK 21 (2 CPUs):

```
10,000 x 100 ms waits, 200 platform threads:  5,063 ms
10,000 x 100 ms waits, virtual threads:         245 ms
```

That's Little's Law: 200 threads with 100 ms each can't do more than 2,000 tasks a second. CPU-bound work runs the same on both kinds of thread.

`Pinning` with 2 carrier threads:

```
Java 21:
jdk.VirtualThreadPinned events, 10 threads waiting inside synchronized: 10
jdk.VirtualThreadPinned events, 10 threads waiting inside ReentrantLock: 0
100 threads x 100 ms wait inside synchronized:  5,016 ms
100 threads x 100 ms wait inside ReentrantLock: 102 ms

Java 25:
jdk.VirtualThreadPinned events, 10 threads waiting inside synchronized: 0
jdk.VirtualThreadPinned events, 10 threads waiting inside ReentrantLock: 0
100 threads x 100 ms wait inside synchronized:  105 ms
100 threads x 100 ms wait inside ReentrantLock: 105 ms
```

On Java 21 each pinned thread holds a carrier for its whole wait, so 100 waits run two at a time. On Java 25 they all wait at once.

## Tests

`VirtualThreadTest`:

- Ten thousand virtual threads can wait at the same time (more than a 200-thread pool ever could).
- Virtual threads are daemons.
- `synchronized` raises `jdk.VirtualThreadPinned` before Java 24 and not from 24 on.
- `ReentrantLock` never pins.
- A `Semaphore` bulkhead never lets more than 20 threads reach the resource.
