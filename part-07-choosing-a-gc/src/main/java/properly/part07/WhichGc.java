package properly.part07;

import com.sun.management.HotSpotDiagnosticMXBean;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.List;

/**
 * Prints which collector this JVM picked, and the heap size it chose. Run it the way your
 * service runs: same JDK, same container limits, same flags.
 *
 * <pre>
 * java -cp part-07-choosing-a-gc/target/classes properly.part07.WhichGc
 * java -XX:ActiveProcessorCount=1 -cp part-07-choosing-a-gc/target/classes properly.part07.WhichGc
 * docker run --rm --memory=1g --cpus=2 -v "$PWD":/w -w /w eclipse-temurin:21-jdk \
 *        java -cp part-07-choosing-a-gc/target/classes properly.part07.WhichGc
 * </pre>
 *
 * Up to Java 26 the JVM picks Serial with 1 CPU or under 1792 MB of physical (or container)
 * memory; -XX:MaxRAM doesn't count. From Java 27 (JEP 523) G1 is the default everywhere.
 */
public final class WhichGc {

    /** "Serial", "Parallel", "G1", "ZGC", "Shenandoah" or "Epsilon", from the collector beans. */
    public static String collector() {
        List<String> names = ManagementFactory.getGarbageCollectorMXBeans().stream()
                .map(GarbageCollectorMXBean::getName).toList();
        String all = String.join(",", names);
        if (all.contains("G1")) return "G1";
        if (all.contains("ZGC")) return "ZGC";
        if (all.contains("Shenandoah")) return "Shenandoah";
        if (all.contains("PS ")) return "Parallel";
        if (all.contains("Copy") || all.contains("MarkSweepCompact")) return "Serial";
        if (all.contains("Epsilon") || names.isEmpty()) return "Epsilon";
        return all;
    }

    public static String vmOption(String name) {
        return ManagementFactory.getPlatformMXBean(HotSpotDiagnosticMXBean.class).getVMOption(name).getValue();
    }

    public static void main(String[] args) {
        System.out.println("collector=" + collector()
                + " cpus=" + Runtime.getRuntime().availableProcessors()
                + " maxHeapMB=" + Long.parseLong(vmOption("MaxHeapSize")) / (1 << 20)
                + " java=" + Runtime.version().feature());
    }

    private WhichGc() {
    }
}
