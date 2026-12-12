package properly.part07;

import java.util.ArrayDeque;

/**
 * A steady allocation load with a moderate live set, for comparing collectors on the same
 * work. Keeps about 100 MB live and allocates short-lived garbage around it.
 *
 * <pre>
 * java -Xmx512m -XX:+UseParallelGC -Xlog:gc:file=parallel.log -cp part-07-choosing-a-gc/target/classes properly.part07.AllocationChurn
 * java -Xmx512m -XX:+UseG1GC       -Xlog:gc:file=g1.log       -cp ... properly.part07.AllocationChurn
 * java -Xmx512m -XX:+UseZGC        -Xlog:gc:file=zgc.log      -cp ... properly.part07.AllocationChurn
 * </pre>
 *
 * scripts/compare-collectors.sh runs all of them and prints pause counts, p99 and max.
 */
public final class AllocationChurn {

    public static void main(String[] args) {
        int seconds = args.length > 0 ? Integer.parseInt(args[0]) : 10;
        ArrayDeque<byte[]> live = new ArrayDeque<>();
        long allocated = 0;
        long end = System.nanoTime() + seconds * 1_000_000_000L;
        while (System.nanoTime() < end) {
            byte[] chunk = new byte[8 * 1024];
            allocated += chunk.length;
            if ((allocated & 0x3FFFF) == 0) { // keep a slice of it alive for a while
                live.addLast(new byte[256 * 1024]);
                if (live.size() > 400) live.removeFirst();
            }
        }
        System.out.printf("collector=%s allocated=%,d MB in %d s%n", WhichGc.collector(), allocated >> 20, seconds);
    }

    private AllocationChurn() {
    }
}
