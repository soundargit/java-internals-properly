package properly.part02;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Test;

class UnsafeSharingTest {

    @Test
    void concurrentHashMapKeepsEveryEntry() throws InterruptedException {
        assertEquals(100_000, UnsafeSharedHashMap.concurrentPuts(new ConcurrentHashMap<>(), 25_000));
    }

    /** A race is allowed, not guaranteed: up to five attempts, and one must lose entries. */
    @Test
    void sharedHashMapLosesEntries() throws InterruptedException {
        assumeTrue(Runtime.getRuntime().availableProcessors() >= 2, "races need at least two cores");
        boolean broken = false;
        for (int attempt = 0; attempt < 5 && !broken; attempt++) {
            broken = UnsafeSharedHashMap.concurrentPuts(new HashMap<>(), 25_000) != 100_000;
        }
        assertTrue(broken, "expected concurrent puts into a HashMap to lose entries or fail");
    }
}
