package properly.part09;

import java.util.Map;
import java.util.UUID;

/**
 * Part 9's routine on a live leak: serve "requests" that each add a session to a cache nobody
 * evicts, take a class histogram, serve more, take another, and print what grew. The top
 * rows are the cache's contents (byte[], Session, the map's nodes); the class to look at is the
 * one that holds them, which a heap dump in Eclipse MAT shows as the path to a GC root.
 *
 * <pre>java -cp part-09-memory-leak-hunt/target/classes properly.part09.LeakHunt</pre>
 *
 * In production you'd run {@code jcmd <pid> GC.class_histogram} twice from outside; this
 * runs the same command in-process.
 */
public final class LeakHunt {

    public static void main(String[] args) throws Exception {
        for (int i = 0; i < 2_000; i++) SessionCache.Leaky.onRequest(UUID.randomUUID().toString());
        Map<String, Long> first = Histograms.take();
        for (int i = 0; i < 10_000; i++) SessionCache.Leaky.onRequest(UUID.randomUUID().toString());
        Map<String, Long> second = Histograms.take();
        System.out.println("Grew between the two histograms (instances):");
        Histograms.growth(first, second).entrySet().stream().limit(6)
                .forEach(e -> System.out.printf("  %+,8d  %s%n", e.getValue(), e.getKey()));
        System.out.println("Cache size: " + SessionCache.Leaky.size() + " entries, none of them ever removed.");
    }

    private LeakHunt() {
    }
}
