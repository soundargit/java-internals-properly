package properly.part21.jmh;

import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

/**
 * The dead-code trap in JMH: discarding the result lets the JIT delete the work, returning it
 * makes JMH consume it. The article measured 0.000 ns against 2.78 ns per sqrt on JDK 21.
 *
 * <pre>java -jar part-21-jit/target/benchmarks.jar DeadCodeBenchmark</pre>
 */
@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
public class DeadCodeBenchmark {

    double x = 12_345.678;

    @Benchmark
    @SuppressWarnings("ResultOfMethodCallIgnored")
    public void resultDiscarded() {
        Math.sqrt(x); // the JIT can remove this
    }

    @Benchmark
    public double resultReturned() {
        return Math.sqrt(x); // JMH consumes the result through a Blackhole
    }
}
