package properly.part19;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import jdk.jfr.Configuration;
import jdk.jfr.Recording;
import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordingFile;

/** Records a piece of work with a named settings file and returns the events. */
public final class Recordings {

    public interface Work {
        void run() throws Exception;
    }

    /** Records {@code work} with "default" or "profile", plus any setting overrides. */
    public static List<RecordedEvent> record(String settings, Map<String, String> overrides, Work work) throws Exception {
        Path file = Files.createTempFile("part19", ".jfr");
        try (Recording recording = new Recording(Configuration.getConfiguration(settings))) {
            recording.setSettings(merged(recording.getSettings(), overrides));
            recording.start();
            work.run();
            recording.stop();
            recording.dump(file);
        }
        return RecordingFile.readAllEvents(file);
    }

    public static long count(List<RecordedEvent> events, String type) {
        return events.stream().filter(e -> e.getEventType().getName().equals(type)).count();
    }

    private static Map<String, String> merged(Map<String, String> base, Map<String, String> overrides) {
        var m = new java.util.HashMap<>(base);
        m.putAll(overrides);
        return m;
    }

    private Recordings() {
    }
}
