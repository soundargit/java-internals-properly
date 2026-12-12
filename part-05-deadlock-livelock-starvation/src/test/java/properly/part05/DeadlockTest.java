package properly.part05;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import org.junit.jupiter.api.Test;

class DeadlockTest {

    @Test
    void findDeadlockedThreadsSeesMonitorsAndLocks() throws InterruptedException {
        DeadlockDetector.monitorDeadlock("dl-monitor");
        DeadlockDetector.lockDeadlock("dl-lock");

        List<String> all = DeadlockDetector.deadlockedThreadNames(false);
        assertTrue(all.containsAll(List.of("dl-monitor-A", "dl-monitor-B", "dl-lock-A", "dl-lock-B")), all.toString());

        List<String> monitorsOnly = DeadlockDetector.deadlockedThreadNames(true);
        assertTrue(monitorsOnly.containsAll(List.of("dl-monitor-A", "dl-monitor-B")), monitorsOnly.toString());
        assertFalse(monitorsOnly.contains("dl-lock-A"), "the old finder can't see ReentrantLock deadlocks");
    }

    @Test
    void lockOrderingMakesOppositeTransfersSafe() throws InterruptedException {
        Account x = new Account(1, 1_000_000);
        Account y = new Account(2, 1_000_000);
        Thread a = new Thread(() -> {
            for (int i = 0; i < 100_000; i++) Account.transferOrdered(x, y, 1);
        });
        Thread b = new Thread(() -> {
            for (int i = 0; i < 100_000; i++) Account.transferOrdered(y, x, 1);
        });
        a.start();
        b.start();
        a.join(30_000);
        b.join(30_000);
        assertFalse(a.isAlive() || b.isAlive(), "ordered transfers must never deadlock");
        assertEquals(2_000_000, x.balance() + y.balance());
    }

    @Test
    void tryLockWithJitterCompletesOppositeTransfers() throws InterruptedException {
        Account x = new Account(1, 1_000);
        Account y = new Account(2, 1_000);
        List<Boolean> results = new ArrayList<>();
        CountDownLatch start = new CountDownLatch(1);
        Runnable xy = () -> run(start, () -> {
            for (int i = 0; i < 200; i++) record(results, Account.transferTryLock(x, y, 1));
        });
        Runnable yx = () -> run(start, () -> {
            for (int i = 0; i < 200; i++) record(results, Account.transferTryLock(y, x, 1));
        });
        Thread a = new Thread(xy);
        Thread b = new Thread(yx);
        a.start();
        b.start();
        start.countDown();
        a.join(60_000);
        b.join(60_000);
        assertFalse(a.isAlive() || b.isAlive());
        synchronized (results) {
            assertEquals(400, results.size());
            assertTrue(results.stream().allMatch(ok -> ok), "every transfer succeeded within its retries");
        }
        assertEquals(2_000, x.balance() + y.balance());
    }

    @Test
    void newStyleThreadDumpShowsParkedVirtualThreads() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        try {
            VirtualThreadDump.parkedVirtualThread("parked-vt-under-test", release);
            assertFalse(VirtualThreadDump.classicDumpShows("parked-vt-under-test"));
            assertTrue(VirtualThreadDump.newDumpShows("parked-vt-under-test"));
        } finally {
            release.countDown();
        }
    }

    interface Body {
        void run() throws InterruptedException;
    }

    private static void run(CountDownLatch start, Body body) {
        try {
            start.await();
            body.run();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void record(List<Boolean> results, boolean ok) {
        synchronized (results) {
            results.add(ok);
        }
    }
}
