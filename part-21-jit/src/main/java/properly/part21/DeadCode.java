package properly.part21;

/**
 * The JIT deletes work whose result is never used. A loop that discards Math.sqrt is removed,
 * so it "costs" nothing; the same loop that uses the result doesn't. This is why hand-written
 * benchmarks lie, and why JMH consumes results (see DeadCodeBenchmark).
 *
 * <pre>java -cp part-21-jit/target/classes properly.part21.DeadCode</pre>
 */
public final class DeadCode {

    @SuppressWarnings("ResultOfMethodCallIgnored")
    public static void main(String[] args) {
        for (int round = 0; round < 5; round++) {
            long t = System.nanoTime();
            for (int i = 0; i < 100_000_000; i++) {
                Math.sqrt(i); // result never used
            }
            long unused = System.nanoTime() - t;
            t = System.nanoTime();
            double s = 0;
            for (int i = 0; i < 100_000_000; i++) s += Math.sqrt(i);
            long used = System.nanoTime() - t;
            System.out.printf("round %d: unused result %d ms, used result %d ms (%s)%n",
                    round, unused / 1_000_000, used / 1_000_000, s > 0 ? "ok" : "");
        }
    }

    private DeadCode() {
    }
}
