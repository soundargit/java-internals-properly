package properly.part09;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.management.HotSpotDiagnosticMXBean;
import java.io.InputStream;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LeakHuntTest {

    @TempDir
    Path work;

    @BeforeEach
    void reset() {
        SessionCache.Leaky.clear();
    }

    @Test
    void twoHistogramsShowTheLeakingClassGrowingByExactlyTheLeakedCount() throws Exception {
        for (int i = 0; i < 1_000; i++) SessionCache.Leaky.onRequest(UUID.randomUUID().toString());
        Map<String, Long> first = Histograms.take();
        for (int i = 0; i < 5_000; i++) SessionCache.Leaky.onRequest(UUID.randomUUID().toString());
        Map<String, Long> second = Histograms.take();

        String session = SessionCache.Session.class.getName();
        assertEquals(5_000L, second.get(session) - first.get(session), "every leaked Session is still live");
        assertTrue(Histograms.growth(first, second).containsKey("[B"), "and so is each one's byte[]");
    }

    @Test
    void boundedCacheStaysFlat() {
        SessionCache.Bounded cache = new SessionCache.Bounded(1_000);
        for (int i = 0; i < 50_000; i++) cache.onRequest(UUID.randomUUID().toString());
        assertEquals(1_000, cache.size());
    }

    @Test
    void boundedCacheEvictsTheLeastRecentlyUsed() {
        SessionCache.Bounded cache = new SessionCache.Bounded(2);
        cache.onRequest("a");
        cache.onRequest("b");
        cache.onRequest("a"); // touch a, so b is now the eldest
        cache.onRequest("c");
        assertEquals(2, cache.size());
        assertTrue(cache.contains("a") && cache.contains("c"));
        assertTrue(!cache.contains("b"), "b was least recently used, so it went");
    }

    @Test
    void heapDumpIsAnHprofFile() throws Exception {
        Path dump = work.resolve("heap.hprof");
        ManagementFactory.getPlatformMXBean(HotSpotDiagnosticMXBean.class).dumpHeap(dump.toString(), true);
        try (InputStream in = Files.newInputStream(dump)) {
            assertEquals("JAVA PROFILE 1.0.2", new String(in.readNBytes(18)));
        }
        assertTrue(Files.size(dump) > 1_000_000);
    }
}
