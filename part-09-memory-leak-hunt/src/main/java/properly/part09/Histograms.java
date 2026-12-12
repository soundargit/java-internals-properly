package properly.part09;

import java.util.HashMap;
import java.util.Map;

/**
 * Step 2 of Part 9: take two class histograms and compare them. Runs GC.class_histogram on
 * this JVM, the same command as {@code jcmd <pid> GC.class_histogram}, in-process (see
 * {@link Jcmd}). The histogram counts live objects (it runs a full GC first), so growth between
 * two of them is retained memory.
 */
public final class Histograms {

    /** Instance counts by class name, from jcmd GC.class_histogram on this JVM. */
    public static Map<String, Long> take() {
        String out = Jcmd.run("gcClassHistogram");
        Map<String, Long> counts = new HashMap<>();
        for (String line : out.split("\n")) {
            // "   1:        123456       7890123  java.lang.String (java.base@21)"
            String[] f = line.trim().split("\\s+");
            if (f.length >= 4 && f[0].endsWith(":") && f[1].matches("\\d+")) counts.put(f[3], Long.parseLong(f[1]));
        }
        return counts;
    }

    /** Classes whose instance count grew from {@code before} to {@code after}, largest growth first. */
    public static Map<String, Long> growth(Map<String, Long> before, Map<String, Long> after) {
        Map<String, Long> grew = new java.util.LinkedHashMap<>();
        after.entrySet().stream()
                .map(e -> Map.entry(e.getKey(), e.getValue() - before.getOrDefault(e.getKey(), 0L)))
                .filter(e -> e.getValue() > 0)
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .forEach(e -> grew.put(e.getKey(), e.getValue()));
        return grew;
    }

    private Histograms() {
    }
}
