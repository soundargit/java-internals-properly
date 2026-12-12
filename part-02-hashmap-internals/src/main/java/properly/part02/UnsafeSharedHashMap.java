package properly.part02;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * "HashMap is not thread-safe": four threads each put 25,000 different keys into one
 * HashMap. With no lost updates the map would hold 100,000 entries.
 *
 * <pre>java -cp part-02-hashmap-internals/target/classes properly.part02.UnsafeSharedHashMap</pre>
 */
public final class UnsafeSharedHashMap {

    /**
     * Four daemon threads each put {@code perThread} distinct keys. Returns the final size, or
     * -1 if a thread threw (the map can corrupt itself) or didn't finish within 10 seconds.
     */
    static int concurrentPuts(Map<Integer, Integer> map, int perThread) throws InterruptedException {
        Thread[] threads = new Thread[4];
        boolean[] failed = {false};
        for (int t = 0; t < threads.length; t++) {
            int base = t * perThread;
            threads[t] = new Thread(() -> {
                try {
                    for (int i = 0; i < perThread; i++) map.put(base + i, i);
                } catch (RuntimeException e) {
                    failed[0] = true;
                }
            });
            threads[t].setDaemon(true);
            threads[t].start();
        }
        for (Thread t : threads) {
            t.join(10_000);
            if (t.isAlive()) return -1;
        }
        return failed[0] ? -1 : map.size();
    }

    public static void main(String[] args) throws InterruptedException {
        for (int run = 1; run <= 3; run++) {
            System.out.printf("HashMap, run %d: %,d entries (expected 100,000; -1 means a thread failed)%n",
                    run, concurrentPuts(new HashMap<>(), 25_000));
        }
        System.out.printf("ConcurrentHashMap: %,d entries%n", concurrentPuts(new ConcurrentHashMap<>(), 25_000));
    }

    private UnsafeSharedHashMap() {
    }
}
