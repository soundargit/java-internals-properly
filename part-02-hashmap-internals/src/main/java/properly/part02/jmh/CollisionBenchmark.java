package properly.part02.jmh;

import java.util.HashMap;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import properly.part02.Keys;

/**
 * Part 2's caveats about treeification, measured: a lookup among well-spread keys, among
 * keys that all collide but are Comparable (the tree can order them), and among keys that
 * all collide and aren't Comparable (the tree falls back to a tie-breaking rule and may have
 * to search both sides).
 *
 * <pre>java -jar part-02-hashmap-internals/target/benchmarks.jar CollisionBenchmark</pre>
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
public class CollisionBenchmark {

    @Param({"1000"})
    int size;

    HashMap<Keys.ComparableFixedHash, Integer> spread;
    HashMap<Keys.ComparableFixedHash, Integer> collidingComparable;
    HashMap<Keys.FixedHash, Integer> collidingPlain;
    Keys.ComparableFixedHash spreadProbe;
    Keys.ComparableFixedHash comparableProbe;
    Keys.FixedHash plainProbe;

    @Setup
    public void setUp() {
        spread = new HashMap<>();
        collidingComparable = new HashMap<>();
        collidingPlain = new HashMap<>();
        for (int i = 0; i < size; i++) {
            spread.put(new Keys.ComparableFixedHash(i, i * 0x9E3779B9), i);
            collidingComparable.put(new Keys.ComparableFixedHash(i, 42), i);
            collidingPlain.put(new Keys.FixedHash(i, 42), i);
        }
        int middle = size / 2;
        spreadProbe = new Keys.ComparableFixedHash(middle, middle * 0x9E3779B9);
        comparableProbe = new Keys.ComparableFixedHash(middle, 42);
        plainProbe = new Keys.FixedHash(middle, 42);
    }

    @Benchmark
    public Integer spreadKeys() {
        return spread.get(spreadProbe);
    }

    @Benchmark
    public Integer allCollideComparable() {
        return collidingComparable.get(comparableProbe);
    }

    @Benchmark
    public Integer allCollideNotComparable() {
        return collidingPlain.get(plainProbe);
    }
}
