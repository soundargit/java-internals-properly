package properly.part20;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;

/**
 * Part 20, Experiments 1 and 2: Dekker's test. Each thread sets its own flag, then reads the
 * other's. No interleaving of the four lines lets both read 0, yet with plain fields and
 * with release/acquire the hardware sometimes delivers exactly that.
 *
 * <pre>
 * java -cp part-20-memory-model/target/classes properly.part20.Dekker            # 2,000,000 runs of each
 * java -cp part-20-memory-model/target/classes properly.part20.Dekker 500000     # fewer runs
 * </pre>
 *
 * The article measured on x86 (2 vCPUs, JDK 21): plain 37 and 72, release/acquire 44 and 61,
 * volatile 0, in two runs of 2,000,000. Counts vary by machine and run; the volatile count
 * must always be 0. This is a teaching harness. OpenJDK's jcstress is the proper tool, and
 * this module has jcstress versions under src/jcstress (see the README).
 */
public final class Dekker {

    /** One mode of Dekker's test. actor1 and actor2 run on different threads. */
    abstract static class Mode {
        int r1;
        int r2;

        abstract void actor1();

        abstract void actor2();

        abstract void reset();

        boolean bothZero() {
            return r1 == 0 && r2 == 0;
        }
    }

    static final class Plain extends Mode {
        int x;
        int y;

        @Override
        void actor1() {
            x = 1;
            r1 = y;
        }

        @Override
        void actor2() {
            y = 1;
            r2 = x;
        }

        @Override
        void reset() {
            x = 0;
            y = 0;
        }
    }

    static final class Volatile extends Mode {
        volatile int x;
        volatile int y;

        @Override
        void actor1() {
            x = 1;
            r1 = y;
        }

        @Override
        void actor2() {
            y = 1;
            r2 = x;
        }

        @Override
        void reset() {
            x = 0;
            y = 0;
        }
    }

    static final class ReleaseAcquire extends Mode {
        int x;
        int y;
        static final VarHandle X;
        static final VarHandle Y;

        static {
            try {
                MethodHandles.Lookup lookup = MethodHandles.lookup();
                X = lookup.findVarHandle(ReleaseAcquire.class, "x", int.class);
                Y = lookup.findVarHandle(ReleaseAcquire.class, "y", int.class);
            } catch (ReflectiveOperationException e) {
                throw new ExceptionInInitializerError(e);
            }
        }

        @Override
        void actor1() {
            X.setRelease(this, 1);
            r1 = (int) Y.getAcquire(this);
        }

        @Override
        void actor2() {
            Y.setRelease(this, 1);
            r2 = (int) X.getAcquire(this);
        }

        @Override
        void reset() {
            X.setVolatile(this, 0);
            Y.setVolatile(this, 0);
        }
    }

    /**
     * Runs Dekker's test {@code runs} times. A barrier lines both threads up before each
     * attempt; thread 2 checks and resets between attempts.
     *
     * @return how many runs ended with r1 == 0 and r2 == 0
     */
    static long countBothZero(Mode mode, int runs) throws InterruptedException {
        CyclicBarrier barrier = new CyclicBarrier(2);
        long[] bothZero = {0};
        Thread t1 = new Thread(() -> {
            for (int i = 0; i < runs; i++) {
                await(barrier);
                mode.actor1();
                await(barrier);
                await(barrier);
            }
        });
        Thread t2 = new Thread(() -> {
            for (int i = 0; i < runs; i++) {
                await(barrier);
                mode.actor2();
                await(barrier);
                if (mode.bothZero()) bothZero[0]++;
                mode.reset();
                await(barrier);
            }
        });
        t1.start();
        t2.start();
        t1.join();
        t2.join();
        return bothZero[0];
    }

    private static void await(CyclicBarrier barrier) {
        try {
            barrier.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        } catch (BrokenBarrierException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void main(String[] args) throws InterruptedException {
        int runs = args.length > 0 ? Integer.parseInt(args[0]) : 2_000_000;
        System.out.printf("%s, %d CPUs, Java %s%n", System.getProperty("os.arch"),
                Runtime.getRuntime().availableProcessors(), Runtime.version());
        System.out.printf("plain fields:     r1 == 0 && r2 == 0 in %,d of %,d runs%n", countBothZero(new Plain(), runs), runs);
        System.out.printf("release/acquire:  r1 == 0 && r2 == 0 in %,d of %,d runs%n", countBothZero(new ReleaseAcquire(), runs), runs);
        System.out.printf("volatile fields:  r1 == 0 && r2 == 0 in %,d of %,d runs%n", countBothZero(new Volatile(), runs), runs);
    }

    private Dekker() {
    }
}
