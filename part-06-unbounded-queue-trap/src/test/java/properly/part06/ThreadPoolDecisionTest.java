package properly.part06;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/** How ThreadPoolExecutor decides, checked step by step with tasks that block on a latch. */
class ThreadPoolDecisionTest {

    @Test
    void poolQueuesBeforeItGrowsThenRejects() throws InterruptedException {
        CountDownLatch release = new CountDownLatch(1);
        ThreadPoolExecutor pool = new ThreadPoolExecutor(2, 4, 60, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(10), new ThreadPoolExecutor.AbortPolicy());
        try {
            submit(pool, release, 2);
            assertEquals(2, pool.getPoolSize(), "1. below core: a new thread per task");
            assertEquals(0, pool.getQueue().size());

            submit(pool, release, 10);
            assertEquals(2, pool.getPoolSize(), "2. core busy: tasks queue, no new threads");
            assertEquals(10, pool.getQueue().size());

            submit(pool, release, 2);
            assertEquals(4, pool.getPoolSize(), "3. queue full: extra threads up to max");

            assertThrows(RejectedExecutionException.class, () -> submit(pool, release, 1),
                    "4. queue full and at max: the rejection handler runs");
        } finally {
            release.countDown();
            pool.shutdown();
        }
    }

    @Test
    void unboundedQueueMakesMaximumPoolSizeDeadConfiguration() throws InterruptedException {
        CountDownLatch release = new CountDownLatch(1);
        ThreadPoolExecutor pool = new ThreadPoolExecutor(2, 64, 60, TimeUnit.SECONDS, new LinkedBlockingQueue<>());
        try {
            submit(pool, release, 10_000);
            assertEquals(2, pool.getPoolSize(), "never more than core threads");
            assertEquals(9_998, pool.getQueue().size(), "everything else waits; nothing is rejected");
        } finally {
            release.countDown();
            pool.shutdown();
        }
    }

    @Test
    void executorsFactoriesHideTheTwoTraps() {
        ThreadPoolExecutor fixed = (ThreadPoolExecutor) Executors.newFixedThreadPool(8);
        ThreadPoolExecutor cached = (ThreadPoolExecutor) Executors.newCachedThreadPool();
        try {
            assertInstanceOf(LinkedBlockingQueue.class, fixed.getQueue());
            assertEquals(Integer.MAX_VALUE, fixed.getQueue().remainingCapacity(), "unbounded queue");
            assertInstanceOf(SynchronousQueue.class, cached.getQueue());
            assertEquals(Integer.MAX_VALUE, cached.getMaximumPoolSize(), "unbounded threads");
        } finally {
            fixed.shutdown();
            cached.shutdown();
        }
    }

    @Test
    void callerRunsPolicyMakesTheSubmitterDoTheWork() throws InterruptedException {
        CountDownLatch release = new CountDownLatch(1);
        ThreadPoolExecutor pool = new ThreadPoolExecutor(1, 1, 60, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(1), new ThreadPoolExecutor.CallerRunsPolicy());
        try {
            submit(pool, release, 2); // one running, one queued
            String[] ranOn = new String[1];
            pool.execute(() -> ranOn[0] = Thread.currentThread().getName());
            assertSame(Thread.currentThread().getName(), ranOn[0], "the full pool pushed the work back to the caller");
        } finally {
            release.countDown();
            pool.shutdown();
        }
    }

    @Test
    void discardOldestDropsTheOldestQueuedTaskSilently() throws InterruptedException {
        CountDownLatch release = new CountDownLatch(1);
        List<String> ran = new ArrayList<>();
        ThreadPoolExecutor pool = new ThreadPoolExecutor(1, 1, 60, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(1), new ThreadPoolExecutor.DiscardOldestPolicy());
        submit(pool, release, 1);
        pool.execute(() -> record(ran, "first-queued"));
        pool.execute(() -> record(ran, "second-queued")); // pushes out first-queued, no exception
        release.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        assertEquals(List.of("second-queued"), ran);
    }

    @Test
    void paymentsPoolNamesThreadsAndCountsRejections() throws InterruptedException {
        Pools.CountingRejectionHandler handler = new Pools.CountingRejectionHandler(new ThreadPoolExecutor.AbortPolicy());
        ThreadPoolExecutor pool = Pools.paymentsPool(handler);
        CountDownLatch release = new CountDownLatch(1);
        String[] name = new String[1];
        CountDownLatch named = new CountDownLatch(1);
        try {
            pool.execute(() -> {
                name[0] = Thread.currentThread().getName();
                named.countDown();
                await(release);
            });
            named.await();
            assertTrue(name[0].startsWith("payments-worker-"), name[0]);
            submit(pool, release, 7 + 200); // fill the other 7 threads and the queue
            assertThrows(RejectedExecutionException.class, () -> submit(pool, release, 1));
            assertEquals(new Pools.Saturation(200, 8, 1), Pools.Saturation.of(pool, handler));
        } finally {
            release.countDown();
            pool.shutdown();
        }
    }

    private static void submit(ThreadPoolExecutor pool, CountDownLatch release, int count) {
        for (int i = 0; i < count; i++) pool.execute(() -> await(release));
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void record(List<String> list, String value) {
        synchronized (list) {
            list.add(value);
        }
    }
}
