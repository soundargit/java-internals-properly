package properly.part17;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * The hand-written harness behind Part 17's table: 20 million increments split across 1, 2,
 * 4 and 8 platform threads, checked for lost updates, median of 7 runs, in millions of
 * increments per second. Then the read cost of {@code LongAdder.sum()} against
 * {@code AtomicLong.get()}.
 *
 * <pre>
 * java -cp part-17-atomiclong-vs-longadder/target/classes properly.part17.CounterHarness
 * java -XX:-EliminateLocks -cp part-17-atomiclong-vs-longadder/target/classes properly.part17.CounterHarness
 * </pre>
 *
 * The second command switches off lock elimination, which is what made single-thread
 * synchronized look fastest (Finding 1). Read the numbers as shapes, not constants; the JMH
 * benchmarks in {@code properly.part17.jmh} are the careful version.
 */
public final class CounterHarness {

    interface Counter {
        void increment();

        long get();
    }

    static final class SynchronizedCounter implements Counter {
        private long value;

        @Override
        public synchronized void increment() {
            value++;
        }

        @Override
        public synchronized long get() {
            return value;
        }
    }

    static final class LockCounter implements Counter {
        private final ReentrantLock lock;
        private long value;

        LockCounter(boolean fair) {
            lock = new ReentrantLock(fair);
        }

        @Override
        public void increment() {
            lock.lock();
            try {
                value++;
            } finally {
                lock.unlock();
            }
        }

        @Override
        public long get() {
            lock.lock();
            try {
                return value;
            } finally {
                lock.unlock();
            }
        }
    }

    static final class AtomicCounter implements Counter {
        private final AtomicLong value = new AtomicLong();

        @Override
        public void increment() {
            value.incrementAndGet();
        }

        @Override
        public long get() {
            return value.get();
        }
    }

    static final class AdderCounter implements Counter {
        private final LongAdder value = new LongAdder();

        @Override
        public void increment() {
            value.increment();
        }

        @Override
        public long get() {
            return value.sum();
        }
    }

    /** Runs {@code perThread} increments on each of {@code threads} threads; returns elapsed nanoseconds. */
    static long run(Counter counter, int threads, int perThread) throws InterruptedException {
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        for (int t = 0; t < threads; t++) {
            Thread worker = new Thread(() -> {
                try {
                    start.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                for (int i = 0; i < perThread; i++) counter.increment();
                done.countDown();
            });
            worker.start();
        }
        long begin = System.nanoTime();
        start.countDown();
        done.await();
        long elapsed = System.nanoTime() - begin;
        long expected = (long) threads * perThread;
        if (counter.get() != expected) {
            throw new AssertionError("lost updates: " + counter.get() + " of " + expected);
        }
        return elapsed;
    }

    public static void main(String[] args) throws InterruptedException {
        int total = 20_000_000;
        String[] names = {"synchronized", "ReentrantLock", "AtomicLong", "LongAdder"};
        List<Supplier<Counter>> makers = List.of(
                SynchronizedCounter::new, () -> new LockCounter(false), AtomicCounter::new, AdderCounter::new);

        System.out.println("millions of increments per second (median of 7 runs)");
        for (int threads : new int[] {1, 2, 4, 8}) {
            StringBuilder line = new StringBuilder(String.format("%d thread(s): ", threads));
            for (int k = 0; k < names.length; k++) {
                long[] runs = new long[7];
                for (int r = 0; r < runs.length; r++) runs[r] = run(makers.get(k).get(), threads, total / threads);
                Arrays.sort(runs);
                line.append(String.format("%s %.0f   ", names[k], total / (runs[3] / 1e9) / 1e6));
            }
            System.out.println(line);
        }

        // Finding 5: reads. Fill both counters from 8 threads so the adder has cells.
        LongAdder adder = new LongAdder();
        AtomicLong atomic = new AtomicLong();
        Thread[] writers = new Thread[8];
        for (int i = 0; i < writers.length; i++) {
            writers[i] = new Thread(() -> {
                for (int j = 0; j < 1_000_000; j++) {
                    adder.increment();
                    atomic.incrementAndGet();
                }
            });
            writers[i].start();
        }
        for (Thread w : writers) w.join();

        long sink = 0;
        for (int warm = 0; warm < 5; warm++) {
            for (int i = 0; i < 10_000_000; i++) sink += adder.sum();
            for (int i = 0; i < 10_000_000; i++) sink += atomic.get();
        }
        long t0 = System.nanoTime();
        for (int i = 0; i < 10_000_000; i++) sink += adder.sum();
        long adderNs = System.nanoTime() - t0;
        t0 = System.nanoTime();
        for (int i = 0; i < 10_000_000; i++) sink += atomic.get();
        long atomicNs = System.nanoTime() - t0;
        System.out.printf("read 10M times: LongAdder.sum() %d ms, AtomicLong.get() %d ms (sink %d)%n",
                adderNs / 1_000_000, atomicNs / 1_000_000, sink & 1);
    }

    private CounterHarness() {
    }
}
