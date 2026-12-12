package properly.part17;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

/**
 * The three mistakes from Part 17, each run on 4 threads:
 * <ul>
 *   <li>{@code volatile long count; count++} loses updates (article: 1,929,455 of 4,000,000)</li>
 *   <li>{@code counter.set(counter.get() + 1)} loses updates (article: 2,057,361)</li>
 *   <li>{@code adder.increment(); adder.sum()} as an ID hands out duplicates (article: 20,747)</li>
 * </ul>
 *
 * <pre>java -cp part-17-atomiclong-vs-longadder/target/classes properly.part17.BrokenCounters</pre>
 */
public final class BrokenCounters {

    static volatile long volatileCount;

    /** 4 threads x perThread {@code volatileCount++}; returns the final count. */
    static long volatileIncrement(int perThread) throws InterruptedException {
        volatileCount = 0;
        runOnFourThreads(() -> {
            for (int i = 0; i < perThread; i++) volatileCount++;
        });
        return volatileCount;
    }

    /** 4 threads x perThread {@code set(get() + 1)}; returns the final value. */
    static long getThenSet(int perThread) throws InterruptedException {
        AtomicLong counter = new AtomicLong();
        runOnFourThreads(() -> {
            for (int i = 0; i < perThread; i++) counter.set(counter.get() + 1);
        });
        return counter.get();
    }

    /** 4 threads x perThread {@code increment(); sum()}; returns how many IDs were duplicates. */
    static long longAdderIdDuplicates(int perThread) throws InterruptedException {
        LongAdder adder = new LongAdder();
        Set<Long> ids = ConcurrentHashMap.newKeySet();
        AtomicLong duplicates = new AtomicLong();
        runOnFourThreads(() -> {
            for (int i = 0; i < perThread; i++) {
                adder.increment();
                if (!ids.add(adder.sum())) duplicates.incrementAndGet();
            }
        });
        return duplicates.get();
    }

    /** 4 threads x perThread {@code incrementAndGet()}; returns how many IDs were duplicates. */
    static long atomicLongIdDuplicates(int perThread) throws InterruptedException {
        AtomicLong seq = new AtomicLong();
        Set<Long> ids = ConcurrentHashMap.newKeySet();
        AtomicLong duplicates = new AtomicLong();
        runOnFourThreads(() -> {
            for (int i = 0; i < perThread; i++) {
                if (!ids.add(seq.incrementAndGet())) duplicates.incrementAndGet();
            }
        });
        return duplicates.get();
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
        System.out.printf("volatile long ++, 4 threads x 1M:        %,d (expected 4,000,000)%n", volatileIncrement(1_000_000));
        System.out.printf("AtomicLong set(get() + 1), 4 threads x 1M: %,d (expected 4,000,000)%n", getThenSet(1_000_000));
        System.out.printf("LongAdder increment(); sum() as IDs:      %,d duplicates in 1,000,000%n", longAdderIdDuplicates(250_000));
        System.out.printf("AtomicLong incrementAndGet() as IDs:      %,d duplicates in 1,000,000%n", atomicLongIdDuplicates(250_000));
    }

    private BrokenCounters() {
    }
}
