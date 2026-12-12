package properly.part03;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;

/**
 * Part 3's central bug: every ConcurrentHashMap call is atomic, but a sequence of calls isn't.
 *
 * <pre>java -cp part-03-concurrenthashmap/target/classes properly.part03.CheckThenAct</pre>
 */
public final class CheckThenAct {

    /** A loader that takes 50 ms, like a database or remote call, and counts how often it runs. */
    static final class SlowLoader {
        final AtomicInteger calls = new AtomicInteger();

        String load(String key) {
            calls.incrementAndGet();
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return "value-of-" + key;
        }
    }

    /** The broken cache: containsKey, then put. Returns how many times the loader ran. */
    static int containsKeyThenPut(int threads) throws InterruptedException {
        Map<String, String> cache = new ConcurrentHashMap<>();
        SlowLoader loader = new SlowLoader();
        runTogether(threads, () -> {
            if (!cache.containsKey("user:42")) {
                cache.put("user:42", loader.load("user:42"));
            }
        });
        return loader.calls.get();
    }

    /** The fix: computeIfAbsent runs the loader at most once per key. */
    static int computeIfAbsent(int threads) throws InterruptedException {
        Map<String, String> cache = new ConcurrentHashMap<>();
        SlowLoader loader = new SlowLoader();
        runTogether(threads, () -> cache.computeIfAbsent("user:42", loader::load));
        return loader.calls.get();
    }

    /** The broken counter: get, then put. Returns the final count. */
    static int getThenPut(int threads, int perThread) throws InterruptedException {
        Map<String, Integer> counts = new ConcurrentHashMap<>();
        runTogether(threads, () -> {
            for (int i = 0; i < perThread; i++) {
                Integer n = counts.get("java");
                counts.put("java", n == null ? 1 : n + 1);
            }
        });
        return counts.getOrDefault("java", 0);
    }

    /** The fix: merge is one atomic step per key. */
    static int merge(int threads, int perThread) throws InterruptedException {
        Map<String, Integer> counts = new ConcurrentHashMap<>();
        runTogether(threads, () -> {
            for (int i = 0; i < perThread; i++) counts.merge("java", 1, Integer::sum);
        });
        return counts.get("java");
    }

    /** For a hot counter: a LongAdder as the value. */
    static long longAdderValue(int threads, int perThread) throws InterruptedException {
        ConcurrentHashMap<String, LongAdder> counts = new ConcurrentHashMap<>();
        runTogether(threads, () -> {
            for (int i = 0; i < perThread; i++) counts.computeIfAbsent("java", k -> new LongAdder()).increment();
        });
        return counts.get("java").sum();
    }

    /** Starts every thread at the same moment, then waits for all of them. */
    static void runTogether(int threads, Runnable work) throws InterruptedException {
        CountDownLatch start = new CountDownLatch(1);
        Thread[] workers = new Thread[threads];
        for (int i = 0; i < threads; i++) {
            workers[i] = new Thread(() -> {
                try {
                    start.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                work.run();
            });
            workers[i].start();
        }
        start.countDown();
        for (Thread w : workers) w.join();
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.printf("containsKey then put, 4 threads: the loader ran %d times%n", containsKeyThenPut(4));
        System.out.printf("computeIfAbsent, 4 threads:      the loader ran %d time(s)%n", computeIfAbsent(4));
        System.out.printf("get then put, 4 threads x 100,000:  count = %,d (expected 400,000)%n", getThenPut(4, 100_000));
        System.out.printf("merge, 4 threads x 100,000:         count = %,d%n", merge(4, 100_000));
        System.out.printf("LongAdder value, 4 threads x 100,000: count = %,d%n", longAdderValue(4, 100_000));
    }

    private CheckThenAct() {
    }
}
