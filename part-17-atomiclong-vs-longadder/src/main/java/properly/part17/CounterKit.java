package properly.part17;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;
import java.util.concurrent.locks.ReentrantLock;

/** Part 17's copy-paste kit as compilable, tested classes. */
public final class CounterKit {

    /** Metrics: many writers, occasional reader. {@code count()} is not a snapshot. */
    public static final class RequestMetrics {
        private final LongAdder requests = new LongAdder();

        public void onRequest() {
            requests.increment();
        }

        public long count() {
            return requests.sum();
        }
    }

    /** Unique IDs and sequence numbers: use the value the atomic returns. */
    public static final class IdSequence {
        private final AtomicLong seq = new AtomicLong();

        public long nextId() {
            return seq.incrementAndGet();
        }
    }

    /** A limit: decide on the value you got back, in one atomic step. */
    public static final class Limiter {
        private final long limit;
        private final AtomicLong used = new AtomicLong();

        public Limiter(long limit) {
            this.limit = limit;
        }

        public boolean tryAcquire() {
            return used.getAndUpdate(n -> n < limit ? n + 1 : n) < limit;
        }

        public long used() {
            return used.get();
        }
    }

    /** Several fields that must change together: one lock around all of them. */
    public static final class Accounts {
        private final ReentrantLock lock = new ReentrantLock(); // non-fair by default
        private long from;
        private long to;

        public Accounts(long from, long to) {
            this.from = from;
            this.to = to;
        }

        public void transfer(long amount) {
            lock.lock();
            try {
                from -= amount;
                to += amount;
            } finally {
                lock.unlock();
            }
        }

        public long total() {
            lock.lock();
            try {
                return from + to;
            } finally {
                lock.unlock();
            }
        }
    }

    private CounterKit() {
    }
}
