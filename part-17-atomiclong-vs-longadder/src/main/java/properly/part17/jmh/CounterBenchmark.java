package properly.part17.jmh;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;
import java.util.concurrent.locks.ReentrantLock;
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
 * JMH version of Part 17's table: every benchmark thread increments one shared counter.
 * Choose the thread count with {@code -t}:
 *
 * <pre>
 * java -jar part-17-atomiclong-vs-longadder/target/benchmarks.jar CounterBenchmark -t 1
 * java -jar part-17-atomiclong-vs-longadder/target/benchmarks.jar CounterBenchmark -t 4
 * </pre>
 *
 * Scores are operations per microsecond across all threads (1 op/us = 1 million per second).
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
public class CounterBenchmark {

    private final Object monitor = new Object();
    private long synchronizedValue;
    private final ReentrantLock lock = new ReentrantLock();
    private long lockedValue;
    private final AtomicLong atomic = new AtomicLong();
    private final LongAdder adder = new LongAdder();

    @Benchmark
    public void synchronizedIncrement() {
        synchronized (monitor) {
            synchronizedValue++;
        }
    }

    @Benchmark
    public void reentrantLockIncrement() {
        lock.lock();
        try {
            lockedValue++;
        } finally {
            lock.unlock();
        }
    }

    @Benchmark
    public long atomicLongIncrement() {
        return atomic.incrementAndGet();
    }

    @Benchmark
    public void longAdderIncrement() {
        adder.increment();
    }
}
