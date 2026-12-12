package properly.part13.jmh;

import java.util.ArrayList;
import java.util.LinkedList;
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
 * JMH version of Part 13's first measurement: iterate over a million elements and sum them.
 * The article's harness found int[] about 7x faster than ArrayList, and LinkedList about
 * 3.7x slower than ArrayList.
 *
 * <pre>java -jar part-13-arraylist-vs-linkedlist/target/benchmarks.jar IterateBenchmark</pre>
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(value = 2, jvmArgsAppend = {"-Xmx2g", "-XX:+UseParallelGC"})
public class IterateBenchmark {

    static final int N = 1_000_000;

    int[] array;
    ArrayList<Integer> arrayList;
    LinkedList<Integer> linkedList;

    @Setup
    public void setUp() {
        array = new int[N];
        arrayList = new ArrayList<>(N);
        linkedList = new LinkedList<>();
        for (int i = 0; i < N; i++) {
            array[i] = i;
            arrayList.add(i);
            linkedList.add(i);
        }
    }

    @Benchmark
    public long intArray() {
        long s = 0;
        for (int v : array) s += v;
        return s;
    }

    @Benchmark
    public long arrayList() {
        long s = 0;
        for (int v : arrayList) s += v;
        return s;
    }

    @Benchmark
    public long linkedList() {
        long s = 0;
        for (int v : linkedList) s += v;
        return s;
    }
}
