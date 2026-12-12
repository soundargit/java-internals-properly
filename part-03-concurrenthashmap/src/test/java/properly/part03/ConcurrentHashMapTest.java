package properly.part03;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

/** What ConcurrentHashMap guarantees, and the fixes from Part 3. */
class ConcurrentHashMapTest {

    @Test
    void computeIfAbsentRunsTheLoaderOncePerKey() throws InterruptedException {
        assertEquals(1, CheckThenAct.computeIfAbsent(8));
    }

    @Test
    void mergeLosesNoUpdates() throws InterruptedException {
        assertEquals(400_000, CheckThenAct.merge(4, 100_000));
    }

    @Test
    void longAdderValueLosesNoUpdates() throws InterruptedException {
        assertEquals(400_000, CheckThenAct.longAdderValue(4, 100_000));
    }

    @Test
    void putIfAbsentKeepsTheFirstValue() {
        ConcurrentHashMap<String, String> map = new ConcurrentHashMap<>();
        assertEquals(null, map.putIfAbsent("k", "first"));
        assertEquals("first", map.putIfAbsent("k", "second"));
        assertEquals("first", map.get("k"));
    }

    @Test
    void nullKeysAndValuesAreRejected() {
        Map<String, String> map = new ConcurrentHashMap<>();
        assertThrows(NullPointerException.class, () -> map.put(null, "v"));
        assertThrows(NullPointerException.class, () -> map.put("k", null));
        assertThrows(NullPointerException.class, () -> map.get(null));
    }

    @Test
    void iteratorsAreWeaklyConsistentNotFailFast() {
        Map<Integer, Integer> plain = new HashMap<>(Map.of(1, 1, 2, 2, 3, 3));
        assertThrows(ConcurrentModificationException.class, () -> {
            for (Integer k : plain.keySet()) plain.put(k + 100, 0);
        });

        Map<Integer, Integer> concurrent = new ConcurrentHashMap<>(Map.of(1, 1, 2, 2, 3, 3));
        assertDoesNotThrow(() -> {
            for (Integer k : concurrent.keySet()) concurrent.put(k + 100, 0);
        });
        assertTrue(concurrent.size() >= 6);
    }

    @Test
    void updatingTheMapInsideComputeIfAbsentIsRefused() {
        ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> map.computeIfAbsent("a", k -> map.computeIfAbsent("a", k2 -> 1)));
        assertEquals("Recursive update", e.getMessage());
    }

    @Test
    void lockedTransferKeepsTheTotalForEveryReader() throws InterruptedException {
        Transfers.LockedAccounts accounts = new Transfers.LockedAccounts(1_000_000, 0);
        AtomicBoolean sawWrongTotal = new AtomicBoolean();
        AtomicBoolean done = new AtomicBoolean();
        Thread reader = new Thread(() -> {
            while (!done.get()) if (accounts.total() != 1_000_000) sawWrongTotal.set(true);
        });
        reader.start();
        CheckThenAct.runTogether(4, () -> {
            for (int i = 0; i < 50_000; i++) accounts.transfer(1);
        });
        done.set(true);
        reader.join();
        assertEquals(1_000_000, accounts.total());
        assertEquals(false, sawWrongTotal.get());
    }
}
