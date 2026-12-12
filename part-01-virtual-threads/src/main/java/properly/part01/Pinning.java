package properly.part01;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import jdk.jfr.consumer.RecordingStream;

/**
 * Part 1's pinning rule, by Java version. A virtual thread that blocks inside synchronized pins
 * its carrier on Java 21 to 23; JEP 491 (Java 24) removed that. ReentrantLock never pinned.
 * Detection: the JFR event jdk.VirtualThreadPinned (-Djdk.tracePinnedThreads was removed in 24).
 *
 * <pre>
 * java -cp part-01-virtual-threads/target/classes properly.part01.Pinning
 * java -Djdk.virtualThreadScheduler.parallelism=1 -cp part-01-virtual-threads/target/classes properly.part01.Pinning
 * </pre>
 */
public final class Pinning {

    /**
     * Starts {@code threads} virtual threads that each sleep {@code sleepMillis} while holding
     * their own lock (synchronized or ReentrantLock), and counts jdk.VirtualThreadPinned events.
     */
    static int pinnedEvents(boolean useSynchronized, int threads, long sleepMillis) throws Exception {
        AtomicInteger pinned = new AtomicInteger();
        CountDownLatch streamStarted = new CountDownLatch(1);
        try (RecordingStream rs = new RecordingStream()) {
            rs.enable("jdk.VirtualThreadPinned").withThreshold(Duration.ZERO);
            rs.onEvent("jdk.VirtualThreadPinned", e -> pinned.incrementAndGet());
            rs.onFlush(streamStarted::countDown);
            rs.setMaxAge(Duration.ofSeconds(30));
            rs.startAsync();
            streamStarted.await();

            List<Thread> started = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                Object monitor = new Object();
                ReentrantLock lock = new ReentrantLock();
                started.add(Thread.ofVirtual().start(() -> {
                    if (useSynchronized) {
                        synchronized (monitor) {
                            CheapWaiting.waitFor(Duration.ofMillis(sleepMillis));
                        }
                    } else {
                        lock.lock();
                        try {
                            CheapWaiting.waitFor(Duration.ofMillis(sleepMillis));
                        } finally {
                            lock.unlock();
                        }
                    }
                }));
            }
            for (Thread t : started) t.join();
            // Wait for the stream to deliver everything recorded so far.
            CountDownLatch flushed = new CountDownLatch(2);
            rs.onFlush(flushed::countDown);
            flushed.await();
        }
        return pinned.get();
    }

    /** Elapsed time for {@code threads} virtual threads that each wait inside a lock. */
    static long elapsedMillis(boolean useSynchronized, int threads, long sleepMillis) throws InterruptedException {
        long start = System.nanoTime();
        List<Thread> started = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            Object monitor = new Object();
            ReentrantLock lock = new ReentrantLock();
            started.add(Thread.ofVirtual().start(() -> {
                if (useSynchronized) {
                    synchronized (monitor) {
                        CheapWaiting.waitFor(Duration.ofMillis(sleepMillis));
                    }
                } else {
                    lock.lock();
                    try {
                        CheapWaiting.waitFor(Duration.ofMillis(sleepMillis));
                    } finally {
                        lock.unlock();
                    }
                }
            }));
        }
        for (Thread t : started) t.join();
        return (System.nanoTime() - start) / 1_000_000;
    }

    public static void main(String[] args) throws Exception {
        System.out.println("Java " + Runtime.version().feature() + ", carriers: "
                + System.getProperty("jdk.virtualThreadScheduler.parallelism", String.valueOf(Runtime.getRuntime().availableProcessors())));
        System.out.printf("jdk.VirtualThreadPinned events, 10 threads waiting inside synchronized: %d%n", pinnedEvents(true, 10, 50));
        System.out.printf("jdk.VirtualThreadPinned events, 10 threads waiting inside ReentrantLock: %d%n", pinnedEvents(false, 10, 50));
        System.out.printf("100 threads x 100 ms wait inside synchronized:  %,d ms%n", elapsedMillis(true, 100, 100));
        System.out.printf("100 threads x 100 ms wait inside ReentrantLock: %,d ms%n", elapsedMillis(false, 100, 100));
    }

    private Pinning() {
    }
}
