# Part 5: deadlock, livelock and starvation

Code for **[Your Service Is Up but Not Responding: Deadlock, Livelock or Starvation?](https://medium.com/@contactsogi/java-internals-part-5-deadlock-livelock-and-starvation-in-java-how-to-recognise-each-one-and-e4038ebb544d)**.

## Build

```bash
mvn -q -pl part-05-deadlock-livelock-starvation package -DskipTests
```

## Experiments

| Class | What it shows |
|---|---|
| `DeadlockDetector` | A real deadlock (monitors and ReentrantLock), found from inside the JVM |
| `Starvation` | How often a waiter is overtaken on a non-fair lock vs a fair one |
| `VirtualThreadDump` | A classic thread dump misses parked virtual threads; the new dump doesn't |
| `Account` | The naive transfer, the lock-ordered fix and the tryLock-with-jitter fix |

```bash
java -cp part-05-deadlock-livelock-starvation/target/classes properly.part05.DeadlockDetector
java -cp part-05-deadlock-livelock-starvation/target/classes properly.part05.Starvation
java -cp part-05-deadlock-livelock-starvation/target/classes properly.part05.VirtualThreadDump
```

Output on JDK 21:

```
findDeadlockedThreads():        [transfer-monitor-A, transfer-monitor-B, transfer-lock-A, transfer-lock-B]
findMonitorDeadlockedThreads(): [transfer-monitor-A, transfer-monitor-B]

non-fair lock: the waiter was overtaken 1,233 times; fair lock: 2 times

classic dump (jstack, Thread.print) shows the parked virtual thread: false
new dump (Thread.dump_to_file) shows it:                            true
```

While `DeadlockDetector` waits, `jcmd <pid> Thread.print` reports "Found one Java-level deadlock" twice, once for each pair. The non-fair overtake count varies widely between runs (36 to 2,095 here); the fair lock stays at 2.

## Tests

`DeadlockTest`:

- `findDeadlockedThreads()` sees both deadlocks; the old `findMonitorDeadlockedThreads()` misses the ReentrantLock one.
- Lock-ordered transfers in both directions never deadlock and keep the total.
- tryLock with jitter completes every transfer.
- The new-style thread dump shows a parked virtual thread that the classic dump doesn't.

A livelock isn't a test: it depends on timing. The `Account.transferTryLock` comment explains why the random pause matters.
