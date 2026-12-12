package properly.part21;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.management.HotSpotDiagnosticMXBean;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * What the JIT does, checked through its own logs and counters in child JVMs. Timings stay
 * in the experiments and the JMH benchmarks.
 */
class JitBehaviourTest {

    @Test
    void escapeAnalysisRemovesTheAllocationsEntirely() throws Exception {
        long withEa = Long.parseLong(run(List.of(), "properly.part21.JitBehaviourTest$AllocatedBytes").strip());
        long withoutEa = Long.parseLong(run(List.of("-XX:-DoEscapeAnalysis"), "properly.part21.JitBehaviourTest$AllocatedBytes").strip());
        assertEquals(240_000_000L, withoutEa, "24 bytes per Point without escape analysis");
        assertTrue(withEa < 1_000_000, "scalar replacement: almost nothing allocated, got " + withEa);
    }

    @Test
    void newTypeAtAHotCallSiteCausesAClassCheckDeoptimisation() throws Exception {
        String log = run(List.of("-Xlog:deoptimization=debug"), Deoptimisation.class.getName());
        assertTrue(log.lines().anyMatch(l -> l.contains("Deoptimisation.total") && l.contains("class_check")), log);
    }

    @Test
    void deoptimisedCodeIsMadeNotEntrantAndRecompiled() throws Exception {
        String log = run(List.of("-XX:+PrintCompilation"), Deoptimisation.class.getName());
        assertTrue(log.lines().anyMatch(l -> l.contains("Deoptimisation::total") && l.contains("made not entrant")), log);
    }

    @Test
    void afterRecompilingBothShapesAreInlined() throws Exception {
        String log = run(List.of("-XX:+UnlockDiagnosticVMOptions", "-XX:+PrintInlining"), Deoptimisation.class.getName());
        assertTrue(log.contains("Deoptimisation$Square::area (10 bytes)   inline (hot)"), log);
        assertTrue(log.contains("Deoptimisation$Rect::area (10 bytes)   inline (hot)"), log);
    }

    @Test
    void inliningLimitsAreTheDocumentedDefaults() {
        HotSpotDiagnosticMXBean hotspot = ManagementFactory.getPlatformMXBean(HotSpotDiagnosticMXBean.class);
        assertEquals("35", hotspot.getVMOption("MaxInlineSize").getValue());
        if ("amd64".equals(System.getProperty("os.arch"))) {
            assertEquals("325", hotspot.getVMOption("FreqInlineSize").getValue(), "platform-dependent; 325 on x64");
        }
    }

    /** Prints the bytes allocated for 10 million Points, for the escape-analysis test. */
    public static final class AllocatedBytes {
        public static void main(String[] args) {
            System.out.println(EscapeAnalysis.bytesFor10MillionPoints());
        }
    }

    private static String run(List<String> flags, String mainClass) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        command.addAll(flags);
        command.addAll(List.of("-cp", System.getProperty("java.class.path"), mainClass));
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes());
        process.waitFor();
        return output.lines().filter(l -> !l.startsWith("Picked up")).reduce("", (a, b) -> a + b + "\n");
    }
}
