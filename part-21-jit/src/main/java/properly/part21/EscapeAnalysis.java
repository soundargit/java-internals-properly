package properly.part21;

import java.lang.management.ManagementFactory;

/**
 * Optimisation 2: ten million Points that never escape their loop iteration. With escape
 * analysis (the default), C2 scalar-replaces them: 0 bytes allocated. With
 * -XX:-DoEscapeAnalysis: 240,000,000 bytes, 24 per Point. Not stack allocation: no allocation.
 *
 * <pre>
 * java -cp part-21-jit/target/classes properly.part21.EscapeAnalysis
 * java -XX:-DoEscapeAnalysis -cp part-21-jit/target/classes properly.part21.EscapeAnalysis
 * </pre>
 */
public final class EscapeAnalysis {

    record Point(int x, int y) {
        int dist() {
            return x * x + y * y;
        }
    }

    static long sum(int n) {
        long s = 0;
        for (int i = 0; i < n; i++) {
            Point p = new Point(i, i + 1); // a new object every iteration
            s += p.dist();
        }
        return s;
    }

    /** Bytes this thread allocated for 10 million Points, measured after warm-up. */
    static long bytesFor10MillionPoints() {
        var mx = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long tid = Thread.currentThread().threadId();
        long sink = 0;
        for (int w = 0; w < 50; w++) sink += sum(1_000_000); // let C2 compile sum()
        long before = mx.getThreadAllocatedBytes(tid);
        for (int r = 0; r < 10; r++) sink += sum(1_000_000);
        long after = mx.getThreadAllocatedBytes(tid);
        if (sink == 42) System.out.print("");
        return after - before;
    }

    public static void main(String[] args) {
        long bytes = bytesFor10MillionPoints();
        System.out.printf("bytes allocated for 10,000,000 Points: %,d (%.2f bytes per Point)%n", bytes, bytes / 1e7);
    }

    private EscapeAnalysis() {
    }
}
