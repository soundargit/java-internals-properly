package properly.part01;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class VirtualThreadTest {

    @Test
    void tenThousandVirtualThreadsCanAllWaitAtOnce() throws Exception {
        AtomicInteger waitingNow = new AtomicInteger();
        AtomicInteger maxWaiting = new AtomicInteger();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < 10_000; i++) {
                futures.add(executor.submit(() -> {
                    maxWaiting.accumulateAndGet(waitingNow.incrementAndGet(), Math::max);
                    CheapWaiting.waitFor(Duration.ofMillis(500));
                    waitingNow.decrementAndGet();
                }));
            }
            for (Future<?> f : futures) f.get();
        }
        // Not a timing: a fixed pool of 200 could never have more than 200 waiting at once.
        assertTrue(maxWaiting.get() > 200, "max waiting at once: " + maxWaiting.get());
    }

    @Test
    void virtualThreadsAreDaemonsAndNamedEmpty() throws InterruptedException {
        Thread vt = Thread.ofVirtual().unstarted(() -> { });
        assertTrue(vt.isVirtual());
        assertTrue(vt.isDaemon());
        assertEquals("", vt.getName());
    }

    @Test
    void synchronizedPinsOnJava21To23ButNotFrom24() throws Exception {
        int pinned = Pinning.pinnedEvents(true, 5, 50);
        if (Runtime.version().feature() >= 24) {
            assertEquals(0, pinned, "JEP 491: virtual threads unmount inside synchronized");
        } else {
            assertTrue(pinned > 0, "blocking inside synchronized pins the carrier before Java 24");
        }
    }

    @Test
    void reentrantLockNeverPins() throws Exception {
        assertEquals(0, Pinning.pinnedEvents(false, 5, 50));
    }

    @Test
    void semaphoreCapsHowManyThreadsReachTheResource() throws Exception {
        Bulkhead db = new Bulkhead(20);
        AtomicInteger inUse = new AtomicInteger();
        AtomicInteger maxInUse = new AtomicInteger();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < 1_000; i++) {
                futures.add(executor.submit(() -> db.call(() -> {
                    maxInUse.accumulateAndGet(inUse.incrementAndGet(), Math::max);
                    CheapWaiting.waitFor(Duration.ofMillis(5));
                    inUse.decrementAndGet();
                    return 1;
                })));
            }
            int total = 0;
            for (Future<Integer> f : futures) total += f.get();
            assertEquals(1_000, total);
        }
        assertTrue(maxInUse.get() <= 20, "max in use: " + maxInUse.get());
    }
}
