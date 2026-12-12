package properly.part12;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ForkJoinPool;

/**
 * Prints the common pool's parallelism and which thread an executor-less supplyAsync ran on.
 * On a 2-CPU machine (parallelism 1), JDK 24 and earlier start a new thread per task;
 * JDK 25 and later use the common pool.
 *
 * <pre>
 * java -XX:ActiveProcessorCount=2 -cp part-12-shared-pool-trap/target/classes properly.part12.AsyncThreadName
 * java -XX:ActiveProcessorCount=8 -cp part-12-shared-pool-trap/target/classes properly.part12.AsyncThreadName
 * </pre>
 */
public final class AsyncThreadName {

    public static void main(String[] args) {
        System.out.println("parallelism=" + ForkJoinPool.getCommonPoolParallelism());
        System.out.println("thread=" + CompletableFuture.supplyAsync(() -> Thread.currentThread().getName()).join());
    }

    private AsyncThreadName() {
    }
}
