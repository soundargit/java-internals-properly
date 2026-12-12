package properly.part21;

/**
 * The slow first minute after a deploy, in miniature: the same work timed in rounds. The first
 * round runs partly in the interpreter and lower tiers while C2 compiles. The article measured
 * 6,254 us for round 1 and about 1,880 us from round 2 on, on JDK 21.
 *
 * <pre>
 * java -cp part-21-jit/target/classes properly.part21.Warmup
 * java -XX:+PrintCompilation -cp part-21-jit/target/classes properly.part21.Warmup | grep Warmup::work
 * </pre>
 */
public final class Warmup {

    static long work(int n) {
        long s = 0;
        for (int i = 0; i < n; i++) s += (i * 31L) ^ (s >>> 3);
        return s;
    }

    public static void main(String[] args) {
        long sink = 0;
        for (int round = 1; round <= 12; round++) {
            long t = System.nanoTime();
            for (int k = 0; k < 200; k++) sink += work(10_000);
            System.out.printf("round %2d: %6d us%n", round, (System.nanoTime() - t) / 1000);
        }
        System.out.println("(sink " + (sink & 1) + ")");
    }

    private Warmup() {
    }
}
