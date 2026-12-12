package properly.part17;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

/** Facts that hold on every machine: the four correct counters never lose an update. */
class CounterCorrectnessTest {

    @Test
    void allFourCountersAreExactUnderContention() throws InterruptedException {
        CounterHarness.Counter[] counters = {
                new CounterHarness.SynchronizedCounter(),
                new CounterHarness.LockCounter(false),
                new CounterHarness.LockCounter(true),
                new CounterHarness.AtomicCounter(),
                new CounterHarness.AdderCounter()};
        for (CounterHarness.Counter counter : counters) {
            // run() itself throws if an update is lost; check the total too.
            CounterHarness.run(counter, 4, 100_000);
            assertEquals(400_000, counter.get(), counter.getClass().getSimpleName());
        }
    }

    @Test
    void atomicLongIdsAreUnique() throws InterruptedException {
        assertEquals(0, BrokenCounters.atomicLongIdDuplicates(250_000));
    }

    @Test
    void limiterNeverGrantsMoreThanTheLimit() throws InterruptedException {
        CounterKit.Limiter limiter = new CounterKit.Limiter(100);
        AtomicLong granted = new AtomicLong();
        BrokenCounters.runOnFourThreads(() -> {
            for (int i = 0; i < 10_000; i++) {
                if (limiter.tryAcquire()) granted.incrementAndGet();
            }
        });
        assertEquals(100, granted.get());
        assertEquals(100, limiter.used());
    }

    @Test
    void transferKeepsTheTotalConstant() throws InterruptedException {
        CounterKit.Accounts accounts = new CounterKit.Accounts(1_000_000, 0);
        BrokenCounters.runOnFourThreads(() -> {
            for (int i = 0; i < 50_000; i++) accounts.transfer(1);
        });
        assertEquals(1_000_000, accounts.total());
    }

    @Test
    void metricsCountEveryRequestOnceWritersStop() throws InterruptedException {
        CounterKit.RequestMetrics metrics = new CounterKit.RequestMetrics();
        BrokenCounters.runOnFourThreads(() -> {
            for (int i = 0; i < 100_000; i++) metrics.onRequest();
        });
        assertEquals(400_000, metrics.count());
    }

    @Test
    void idSequenceStartsAtOne() {
        CounterKit.IdSequence seq = new CounterKit.IdSequence();
        assertEquals(1, seq.nextId());
        assertTrue(seq.nextId() > 1);
    }
}
