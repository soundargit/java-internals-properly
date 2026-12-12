# Part 13: ArrayList vs LinkedList

Code for **[LinkedList's O(1) Insert Is 20 Times Slower Than ArrayList](https://medium.com/@contactsogi/arraylist-vs-linkedlist-why-the-o-1-insert-is-twenty-times-slower-47497e67cabd)**.

The claim: `LinkedList`'s O(1) insert costs O(n) to find the position, and its scattered nodes make iteration slow. `ArrayList` wins almost everywhere; `ArrayDeque` is the queue; `LinkedList` wins only when you edit through a `ListIterator`.

## Build

```bash
mvn -q -pl part-13-arraylist-vs-linkedlist package -DskipTests
```

## Experiments

| Class | What it shows |
|---|---|
| `ListHarness` | The article's measurements: iterate, middle inserts, queues, `removeFirst`, `removeIf` |
| `ListSizes` | Exact bytes per element from `jcmd GC.class_histogram` (needs `jcmd` on the PATH) |

```bash
java -Xmx2g -XX:+UseParallelGC -cp part-13-arraylist-vs-linkedlist/target/classes properly.part13.ListHarness
java -cp part-13-arraylist-vs-linkedlist/target/classes properly.part13.ListSizes linked
java -cp part-13-arraylist-vs-linkedlist/target/classes properly.part13.ListSizes array
```

`ListHarness` takes a few minutes, mostly in the `LinkedList.add(index, x)` runs. A run on JDK 21 (2 vCPUs, Parallel GC, 2 GB heap) printed:

```
== Iterate and sum 1,000,000 elements
int[] (primitives, contiguous)                             0.13 ms
ArrayList<Integer>                                         0.88 ms
LinkedList<Integer> (nodes allocated in order)             3.44 ms
LinkedList<Integer> (values scattered on the heap)         9.63 ms
== Insert 20,000 elements in the middle of a 100,000-element list
ArrayList.add(size/2, x)                                 105.35 ms
LinkedList.add(size/2, x)  (walks to the index)         2139.66 ms
LinkedList via a ListIterator at the middle                0.86 ms
== Queue: offer then poll 1,000,000 elements
ArrayDeque                                                 6.65 ms
LinkedList                                                 9.62 ms
== Removing from the front of an ArrayList (SequencedCollection, Java 21)
ArrayList.removeFirst() x 50,000                         108.32 ms
== Removing half of a 200,000-element ArrayList
removeIf(predicate)                                        0.83 ms
remove(i) in a loop                                      456.68 ms
```

`ListSizes` should show exactly 24 bytes per `LinkedList$Node`, about 5 MB of `Object[]` for the `ArrayList`, and 16 bytes per `Integer` in both.

The "scattered" list depends on the garbage collector having copied the `Integer` objects in shuffled order (see the comment on `scatteredLinkedList`). With a different collector or heap size the gap can shrink.

## Benchmarks (JMH)

```bash
java -jar part-13-arraylist-vs-linkedlist/target/benchmarks.jar IterateBenchmark
java -jar part-13-arraylist-vs-linkedlist/target/benchmarks.jar MiddleInsertBenchmark
```

## Tests

`CollectionBehaviourTest` checks the facts behind the advice: `removeIf` removes exactly what a `remove(i)` loop does, `ListIterator.add` inserts at the cursor without revisiting the new element, `ArrayDeque` rejects `null` (and `LinkedList` doesn't), and `ArrayList` has the Java 21 `SequencedCollection` methods.
