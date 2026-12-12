package properly.part13;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Random;

/**
 * The hand-written harness behind the numbers in Part 13.
 *
 * <p>15 warm-up rounds for the JIT, then the median of 21 runs. Every result is added to
 * {@link #sink} so the JIT can't remove the work. It isn't JMH: read the output as ratios,
 * not absolute timings. For proper measurements, run the JMH benchmarks in
 * {@code properly.part13.jmh} from {@code target/benchmarks.jar}.
 *
 * <pre>
 * mvn -q -pl part-13-arraylist-vs-linkedlist package -DskipTests
 * java -Xmx2g -XX:+UseParallelGC -cp part-13-arraylist-vs-linkedlist/target/classes properly.part13.ListHarness
 * </pre>
 */
public final class ListHarness {

    static final int N = 1_000_000;
    static long sink;

    public static void main(String[] args) {
        int[] array = new int[N];
        ArrayList<Integer> arrayList = new ArrayList<>(N);
        LinkedList<Integer> linkedInOrder = new LinkedList<>();
        for (int i = 0; i < N; i++) {
            array[i] = i;
            arrayList.add(i);
            linkedInOrder.add(i);
        }
        LinkedList<Integer> linkedScattered = scatteredLinkedList(N, new Random(42));

        System.out.println("== Iterate and sum 1,000,000 elements");
        report("int[] (primitives, contiguous)", () -> {
            long s = 0;
            for (int v : array) s += v;
            sink += s;
        });
        report("ArrayList<Integer>", () -> sink += sum(arrayList));
        report("LinkedList<Integer> (nodes allocated in order)", () -> sink += sum(linkedInOrder));
        report("LinkedList<Integer> (values scattered on the heap)", () -> sink += sum(linkedScattered));

        System.out.println("== Insert 20,000 elements in the middle of a 100,000-element list");
        List<Integer> base = arrayList.subList(0, 100_000);
        report("ArrayList.add(size/2, x)", () -> {
            ArrayList<Integer> l = new ArrayList<>(base);
            for (int i = 0; i < 20_000; i++) l.add(l.size() / 2, i);
            sink += l.size();
        });
        report("LinkedList.add(size/2, x)  (walks to the index)", () -> {
            LinkedList<Integer> l = new LinkedList<>(base);
            for (int i = 0; i < 20_000; i++) l.add(l.size() / 2, i);
            sink += l.size();
        });
        report("LinkedList via a ListIterator at the middle", () -> {
            LinkedList<Integer> l = new LinkedList<>(base);
            ListIterator<Integer> it = l.listIterator(50_000);
            for (int i = 0; i < 20_000; i++) it.add(i);
            sink += l.size();
        });

        System.out.println("== Queue: offer then poll 1,000,000 elements");
        report("ArrayDeque", () -> {
            ArrayDeque<Integer> q = new ArrayDeque<>();
            for (int i = 0; i < N; i++) q.offer(arrayList.get(i));
            long s = 0;
            while (!q.isEmpty()) s += q.poll();
            sink += s;
        });
        report("LinkedList", () -> {
            LinkedList<Integer> q = new LinkedList<>();
            for (int i = 0; i < N; i++) q.offer(arrayList.get(i));
            long s = 0;
            while (!q.isEmpty()) s += q.poll();
            sink += s;
        });

        System.out.println("== Removing from the front of an ArrayList (SequencedCollection, Java 21)");
        report("ArrayList.removeFirst() x 50,000", () -> {
            ArrayList<Integer> l = new ArrayList<>(arrayList.subList(0, 50_000));
            long s = 0;
            while (!l.isEmpty()) s += l.removeFirst();
            sink += s;
        });

        System.out.println("== Removing half of a 200,000-element ArrayList");
        report("removeIf(predicate)", () -> {
            ArrayList<Integer> l = new ArrayList<>(arrayList.subList(0, 200_000));
            l.removeIf(v -> (v & 1) == 0);
            sink += l.size();
        });
        report("remove(i) in a loop", () -> {
            ArrayList<Integer> l = new ArrayList<>(arrayList.subList(0, 200_000));
            for (int i = l.size() - 1; i >= 0; i--) if ((l.get(i) & 1) == 0) l.remove(i);
            sink += l.size();
        });

        System.out.println("(sink " + (sink & 1) + ")");
    }

    static long sum(Iterable<Integer> values) {
        long s = 0;
        for (int v : values) s += v;
        return s;
    }

    /**
     * A LinkedList holding 0..n-1 in order, built the way the article built it: fill the list
     * in shuffled order, then sort it. {@code LinkedList.sort} copies the items to an array,
     * sorts them and writes them back, so the nodes stay put and only the item references
     * change. While the list held the shuffled order, the garbage collector copied the
     * {@code Integer} objects in that order, so after the sort, walking the list in value
     * order jumps around the heap. The effect depends on the collector having run, which is
     * why the article's numbers come from Parallel GC with a 2 GB heap.
     */
    static LinkedList<Integer> scatteredLinkedList(int n, Random random) {
        List<Integer> values = new ArrayList<>(n);
        for (int i = 0; i < n; i++) values.add(i);
        Collections.shuffle(values, random);
        LinkedList<Integer> list = new LinkedList<>(values);
        list.sort(null);
        return list;
    }

    static void report(String name, Runnable work) {
        for (int i = 0; i < 15; i++) work.run();
        long[] times = new long[21];
        for (int i = 0; i < times.length; i++) {
            long start = System.nanoTime();
            work.run();
            times[i] = System.nanoTime() - start;
        }
        Arrays.sort(times);
        System.out.printf("%-52s %10.2f ms%n", name, times[times.length / 2] / 1e6);
    }

    private ListHarness() {
    }
}
