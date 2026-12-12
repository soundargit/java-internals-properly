package properly.part19;

import java.time.Duration;
import jdk.jfr.consumer.RecordingStream;

/**
 * Event streaming (JEP 349, JDK 14): the application subscribes to its own JFR events and
 * reacts to lock waits over 10 ms and to every GC, with no agent.
 *
 * <pre>java -cp part-19-jfr-beyond-hot-methods/target/classes properly.part19.Watch</pre>
 */
public final class Watch {

    public static void main(String[] args) throws Exception {
        try (RecordingStream rs = new RecordingStream()) {
            rs.enable("jdk.GarbageCollection");
            rs.enable("jdk.JavaMonitorEnter").withThreshold(Duration.ofMillis(10));
            rs.onEvent("jdk.GarbageCollection", e ->
                    System.out.printf("GC %s took %d ms%n", e.getString("name"), e.getDuration().toMillis()));
            rs.onEvent("jdk.JavaMonitorEnter", e ->
                    System.out.printf("blocked %d ms on %s%n", e.getDuration().toMillis(), e.getClass("monitorClass").getName()));
            rs.startAsync();

            Object lock = new Object();
            Thread holder = new Thread(() -> {
                synchronized (lock) {
                    sleep(50);
                }
            });
            holder.start();
            sleep(5);
            synchronized (lock) {
                // blocked here for about 45 ms
            }
            for (int i = 0; i < 3; i++) {
                byte[][] junk = new byte[2000][];
                for (int j = 0; j < 2000; j++) junk[j] = new byte[10_000];
                System.gc();
            }
            sleep(2_000);
        }
    }

    static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private Watch() {
    }
}
