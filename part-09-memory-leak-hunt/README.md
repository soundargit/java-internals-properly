# Part 9: hunting a memory leak

Code for **[Your Weekly Restart Is Hiding a Memory Leak](https://medium.com/@contactsogi/hunting-a-java-memory-leak-in-production-from-gc-logs-to-the-line-of-code-2d34d397352e)**.

## Build

```bash
mvn -q -pl part-09-memory-leak-hunt package -DskipTests
```

## Experiment

```bash
java -cp part-09-memory-leak-hunt/target/classes properly.part09.LeakHunt
```

Step 2 of the article on a live leak: a session cache nobody evicts, two class histograms (`jcmd GC.class_histogram`), and what grew between them. On JDK 21:

```
Grew between the two histograms (instances):
   +20,446  [B
   +10,446  java.lang.String
   +10,000  properly.part09.SessionCache$Session
    +9,997  java.util.concurrent.ConcurrentHashMap$Node
Cache size: 12000 entries, none of them ever removed.
```

This is the article's pop quiz in practice. `byte[]` and `String` top the list, but they're the cache's contents, not the cause. `Session` grew by exactly the 10,000 requests served, and a heap dump's path to GC roots leads from it to the static map holding it.

## Tests

`LeakHuntTest`:

- Two histograms show the leaking class growing by exactly the leaked count.
- The bounded LRU cache stays at its limit and evicts the least recently used entry.
- `HotSpotDiagnosticMXBean.dumpHeap` writes a real HPROF file (step 3).
