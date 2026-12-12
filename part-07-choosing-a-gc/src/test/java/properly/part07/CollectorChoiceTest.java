package properly.part07;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Part 7's version-sensitive claims, checked in child JVMs with the flags that change them. */
class CollectorChoiceTest {

    @Test
    void oneCpuGetsSerialUpToJava26() throws Exception {
        String out = run("-XX:ActiveProcessorCount=1");
        if (Runtime.version().feature() < 27) {
            assertTrue(out.contains("collector=Serial"), out);
        } else {
            assertTrue(out.contains("collector=G1"), "JEP 523: G1 everywhere from Java 27. " + out);
        }
    }

    @Test
    void maxRamDoesNotMakeAMachineSmallForTheGcChoice() throws Exception {
        // The 1792 MB rule reads physical or container memory; -XX:MaxRAM only sizes the heap.
        assertTrue(run("-XX:ActiveProcessorCount=2", "-XX:MaxRAM=1g").contains("collector=G1"));
    }

    @Test
    void maxRamPercentageSizesTheHeapFromAvailableMemory() throws Exception {
        String out = run("-XX:MaxRAM=1g", "-XX:MaxRAMPercentage=70");
        int mb = Integer.parseInt(out.replaceAll("(?s).*maxHeapMB=(\\d+).*", "$1"));
        assertTrue(mb >= 700 && mb <= 720, "70% of 1 GB, rounded to the heap alignment: " + mb);
    }

    @Test
    void eachCollectorCanBeSelectedExplicitly() throws Exception {
        assertTrue(run("-XX:+UseSerialGC").contains("collector=Serial"));
        assertTrue(run("-XX:+UseParallelGC").contains("collector=Parallel"));
        assertTrue(run("-XX:+UseG1GC").contains("collector=G1"));
        assertTrue(run("-XX:+UseZGC").contains("collector=ZGC"));
    }

    @Test
    void g1PauseGoalDefaultsTo200Ms() throws Exception {
        assertTrue(run("-XX:+UseG1GC", "-XX:+PrintFlagsFinal").lines()
                .anyMatch(l -> l.matches("\\s*uintx MaxGCPauseMillis\\s+= 200 .*")));
    }

    @Test
    void zGenerationalIsObsoleteFromJava24AndExpiredFrom26() throws Exception {
        String out = run("-XX:+UseZGC", "-XX:+ZGenerational");
        int feature = Runtime.version().feature();
        if (feature >= 26) {
            // JDK-8369983: the expired flag is no longer recognised, so the JVM refuses to start.
            assertTrue(out.contains("Unrecognized VM option 'ZGenerational'"), out);
        } else if (feature >= 24) {
            assertTrue(out.contains("Ignoring option ZGenerational; support was removed in 24.0"), out);
        } else {
            assertTrue(out.contains("collector=ZGC") && !out.contains("Ignoring option"), out);
        }
    }

    @Test
    void concMarkSweepIsGone() throws Exception {
        String out = run("-XX:+UseConcMarkSweepGC");
        assertTrue(out.contains("Unrecognized VM option 'UseConcMarkSweepGC'"), out);
    }

    private static String run(String... flags) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        command.addAll(List.of(flags));
        command.addAll(List.of("-cp", System.getProperty("java.class.path"), WhichGc.class.getName()));
        Process p = new ProcessBuilder(command).redirectErrorStream(true).start();
        String out = new String(p.getInputStream().readAllBytes());
        p.waitFor();
        assertEquals(true, out.length() > 0);
        return out;
    }
}
