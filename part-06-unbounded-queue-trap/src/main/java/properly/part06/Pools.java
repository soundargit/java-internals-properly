package properly.part06;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.LongAdder;

/** Part 6's fix as code: a bounded queue, a deliberate rejection policy, named threads, metrics. */
public final class Pools {

    /** Counts rejections, then delegates to the real policy, so the count can be exported. */
    public static final class CountingRejectionHandler implements RejectedExecutionHandler {
        private final RejectedExecutionHandler delegate;
        private final LongAdder rejected = new LongAdder();

        public CountingRejectionHandler(RejectedExecutionHandler delegate) {
            this.delegate = delegate;
        }

        @Override
        public void rejectedExecution(Runnable task, ThreadPoolExecutor pool) {
            rejected.increment();
            delegate.rejectedExecution(task, pool);
        }

        public long rejected() {
            return rejected.sum();
        }
    }

    /** The pool from the article: 8 threads, a queue of 200, caller-runs when full. */
    public static ThreadPoolExecutor paymentsPool(CountingRejectionHandler handler) {
        return new ThreadPoolExecutor(
                8, 8,
                60, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(200),
                Thread.ofPlatform().name("payments-worker-", 0).factory(),
                handler);
    }

    /** The three numbers to export for every pool. */
    public record Saturation(int queueDepth, int activeThreads, long rejected) {
        public static Saturation of(ThreadPoolExecutor pool, CountingRejectionHandler handler) {
            return new Saturation(pool.getQueue().size(), pool.getActiveCount(), handler.rejected());
        }
    }

    private Pools() {
    }
}
