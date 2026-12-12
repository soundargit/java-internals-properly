package properly.part04;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicIntegerArray;

/**
 * What volatile doesn't give you: atomic compound updates. Plus the 64-bit question: the JLS
 * lets a non-volatile long write be split in two, while volatile long writes are always atomic.
 *
 * <pre>java -cp part-04-volatile-happens-before/target/classes properly.part04.Atomicity</pre>
 */
public final class Atomicity {

    static volatile int volatileCount;
    static long plainLong;
    static volatile long volatileLong;

    /** 4 threads x perThread {@code volatileCount++}. */
    static int volatileIncrement(int perThread) throws InterruptedException {
        volatileCount = 0;
        runOnFourThreads(() -> {
            for (int i = 0; i < perThread; i++) volatileCount++;
        });
        return volatileCount;
    }

    /** 4 threads x perThread {@code incrementAndGet()}. */
    static int atomicIncrement(int perThread) throws InterruptedException {
        AtomicInteger count = new AtomicInteger();
        runOnFourThreads(() -> {
            for (int i = 0; i < perThread; i++) count.incrementAndGet();
        });
        return count.get();
    }

    /** 4 threads each increment every element of an AtomicIntegerArray perThread times; returns the total. */
    static long atomicArrayTotal(int length, int perThread) throws InterruptedException {
        AtomicIntegerArray values = new AtomicIntegerArray(length);
        runOnFourThreads(() -> {
            for (int i = 0; i < perThread; i++) values.incrementAndGet(i % length);
        });
        long total = 0;
        for (int i = 0; i < length; i++) total += values.get(i);
        return total;
    }

    /**
     * Two writers store 0 and -1 (all bits clear, all bits set) while a reader checks for any
     * other value, which could only be half of one write and half of the other.
     */
    static long tornReads(boolean useVolatile, long reads) throws InterruptedException {
        // The stop flag is volatile so the writers really stop, and the reader reads it on
        // every pass so the JIT can't hoist the plain long read out of the loop.
        TearingRun run = new TearingRun();
        Thread zeros = new Thread(() -> {
            while (!run.stop) {
                if (useVolatile) volatileLong = 0L;
                else plainLong = 0L;
            }
        });
        Thread ones = new Thread(() -> {
            while (!run.stop) {
                if (useVolatile) volatileLong = -1L;
                else plainLong = -1L;
            }
        });
        zeros.setDaemon(true);
        ones.setDaemon(true);
        zeros.start();
        ones.start();
        long torn = 0;
        for (long i = 0; i < reads && !run.stop; i++) {
            long v = useVolatile ? volatileLong : plainLong;
            if (v != 0L && v != -1L) torn++;
        }
        run.stop = true;
        zeros.join();
        ones.join();
        return torn;
    }

    private static final class TearingRun {
        volatile boolean stop;
    }

    static void runOnFourThreads(Runnable work) throws InterruptedException {
        Thread[] threads = new Thread[4];
        for (int i = 0; i < threads.length; i++) {
            threads[i] = new Thread(work);
            threads[i].start();
        }
        for (Thread t : threads) t.join();
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.printf("volatile int ++, 4 threads x 1M: %,d (expected 4,000,000)%n", volatileIncrement(1_000_000));
        System.out.printf("AtomicInteger, 4 threads x 1M:   %,d%n", atomicIncrement(1_000_000));
        System.out.printf("AtomicIntegerArray, 4 threads x 1M over 16 elements: %,d%n", atomicArrayTotal(16, 1_000_000));
        System.out.printf("torn reads of a plain long in 100M reads:    %d (allowed by the JLS; rare on 64-bit JVMs)%n", tornReads(false, 100_000_000L));
        System.out.printf("torn reads of a volatile long in 100M reads: %d (never allowed)%n", tornReads(true, 100_000_000L));
        System.out.println("JVM: " + System.getProperty("os.arch") + ", " + System.getProperty("sun.arch.data.model") + "-bit");
    }

    private Atomicity() {
    }
}
