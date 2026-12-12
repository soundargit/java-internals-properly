package properly.part16;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/** One test per trap in Part 16. Each asserts the surprising behaviour, then the fix. */
class EqualityTrapsTest {

    @Test
    void trap1IntegerIdentityBreaksAt128() {
        Integer a = 127, b = 127, c = 128, d = 128;
        assertSame(a, b);              // cached: -128 to 127 is guaranteed
        assertNotSame(c, d);           // default HotSpot cache stops at 127
        assertEquals(c, d);            // the fix: equals
    }

    @Test
    void trap1TheCacheBoundaryIsAJvmFlag() throws IOException, InterruptedException {
        assertEquals("128 == 128: false", runBoxCache());
        assertEquals("128 == 128: true", runBoxCache("-XX:AutoBoxCacheMax=1000"));
    }

    @Test
    @SuppressWarnings("unlikely-arg-type")
    void trap2IntKeyNeverMatchesLongKey() {
        Map<Long, String> users = new HashMap<>();
        users.put(1L, "alice");
        int id = 1;
        assertNull(users.get(id));
        assertEquals("alice", users.get(1L));
        assertFalse(Long.valueOf(1).equals(1));

        Map<UserId, String> typed = new HashMap<>();
        typed.put(new UserId(1), "alice");
        assertEquals("alice", typed.get(new UserId(id)));   // get(id) would not compile
    }

    @Test
    void trap3BigDecimalHasTwoKindsOfEqual() {
        BigDecimal x = new BigDecimal("1.0"), y = new BigDecimal("1.00");
        assertNotEquals(x, y);
        assertEquals(0, x.compareTo(y));
        assertEquals(2, new HashSet<>(List.of(x, y)).size());
        assertEquals(1, new TreeSet<>(List.of(x, y)).size());

        // The fix: normalise the key as it enters the system.
        assertEquals(x.stripTrailingZeros(), y.stripTrailingZeros());
        assertEquals(x.setScale(2, RoundingMode.HALF_EVEN), y.setScale(2, RoundingMode.HALF_EVEN));
    }

    @Test
    void trap4DoubleConstructorKeepsTheBinaryError() {
        assertEquals("0.1000000000000000055511151231257827021181583404541015625", new BigDecimal(0.1).toString());
        assertEquals("0.1", BigDecimal.valueOf(0.1).toString());
        assertEquals("0.1", new BigDecimal("0.1").toString());
        assertNotEquals(new BigDecimal("0.1"), new BigDecimal(0.1));
        assertNotEquals(0.3, 0.1 + 0.2);
        assertEquals(0.30000000000000004, 0.1 + 0.2);
    }

    @Test
    void trap5AllFieldsEqualityStrandsTheEntityAfterSave() {
        Set<AllFieldsOrder> pending = new HashSet<>();
        AllFieldsOrder order = new AllFieldsOrder("ORD-42");
        pending.add(order);
        order.id = 1001L;

        assertFalse(pending.contains(order));
        assertFalse(pending.remove(order));
        assertEquals(1, pending.size());
    }

    @Test
    void trap5BusinessKeyEqualitySurvivesTheSave() {
        Set<BusinessKeyOrder> pending = new HashSet<>();
        BusinessKeyOrder order = new BusinessKeyOrder("ORD-42");
        pending.add(order);
        order.id = 1001L;

        assertTrue(pending.contains(order));
        assertTrue(pending.remove(order));
        assertTrue(pending.isEmpty());
    }

    @Test
    void bonusNaNAndNegativeZero() {
        assertFalse(Double.NaN == Double.NaN);
        assertTrue(Double.valueOf(Double.NaN).equals(Double.NaN));
        assertTrue(0.0 == -0.0);
        assertFalse(Double.valueOf(0.0).equals(-0.0));
    }

    /** Runs BoxCache in a fresh JVM with the given flags and returns its output line. */
    private static String runBoxCache(String... jvmFlags) throws IOException, InterruptedException {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        List<String> command = new java.util.ArrayList<>();
        command.add(java);
        command.addAll(List.of(jvmFlags));
        command.addAll(List.of("-cp", System.getProperty("java.class.path"), BoxCache.class.getName()));
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes()).strip();
        process.waitFor();
        // Drop JVM notices such as "Picked up JAVA_TOOL_OPTIONS".
        return output.lines().filter(line -> line.startsWith("128")).findFirst().orElse(output);
    }
}
