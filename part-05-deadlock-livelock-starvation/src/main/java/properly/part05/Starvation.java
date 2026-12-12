package properly.part05;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Starvation in miniature: two "hog" threads take a lock over and over, and a third thread
 * asks for it once. With a non-fair lock, a running hog can grab the lock straight back, so
 * the waiter is overtaken again and again. A fair lock serves the longest waiter.
 *
 * <pre>java -cp part-05-deadlock-livelock-starvation/target/classes properly.part05.Starvation</pre>
 */
public final class Starvation {

    /** Returns how many times the hogs took the lock between the waiter asking and getting it. */
    static long overtakes(boolean fair) throws InterruptedException {
        ReentrantLock lock = new ReentrantLock(fair);
        AtomicLong acquisitions = new AtomicLong();
        Starvation.Flag stop = new Starvation.Flag();
        Runnable hog = () -> {
            while (!stop.value) {
                lock.lock();
                try {
                    acquisitions.incrementAndGet();
                    busyWork();
                } finally {
                    lock.unlock();
                }
            }
        };
        Thread h1 = new Thread(hog, "hog-1");
        Thread h2 = new Thread(hog, "hog-2");
        h1.start();
        h2.start();
        Thread.sleep(200); // let the hogs settle into their loop

        long before = acquisitions.get();
        lock.lock(); // the waiter
        long after = acquisitions.get();
        lock.unlock();

        stop.value = true;
        h1.join();
        h2.join();
        return after - before;
    }

    private static void busyWork() {
        long x = 0;
        for (int i = 0; i < 2_000; i++) x += i;
        if (x == 42) System.out.print("");
    }

    static final class Flag {
        volatile boolean value;
    }

    public static void main(String[] args) throws InterruptedException {
        for (int run = 0; run < 3; run++) {
            System.out.printf("non-fair lock: the waiter was overtaken %,d times; fair lock: %,d times%n",
                    overtakes(false), overtakes(true));
        }
    }

    private Starvation() {
    }
}
