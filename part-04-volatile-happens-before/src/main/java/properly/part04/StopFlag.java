package properly.part04;

/**
 * Part 4's opening bug: a loop that checks a plain boolean may never see another thread
 * set it to false. Once the JIT compiles the loop, it can read the field once and keep it in
 * a register, so the loop becomes {@code while (true)}.
 *
 * <pre>java -cp part-04-volatile-happens-before/target/classes properly.part04.StopFlag</pre>
 *
 * Whether the plain loop hangs depends on the JIT: it usually does on HotSpot once C2 has
 * compiled the loop, and it never does with {@code -Xint}. That's the point: the code is
 * wrong either way, and only sometimes visibly.
 */
public final class StopFlag {

    static final class PlainWorker implements Runnable {
        private boolean running = true;
        long iterations;

        @Override
        public void run() {
            while (running) {
                iterations++;
            }
        }

        void stop() {
            running = false;
        }
    }

    static final class VolatileWorker implements Runnable {
        private volatile boolean running = true;
        long iterations;

        @Override
        public void run() {
            while (running) {
                iterations++;
            }
        }

        void stop() {
            running = false;
        }
    }

    /**
     * Starts the worker on a daemon thread, lets it run, calls stop, and waits up to
     * {@code waitMillis}. Returns true if the thread stopped.
     */
    static boolean stopsAfter(Runnable worker, Runnable stop, long runMillis, long waitMillis) throws InterruptedException {
        Thread thread = new Thread(worker, "worker");
        thread.setDaemon(true); // a stuck worker mustn't keep the JVM alive
        thread.start();
        Thread.sleep(runMillis);
        stop.run();
        thread.join(waitMillis);
        return !thread.isAlive();
    }

    public static void main(String[] args) throws InterruptedException {
        PlainWorker plain = new PlainWorker();
        boolean plainStopped = stopsAfter(plain, plain::stop, 1_000, 2_000);
        System.out.println("plain boolean:    " + (plainStopped ? "stopped" : "still running 2 s after stop()"));

        VolatileWorker vol = new VolatileWorker();
        boolean volatileStopped = stopsAfter(vol, vol::stop, 1_000, 2_000);
        System.out.println("volatile boolean: " + (volatileStopped ? "stopped" : "still running 2 s after stop()"));
    }

    private StopFlag() {
    }
}
