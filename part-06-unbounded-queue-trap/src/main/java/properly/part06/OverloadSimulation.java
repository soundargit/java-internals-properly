package properly.part06;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Part 6's scenario: 8 workers, a downstream that slowed from 50 ms to 500 ms, and requests
 * still arriving at 160 per second. Capacity is now about 16 per second, so with an unbounded
 * queue about 144 tasks a second pile up, each holding its payload on the heap, and nothing
 * fails. With a bounded queue, the overload turns into rejections you can see.
 *
 * <pre>java -Xmx256m -cp part-06-unbounded-queue-trap/target/classes properly.part06.OverloadSimulation</pre>
 */
public final class OverloadSimulation {

    static void run(String label, ThreadPoolExecutor pool, int seconds) throws InterruptedException {
        long rejected = 0;
        long submitted = 0;
        long start = System.nanoTime();
        for (int second = 1; second <= seconds; second++) {
            for (int i = 0; i < 160; i++) {
                byte[] payload = new byte[64 * 1024]; // the request data each queued task holds
                try {
                    pool.execute(() -> {
                        sleep(500); // the slow downstream call
                        if (payload.length == 0) System.out.print("");
                    });
                    submitted++;
                } catch (RejectedExecutionException e) {
                    rejected++;
                }
                sleep(1000 / 160);
            }
            Runtime rt = Runtime.getRuntime();
            System.out.printf("%s  t=%2ds  queued=%5d  threads=%d  rejected=%5d  heap used=%4d MB%n",
                    label, second, pool.getQueue().size(), pool.getPoolSize(), rejected,
                    (rt.totalMemory() - rt.freeMemory()) >> 20);
        }
        long ahead = pool.getQueue().size();
        System.out.printf("%s  a task submitted now waits about %,d ms before it starts (%d accepted, %.0f s)%n%n",
                label, ahead * 500 / 8, submitted, (System.nanoTime() - start) / 1e9);
        pool.shutdownNow();
        pool.awaitTermination(5, TimeUnit.SECONDS);
    }

    static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public static void main(String[] args) throws InterruptedException {
        ExecutorService fixed = Executors.newFixedThreadPool(8);
        run("newFixedThreadPool(8)      ", (ThreadPoolExecutor) fixed, 10);

        ThreadPoolExecutor bounded = new ThreadPoolExecutor(8, 8, 60, TimeUnit.SECONDS,
                new java.util.concurrent.ArrayBlockingQueue<>(16), new ThreadPoolExecutor.AbortPolicy());
        run("bounded queue of 16, abort ", bounded, 10);

        ThreadPoolExecutor ignoredMax = new ThreadPoolExecutor(8, 64, 60, TimeUnit.SECONDS, new LinkedBlockingQueue<>());
        run("core 8, max 64, unbounded  ", ignoredMax, 3);
    }

    private OverloadSimulation() {
    }
}
