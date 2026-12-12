package properly.part05;

import com.sun.management.HotSpotDiagnosticMXBean;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;

/**
 * Part 5's note on virtual threads: a classic thread dump only shows virtual threads that are
 * mounted on a carrier. Parked ones are missing. The new-style dump
 * ({@code jcmd <pid> Thread.dump_to_file}, or {@code HotSpotDiagnosticMXBean.dumpThreads})
 * includes them.
 *
 * <pre>java -cp part-05-deadlock-livelock-starvation/target/classes properly.part05.VirtualThreadDump</pre>
 */
public final class VirtualThreadDump {

    /** Starts a named virtual thread that parks until the latch opens. */
    static Thread parkedVirtualThread(String name, CountDownLatch release) throws InterruptedException {
        Thread vt = Thread.ofVirtual().name(name).start(() -> {
            try {
                release.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        while (vt.getState() != Thread.State.WAITING) Thread.sleep(5);
        return vt;
    }

    /** True if the classic ThreadMXBean dump (what jstack shows) lists a thread with this name. */
    static boolean classicDumpShows(String name) {
        return Arrays.stream(ManagementFactory.getThreadMXBean().dumpAllThreads(false, false))
                .map(ThreadInfo::getThreadName)
                .anyMatch(name::equals);
    }

    /** True if the new-style thread dump (JSON) mentions a thread with this name. */
    static boolean newDumpShows(String name) throws IOException {
        Path file = Files.createTempDirectory("threads").resolve("threads.json");
        ManagementFactory.getPlatformMXBean(HotSpotDiagnosticMXBean.class)
                .dumpThreads(file.toString(), HotSpotDiagnosticMXBean.ThreadDumpFormat.JSON);
        return Files.readString(file).contains("\"" + name + "\"");
    }

    public static void main(String[] args) throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        parkedVirtualThread("order-handler-vt", release);
        System.out.println("classic dump (jstack, Thread.print) shows the parked virtual thread: " + classicDumpShows("order-handler-vt"));
        System.out.println("new dump (Thread.dump_to_file) shows it:                            " + newDumpShows("order-handler-vt"));
        release.countDown();
    }

    private VirtualThreadDump() {
    }
}
