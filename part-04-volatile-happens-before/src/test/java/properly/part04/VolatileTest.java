package properly.part04;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Test;

/**
 * What Part 4 says volatile, locks and class initialisation guarantee. The plain-boolean
 * loop that never stops isn't a test: it depends on the JIT, and a stuck thread would burn a
 * CPU for the rest of the run. Run StopFlag's main to see it.
 */
class VolatileTest {

    @Test
    void volatileFlagStopsTheLoop() throws InterruptedException {
        StopFlag.VolatileWorker worker = new StopFlag.VolatileWorker();
        assertTrue(StopFlag.stopsAfter(worker, worker::stop, 300, 5_000));
        assertTrue(worker.iterations > 0);
    }

    @Test
    void volatileWritePublishesEarlierPlainWrites() throws InterruptedException {
        assertEquals(0, Publication.staleReads(2_000));
    }

    @Test
    void doubleCheckedLockingBuildsOneFullyConstructedInstance() throws InterruptedException {
        Set<Singletons.DclConfig> seen = ConcurrentHashMap.newKeySet();
        Set<String> regions = ConcurrentHashMap.newKeySet();
        Atomicity.runOnFourThreads(() -> {
            for (int i = 0; i < 10_000; i++) {
                Singletons.DclConfig c = Singletons.DclConfig.getInstance();
                seen.add(c);
                regions.add(String.valueOf(c.region()));
            }
        });
        assertEquals(1, seen.size());
        assertEquals(Set.of("eu-west-2"), regions);
        assertEquals(1, Singletons.DclConfig.CONSTRUCTED.get());
    }

    @Test
    void holderIdiomIsLazyAndBuildsOnce() throws InterruptedException {
        assertEquals("holder idiom", Singletons.HolderConfig.describe());
        assertEquals(0, Singletons.HolderConfig.CONSTRUCTED.get(), "using the outer class doesn't initialise Holder");

        Set<Singletons.HolderConfig> seen = ConcurrentHashMap.newKeySet();
        Atomicity.runOnFourThreads(() -> {
            for (int i = 0; i < 10_000; i++) seen.add(Singletons.HolderConfig.getInstance());
        });
        assertEquals(1, seen.size());
        assertEquals(1, Singletons.HolderConfig.CONSTRUCTED.get());
    }

    @Test
    void enumSingletonIsOneInstance() {
        assertSame(Singletons.EnumConfig.INSTANCE, Singletons.EnumConfig.valueOf("INSTANCE"));
    }

    @Test
    void atomicsAreExactUnderContention() throws InterruptedException {
        assertEquals(400_000, Atomicity.atomicIncrement(100_000));
        assertEquals(400_000, Atomicity.atomicArrayTotal(16, 100_000));
    }

    @Test
    void volatileLongIsNeverTorn() throws InterruptedException {
        assertEquals(0, Atomicity.tornReads(true, 20_000_000L));
    }
}
