package properly.part01;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * "Virtual threads don't make waiting faster; they make waiting cheap." 10,000 tasks that each
 * wait 100 ms: on a pool of 200 platform threads, Little's Law caps throughput at 2,000 tasks a
 * second (200 / 0.1 s), so 10,000 take about 5 s. One virtual thread per task removes the cap.
 * Then CPU-bound work, where virtual threads add nothing.
 *
 * <pre>java -cp part-01-virtual-threads/target/classes properly.part01.CheapWaiting</pre>
 */
public final class CheapWaiting {

    /** Runs {@code tasks} copies of {@code work} on the executor and returns elapsed milliseconds. */
    static long run(ExecutorService executor, int tasks, Runnable work) throws Exception {
        long start = System.nanoTime();
        try (executor) {
            List<Future<?>> futures = new ArrayList<>(tasks);
            for (int i = 0; i < tasks; i++) futures.add(executor.submit(work));
            for (Future<?> f : futures) f.get();
        }
        return (System.nanoTime() - start) / 1_000_000;
    }

    static void waitFor(Duration d) {
        try {
            Thread.sleep(d);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    static long cpuWork() {
        long x = 0;
        for (int i = 0; i < 20_000_000; i++) x += (x ^ i) * 31;
        return x;
    }

    public static void main(String[] args) throws Exception {
        Runnable waiting = () -> waitFor(Duration.ofMillis(100));
        System.out.printf("10,000 x 100 ms waits, 200 platform threads: %,6d ms%n",
                run(Executors.newFixedThreadPool(200), 10_000, waiting));
        System.out.printf("10,000 x 100 ms waits, virtual threads:      %,6d ms%n",
                run(Executors.newVirtualThreadPerTaskExecutor(), 10_000, waiting));

        int cpus = Runtime.getRuntime().availableProcessors();
        Runnable computing = CheapWaiting::cpuWork;
        System.out.printf("%d CPU-bound tasks on %d CPUs, %d platform threads: %,6d ms%n", cpus * 4, cpus, cpus,
                run(Executors.newFixedThreadPool(cpus), cpus * 4, computing));
        System.out.printf("%d CPU-bound tasks on %d CPUs, virtual threads:    %,6d ms%n", cpus * 4, cpus,
                run(Executors.newVirtualThreadPerTaskExecutor(), cpus * 4, computing));
    }

    private CheapWaiting() {
    }
}
