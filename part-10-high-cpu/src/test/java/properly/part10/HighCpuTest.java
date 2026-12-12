package properly.part10;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HighCpuTest {

    Thread hog;

    @BeforeEach
    void startHog() {
        hog = RunawayRegex.start();
    }

    @AfterEach
    void stopHog() throws InterruptedException {
        hog.interrupt();
        hog.join(10_000);
    }

    @Test
    void perThreadCpuTimeFindsTheHotThreadAndItsStack() throws InterruptedException {
        List<HotThreads.HotThread> ranked = HotThreads.sample(1_000);
        HotThreads.HotThread hottest = ranked.get(0);
        assertEquals("report-builder", hottest.name());
        assertTrue(Arrays.stream(hottest.stack()).anyMatch(f -> f.getClassName().startsWith("java.util.regex")),
                "the stack shows the regex engine");
    }

    @Test
    void jfrExecutionSamplesPointAtTheRegexEngine() throws Exception {
        Map<String, Integer> counts = HotMethods.profile(3);
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        int regex = counts.entrySet().stream().filter(e -> e.getKey().startsWith("java.util.regex"))
                .mapToInt(Map.Entry::getValue).sum();
        assertTrue(total > 0, "profile settings sample every 10 ms");
        assertTrue(regex * 2 > total, "most samples are in java.util.regex: " + counts);
    }

    @Test
    void threadDumpNidIsDecimalSinceJdk18() {
        String dump = Jcmd.run("threadPrint"); // the same output as jcmd <pid> Thread.print
        String line = dump.lines().filter(l -> l.startsWith("\"report-builder\"")).findFirst().orElseThrow();
        assertTrue(line.matches(".* nid=\\d+ .*"), "decimal nid, matching top -H directly: " + line);
    }
}
