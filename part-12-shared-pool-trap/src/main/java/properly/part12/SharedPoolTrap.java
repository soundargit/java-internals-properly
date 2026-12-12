package properly.part12;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ForkJoinPool;
import java.util.stream.IntStream;

/**
 * Part 12's measurement: an "export job" makes 16 one-second blocking calls inside a parallel
 * stream. While it runs, unrelated code calls supplyAsync(() -> 42) and runs a tiny parallel
 * stream. The article ran this with 8 CPUs visible (7 common-pool workers):
 * supplyAsync waited about 900 ms, the parallel stream took about 5 ms, the same supplyAsync on
 * its own executor took 5 to 10 ms, and the export took about 2 seconds.
 *
 * <pre>
 * java -XX:ActiveProcessorCount=8 -cp part-12-shared-pool-trap/target/classes properly.part12.SharedPoolTrap
 * </pre>
 */
public final class SharedPoolTrap {

    static void blockingCall(long millis) {
        try {
            Thread.sleep(millis); // stands in for a slow remote call
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    public static void main(String[] args) throws Exception {
        System.out.printf("availableProcessors=%d, common pool parallelism=%d%n",
                Runtime.getRuntime().availableProcessors(), ForkJoinPool.getCommonPoolParallelism());
        System.out.println("supplyAsync with no executor ran on: "
                + CompletableFuture.supplyAsync(() -> Thread.currentThread().getName()).join());

        ExecutorService exportThread = Executors.newSingleThreadExecutor();
        long exportStart = System.nanoTime();
        CompletableFuture<Void> export = CompletableFuture.runAsync(
                () -> IntStream.range(0, 16).parallel().forEach(i -> blockingCall(1_000)), exportThread);
        blockingCall(100); // let the export occupy the pool

        long t0 = System.nanoTime();
        long sum = IntStream.range(0, 1_000).parallel().mapToLong(i -> (long) i * i).sum();
        long streamMs = (System.nanoTime() - t0) / 1_000_000;

        t0 = System.nanoTime();
        CompletableFuture.supplyAsync(() -> 42).join();
        long commonPoolMs = (System.nanoTime() - t0) / 1_000_000;

        long ownExecutorMs;
        try (ExecutorService own = Executors.newVirtualThreadPerTaskExecutor()) {
            t0 = System.nanoTime();
            CompletableFuture.supplyAsync(() -> 42, own).join();
            ownExecutorMs = (System.nanoTime() - t0) / 1_000_000;
        }

        export.join();
        long exportMs = (System.nanoTime() - exportStart) / 1_000_000;
        exportThread.shutdown();

        System.out.printf("while the export ran: parallel stream %d ms (sum %d), supplyAsync on the common pool %d ms, "
                + "supplyAsync on its own executor %d ms%n", streamMs, sum, commonPoolMs, ownExecutorMs);
        System.out.printf("the export itself took %d ms%n", exportMs);
    }

    private SharedPoolTrap() {
    }
}
