package properly.part05;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Creates a real deadlock, then finds it from inside the JVM with
 * {@link ThreadMXBean#findDeadlockedThreads()}, which sees both {@code synchronized} monitors
 * and ownable synchronizers such as ReentrantLock. The older
 * {@code findMonitorDeadlockedThreads()} sees only monitors.
 *
 * <pre>java -cp part-05-deadlock-livelock-starvation/target/classes properly.part05.DeadlockDetector</pre>
 *
 * While it waits, {@code jcmd <pid> Thread.print} reports "Found one Java-level deadlock".
 */
public final class DeadlockDetector {

    /** Starts two daemon threads that deadlock on monitors; returns once both are stuck. */
    static List<Thread> monitorDeadlock(String prefix) throws InterruptedException {
        Object x = new Object();
        Object y = new Object();
        CountDownLatch bothHoldFirst = new CountDownLatch(2);
        Thread a = daemon(prefix + "-A", () -> {
            synchronized (x) {
                arrive(bothHoldFirst);
                synchronized (y) {
                    // never reached
                }
            }
        });
        Thread b = daemon(prefix + "-B", () -> {
            synchronized (y) {
                arrive(bothHoldFirst);
                synchronized (x) {
                    // never reached
                }
            }
        });
        a.start();
        b.start();
        bothHoldFirst.await();
        waitUntilBlocked(a, b);
        return List.of(a, b);
    }

    /** The same deadlock with ReentrantLock instead of synchronized. */
    static List<Thread> lockDeadlock(String prefix) throws InterruptedException {
        Lock x = new ReentrantLock();
        Lock y = new ReentrantLock();
        CountDownLatch bothHoldFirst = new CountDownLatch(2);
        Thread a = daemon(prefix + "-A", () -> {
            x.lock();
            arrive(bothHoldFirst);
            y.lock();
        });
        Thread b = daemon(prefix + "-B", () -> {
            y.lock();
            arrive(bothHoldFirst);
            x.lock();
        });
        a.start();
        b.start();
        bothHoldFirst.await();
        waitUntilBlocked(a, b);
        return List.of(a, b);
    }

    /** Names of the threads the JVM reports as deadlocked, using the given finder. */
    static List<String> deadlockedThreadNames(boolean monitorsOnly) {
        ThreadMXBean mx = ManagementFactory.getThreadMXBean();
        long[] ids = monitorsOnly ? mx.findMonitorDeadlockedThreads() : mx.findDeadlockedThreads();
        List<String> names = new ArrayList<>();
        if (ids == null) return names;
        for (ThreadInfo info : mx.getThreadInfo(ids)) {
            if (info != null) names.add(info.getThreadName());
        }
        return names;
    }

    private static Thread daemon(String name, Runnable body) {
        Thread t = new Thread(body, name);
        t.setDaemon(true); // deadlocked threads must not keep the JVM alive
        return t;
    }

    private static void arrive(CountDownLatch latch) {
        latch.countDown();
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void waitUntilBlocked(Thread... threads) throws InterruptedException {
        for (Thread t : threads) {
            while (t.getState() != Thread.State.BLOCKED && t.getState() != Thread.State.WAITING) Thread.sleep(5);
        }
    }

    public static void main(String[] args) throws InterruptedException {
        monitorDeadlock("transfer-monitor");
        lockDeadlock("transfer-lock");
        System.out.println("findDeadlockedThreads():        " + deadlockedThreadNames(false));
        System.out.println("findMonitorDeadlockedThreads(): " + deadlockedThreadNames(true));
        System.out.println("pid " + ProcessHandle.current().pid() + ": run jcmd <pid> Thread.print now; exiting in 30 s");
        Thread.sleep(30_000);
    }

    private DeadlockDetector() {
    }
}
