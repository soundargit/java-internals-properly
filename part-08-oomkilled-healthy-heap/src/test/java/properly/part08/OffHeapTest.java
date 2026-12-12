package properly.part08;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Part 8's facts about memory outside the heap, checked in child JVMs. The OOM kill itself
 * needs a container memory limit; the containers workflow runs that (docker/oomkill-demo.sh).
 */
class OffHeapTest {

    @Test
    void directMemoryDefaultsToTheMaxHeapSize() throws Exception {
        String out = run(List.of("-Xmx256m"), DirectMemoryLimit.class.getName());
        assertTrue(out.contains("directMB=256"), out);
        assertTrue(out.contains("Cannot reserve 16777216 bytes of direct buffer memory"), out);
    }

    @Test
    void maxDirectMemorySizeCapsIt() throws Exception {
        String out = run(List.of("-Xmx256m", "-XX:MaxDirectMemorySize=64m"), DirectMemoryLimit.class.getName());
        assertTrue(out.contains("directMB=64"), out);
    }

    @Test
    void nativeMemoryTrackingCountsDirectBuffersUnderOther() throws Exception {
        String out = run(List.of("-XX:NativeMemoryTracking=summary"), NativeMemorySnapshot.class.getName());
        Matcher m = Pattern.compile("Other \\(reserved=\\d+MB, committed=(\\d+)MB\\)").matcher(out);
        assertTrue(m.find(), out);
        assertTrue(Integer.parseInt(m.group(1)) >= 128, "Other should hold the 128 MB of direct buffers: " + out);
    }

    @Test
    void heapStaysFlatWhileResidentMemoryGrows() throws Exception {
        assumeTrue(Files.exists(Path.of("/proc/self/status")), "reads VmRSS from /proc");
        String out = run(List.of("-Xmx256m", "-Xms256m"), OffHeapGrowth.class.getName(), "5");
        List<Long> rss = new ArrayList<>();
        List<Long> heap = new ArrayList<>();
        Matcher m = Pattern.compile("heap used=\\s*(\\d+) MB .* process RSS=\\s*(\\d+) MB").matcher(out);
        while (m.find()) {
            heap.add(Long.parseLong(m.group(1)));
            rss.add(Long.parseLong(m.group(2)));
        }
        assertTrue(rss.size() == 5, out);
        assertTrue(rss.get(4) - rss.get(0) >= 100, "RSS grew by the 128 MB of new direct buffers: " + out);
        assertTrue(heap.get(4) - heap.get(0) < 32, "while the heap barely moved: " + out);
    }

    private static String run(List<String> flags, String mainClass, String... args) throws IOException, InterruptedException {
        Path javaHome = Path.of(System.getProperty("java.home"));
        List<String> command = new ArrayList<>();
        command.add(javaHome.resolve("bin/java").toString());
        command.addAll(flags);
        command.addAll(List.of("-cp", System.getProperty("java.class.path"), mainClass));
        command.addAll(List.of(args));
        ProcessBuilder pb = new ProcessBuilder(command).redirectErrorStream(true);
        pb.environment().put("PATH", javaHome.resolve("bin") + java.io.File.pathSeparator + System.getenv("PATH"));
        Process p = pb.start();
        String out = new String(p.getInputStream().readAllBytes());
        p.waitFor();
        return out;
    }
}
