package properly.part10;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import jdk.jfr.Configuration;
import jdk.jfr.Recording;
import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordedFrame;
import jdk.jfr.consumer.RecordingFile;

/**
 * Step 3 of Part 10: profile with JFR. Records the "profile" settings for a few seconds while
 * the regex hog runs, then counts the top frame of every jdk.ExecutionSample, which is what
 * {@code jfr view hot-methods} prints.
 *
 * <pre>java -cp part-10-high-cpu/target/classes properly.part10.HotMethods</pre>
 */
public final class HotMethods {

    /** Top-frame method to sample count, from a recording of {@code seconds}. */
    public static Map<String, Integer> profile(int seconds) throws Exception {
        Path file = Files.createTempFile("cpu", ".jfr");
        try (Recording recording = new Recording(Configuration.getConfiguration("profile"))) {
            recording.start();
            Thread.sleep(Duration.ofSeconds(seconds));
            recording.stop();
            recording.dump(file);
        }
        Map<String, Integer> counts = new HashMap<>();
        for (RecordedEvent e : RecordingFile.readAllEvents(file)) {
            if (!e.getEventType().getName().equals("jdk.ExecutionSample") || e.getStackTrace() == null) continue;
            RecordedFrame top = e.getStackTrace().getFrames().get(0);
            counts.merge(top.getMethod().getType().getName() + "." + top.getMethod().getName(), 1, Integer::sum);
        }
        return counts;
    }

    public static void main(String[] args) throws Exception {
        RunawayRegex.start();
        Map<String, Integer> counts = profile(5);
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        System.out.println("Hot methods (top frame of " + total + " execution samples):");
        counts.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(6)
                .forEach(e -> System.out.printf("  %5.1f%%  %s%n", 100.0 * e.getValue() / total, e.getKey()));
    }

    private HotMethods() {
    }
}
