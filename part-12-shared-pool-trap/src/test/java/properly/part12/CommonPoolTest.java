package properly.part12;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class CommonPoolTest {

    @Test
    void commonPoolHasOneThreadFewerThanCpus() throws IOException, InterruptedException {
        assertEquals("parallelism=7", runAsyncThreadName("-XX:ActiveProcessorCount=8").get(0));
        assertEquals("parallelism=3", runAsyncThreadName("-XX:ActiveProcessorCount=4").get(0));
        assertEquals("parallelism=1", runAsyncThreadName("-XX:ActiveProcessorCount=2").get(0));
    }

    @Test
    void twoCpuAsyncBehaviourChangedInJava25() throws IOException, InterruptedException {
        String thread = runAsyncThreadName("-XX:ActiveProcessorCount=2").get(1);
        if (Runtime.version().feature() >= 25) {
            assertTrue(thread.startsWith("thread=ForkJoinPool.commonPool-worker-"), thread);
        } else {
            // Before 25: parallelism below 2 means a brand-new thread per task.
            assertFalse(thread.contains("ForkJoinPool"), thread);
        }
    }

    /**
     * The trap without timing: occupy every common-pool worker, then show that supplyAsync
     * waits, a parallel stream still finishes (the caller does the work), and supplyAsync on
     * its own executor runs at once.
     */
    @Test
    void blockedCommonPoolStallsSupplyAsyncButNotYourOwnExecutor() throws Exception {
        int workers = ForkJoinPool.getCommonPoolParallelism();
        assumeTrue(workers >= 2 || Runtime.version().feature() >= 25,
                "with parallelism 1, JDK 24 and earlier don't use the pool for supplyAsync");

        CountDownLatch allBlocked = new CountDownLatch(workers);
        Blocker blocker = new Blocker();
        List<CompletableFuture<Void>> hogs = new ArrayList<>();
        for (int i = 0; i < workers; i++) {
            hogs.add(CompletableFuture.runAsync(() -> {
                allBlocked.countDown();
                blocker.blockUntilReleased();
            }));
        }
        try {
            assertTrue(allBlocked.await(10, TimeUnit.SECONDS), "every worker should be blocked");

            CompletableFuture<Integer> victim = CompletableFuture.supplyAsync(() -> 42);
            assertThrows(TimeoutException.class, () -> victim.get(500, TimeUnit.MILLISECONDS),
                    "no worker is free, so the task waits in the queue");

            long sum = IntStream.range(0, 1_000).parallel().mapToLong(i -> i).sum();
            assertEquals(499_500, sum, "the calling thread runs the stream itself");

            try (ExecutorService own = Executors.newVirtualThreadPerTaskExecutor()) {
                assertEquals(42, CompletableFuture.supplyAsync(() -> 42, own).get(5, TimeUnit.SECONDS));
            }

            blocker.release();
            assertEquals(42, victim.get(10, TimeUnit.SECONDS));
        } finally {
            blocker.release();
            CompletableFuture.allOf(hogs.toArray(CompletableFuture[]::new)).get(10, TimeUnit.SECONDS);
        }
    }

    @Test
    void orTimeoutFailsAndCompleteOnTimeoutFallsBack() {
        CompletableFuture<String> never = new CompletableFuture<>();
        ExecutionException e = assertThrows(ExecutionException.class,
                () -> never.orTimeout(100, TimeUnit.MILLISECONDS).get());
        assertInstanceOf(TimeoutException.class, e.getCause());

        CompletableFuture<String> slow = new CompletableFuture<>();
        assertEquals("fallback", slow.completeOnTimeout("fallback", 100, TimeUnit.MILLISECONDS).join());
    }

    @Test
    void semaphoreCapsConcurrentCallsToTheDownstream() throws Exception {
        AtomicInteger inFlight = new AtomicInteger();
        AtomicInteger maxInFlight = new AtomicInteger();
        try (ExecutorService io = Executors.newVirtualThreadPerTaskExecutor()) {
            PricingCall pricing = new PricingCall(io, 5, 10_000);
            List<CompletableFuture<Integer>> calls = new ArrayList<>();
            for (int i = 0; i < 100; i++) {
                calls.add(pricing.call(() -> {
                    int now = inFlight.incrementAndGet();
                    maxInFlight.accumulateAndGet(now, Math::max);
                    SharedPoolTrap.blockingCall(10);
                    inFlight.decrementAndGet();
                    return 1;
                }));
            }
            int total = 0;
            for (CompletableFuture<Integer> c : calls) total += c.get();
            assertEquals(100, total);
        }
        assertTrue(maxInFlight.get() <= 5, "max in flight was " + maxInFlight.get());
    }

    @Test
    void pricingCallTimesOut() {
        try (ExecutorService io = Executors.newVirtualThreadPerTaskExecutor()) {
            PricingCall pricing = new PricingCall(io, 5, 100);
            CompletableFuture<Integer> call = pricing.call(() -> {
                SharedPoolTrap.blockingCall(500);
                return 1;
            });
            ExecutionException e = assertThrows(ExecutionException.class, call::get);
            assertInstanceOf(TimeoutException.class, e.getCause());
        }
    }

    /** Blocks a pool thread without ForkJoinPool noticing (no managed blocking, no compensation). */
    private static final class Blocker {
        private volatile boolean released;

        void blockUntilReleased() {
            while (!released) SharedPoolTrap.blockingCall(5);
        }

        void release() {
            released = true;
        }
    }

    private static List<String> runAsyncThreadName(String... jvmFlags) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        command.addAll(List.of(jvmFlags));
        command.addAll(List.of("-cp", System.getProperty("java.class.path"), AsyncThreadName.class.getName()));
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes());
        process.waitFor();
        return output.lines().filter(l -> l.startsWith("parallelism=") || l.startsWith("thread=")).toList();
    }
}
