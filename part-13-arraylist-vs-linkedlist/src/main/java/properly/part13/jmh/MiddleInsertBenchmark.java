package properly.part13.jmh;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

/**
 * JMH version of Part 13's second measurement: insert 20,000 elements into the middle of a
 * 100,000-element list. The article's harness measured about 97 ms for ArrayList, about
 * 2,100 ms for LinkedList.add(index, x), and about 3 ms through a positioned ListIterator.
 *
 * <p>Each invocation copies the list first, so the copy is part of every score. It costs the
 * same for all three, so the comparison still holds.
 *
 * <pre>java -jar part-13-arraylist-vs-linkedlist/target/benchmarks.jar MiddleInsertBenchmark</pre>
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Warmup(iterations = 3, time = 2)
@Measurement(iterations = 5, time = 2)
@Fork(value = 1, jvmArgsAppend = {"-Xmx2g", "-XX:+UseParallelGC"})
public class MiddleInsertBenchmark {

    static final int SIZE = 100_000;
    static final int INSERTS = 20_000;

    List<Integer> base;

    @Setup
    public void setUp() {
        base = new ArrayList<>(SIZE);
        for (int i = 0; i < SIZE; i++) base.add(i);
    }

    @Benchmark
    public int arrayListAddAtIndex() {
        ArrayList<Integer> l = new ArrayList<>(base);
        for (int i = 0; i < INSERTS; i++) l.add(l.size() / 2, i);
        return l.size();
    }

    @Benchmark
    public int linkedListAddAtIndex() {
        LinkedList<Integer> l = new LinkedList<>(base);
        for (int i = 0; i < INSERTS; i++) l.add(l.size() / 2, i);
        return l.size();
    }

    @Benchmark
    public int linkedListIteratorAdd() {
        LinkedList<Integer> l = new LinkedList<>(base);
        ListIterator<Integer> it = l.listIterator(SIZE / 2);
        for (int i = 0; i < INSERTS; i++) it.add(i);
        return l.size();
    }
}
