package properly.part17.jmh;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;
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
 * Finding 5 in JMH: the cost of reading a LongAdder that has cells, against AtomicLong.get().
 * The article's harness measured about 10 times slower per read.
 *
 * <pre>java -jar part-17-atomiclong-vs-longadder/target/benchmarks.jar CounterReadBenchmark</pre>
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
public class CounterReadBenchmark {

    LongAdder adder;
    AtomicLong atomic;

    @Setup
    public void setUp() throws InterruptedException {
        adder = new LongAdder();
        atomic = new AtomicLong();
        // Contended writes make the adder create its cell table.
        Thread[] writers = new Thread[8];
        for (int i = 0; i < writers.length; i++) {
            writers[i] = new Thread(() -> {
                for (int j = 0; j < 1_000_000; j++) {
                    adder.increment();
                    atomic.incrementAndGet();
                }
            });
            writers[i].start();
        }
        for (Thread w : writers) w.join();
    }

    @Benchmark
    public long longAdderSum() {
        return adder.sum();
    }

    @Benchmark
    public long atomicLongGet() {
        return atomic.get();
    }
}
