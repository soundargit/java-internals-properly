package properly.part21.jmh;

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
 * Auto-vectorisation with and without SuperWord, each in its own forked JVM.
 *
 * <pre>java -jar part-21-jit/target/benchmarks.jar VectorBenchmark</pre>
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
public class VectorBenchmark {

    int[] a;
    int[] b;
    int[] c;

    @Setup
    public void setUp() {
        int n = 1 << 16;
        a = new int[n];
        b = new int[n];
        c = new int[n];
        for (int i = 0; i < n; i++) {
            a[i] = i;
            b[i] = 2 * i;
        }
    }

    private int[] add() {
        for (int i = 0; i < c.length; i++) c[i] = a[i] + b[i];
        return c;
    }

    private long sum() {
        long s = 0;
        for (int v : a) s += v;
        return s;
    }

    @Benchmark
    @Fork(1)
    public int[] addVectorised() {
        return add();
    }

    @Benchmark
    @Fork(value = 1, jvmArgsAppend = "-XX:-UseSuperWord")
    public int[] addScalar() {
        return add();
    }

    @Benchmark
    @Fork(1)
    public long sumVectorised() {
        return sum();
    }

    @Benchmark
    @Fork(value = 1, jvmArgsAppend = "-XX:-UseSuperWord")
    public long sumScalar() {
        return sum();
    }
}
