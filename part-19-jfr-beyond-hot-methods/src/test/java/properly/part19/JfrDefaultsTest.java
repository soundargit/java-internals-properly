package properly.part19;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicLong;
import jdk.jfr.Configuration;
import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordingStream;
import org.junit.jupiter.api.Test;

/** Part 19's table of defaults, read from the JDK's own settings files, and what they hide. */
class JfrDefaultsTest {

    static Map<String, String> settings(String name) throws Exception {
        return Configuration.getConfiguration(name).getSettings();
    }

    @Test
    void defaultAndProfileSamplingAndLockThresholds() throws Exception {
        assertEquals("20 ms", settings("default").get("jdk.ExecutionSample#period"));
        assertEquals("10 ms", settings("profile").get("jdk.ExecutionSample#period"));
        assertEquals("20 ms", settings("default").get("jdk.JavaMonitorEnter#threshold"));
        assertEquals("10 ms", settings("profile").get("jdk.JavaMonitorEnter#threshold"));
        assertEquals("150/s", settings("default").get("jdk.ObjectAllocationSample#throttle"));
        assertEquals("300/s", settings("profile").get("jdk.ObjectAllocationSample#throttle"));
    }

    @Test
    void exceptionEventsAreOffBeforeJava25AndThrottledFrom25() throws Exception {
        if (Runtime.version().feature() >= 25) {
            // JDK-8351594: enabled by default, rate-limited.
            assertEquals("true", settings("default").get("jdk.JavaExceptionThrow#enabled"));
            assertEquals("100/s", settings("default").get("jdk.JavaExceptionThrow#throttle"));
            assertEquals("300/s", settings("profile").get("jdk.JavaExceptionThrow#throttle"));
        } else {
            assertEquals("false", settings("default").get("jdk.JavaExceptionThrow#enabled"));
            assertEquals("false", settings("profile").get("jdk.JavaExceptionThrow#enabled"));
        }
    }

    @Test
    void defaultRecordingLocatesExceptionsOnlyFromJava25() throws Exception {
        List<RecordedEvent> events = Recordings.record("default", Map.of(), () -> {
            for (int i = 0; i < 20_000; i++) Shop.parse("qty-" + i);
            Thread.sleep(1_100); // let ExceptionStatistics take its 1 s sample
        });
        long located = events.stream().filter(e -> e.getEventType().getName().equals("jdk.JavaExceptionThrow"))
                .filter(e -> e.getClass("thrownClass").getName().equals("java.lang.NumberFormatException")).count();
        assertTrue(Recordings.count(events, "jdk.ExceptionStatistics") > 0, "exceptions are always counted");
        if (Runtime.version().feature() >= 25) {
            assertTrue(located > 0 && located < 20_000, "located, but throttled: " + located);
        } else {
            assertEquals(0, located, "counted, not located");
        }
    }

    @Test
    void enablingExceptionsRecordsWhereTheyWereThrown() throws Exception {
        List<RecordedEvent> events = Recordings.record("profile",
                Map.of("jdk.JavaExceptionThrow#enabled", "true", "jdk.JavaExceptionThrow#throttle", "off"),
                () -> {
                    for (int i = 0; i < 1_000; i++) Shop.parse("qty-" + i);
                });
        long nfe = events.stream().filter(e -> e.getEventType().getName().equals("jdk.JavaExceptionThrow"))
                .filter(e -> e.getClass("thrownClass").getName().equals("java.lang.NumberFormatException")).count();
        assertTrue(nfe >= 1_000, "every throw recorded: " + nfe);
    }

    @Test
    void shortLockWaitsAreBelowTheDefaultThreshold() throws Exception {
        List<RecordedEvent> shortWaits = Recordings.record("default", Map.of(), () -> contend(5));
        List<RecordedEvent> longWaits = Recordings.record("default", Map.of(), () -> contend(60));
        assertEquals(0, Recordings.count(shortWaits, "jdk.JavaMonitorEnter"), "5 ms waits are under 20 ms");
        assertTrue(Recordings.count(longWaits, "jdk.JavaMonitorEnter") > 0, "60 ms waits are recorded");
    }

    @Test
    void customEventIsRecordedWithItsFields() throws Exception {
        List<RecordedEvent> events = Recordings.record("default", Map.of(), () -> Shop.checkout(4));
        RecordedEvent checkout = events.stream().filter(e -> e.getEventType().getName().equals("com.acme.Checkout"))
                .findFirst().orElseThrow();
        assertEquals("ord-4", checkout.getString("orderId"));
        assertEquals(4, checkout.getInt("items"));
        assertTrue(checkout.getDuration().toNanos() > 0);
    }

    @Test
    void appCanStreamItsOwnLockWaits() throws Exception {
        AtomicLong blockedMillis = new AtomicLong();
        CountDownLatch seen = new CountDownLatch(1);
        try (RecordingStream rs = new RecordingStream()) {
            rs.enable("jdk.JavaMonitorEnter").withThreshold(Duration.ofMillis(10));
            rs.onEvent("jdk.JavaMonitorEnter", e -> {
                blockedMillis.set(e.getDuration().toMillis());
                seen.countDown();
            });
            rs.startAsync();
            contend(50);
            assertTrue(seen.await(10, java.util.concurrent.TimeUnit.SECONDS), "the stream delivered the lock wait");
        }
        assertTrue(blockedMillis.get() >= 10, "blocked " + blockedMillis.get() + " ms");
    }

    /** One thread holds a lock for {@code millis} while another waits for it. */
    static void contend(long millis) throws InterruptedException {
        Object lock = new Object();
        CountDownLatch held = new CountDownLatch(1);
        Thread holder = new Thread(() -> {
            synchronized (lock) {
                held.countDown();
                Watch.sleep(millis);
            }
        });
        holder.start();
        held.await();
        synchronized (lock) {
            // waits about millis
        }
        holder.join();
    }
}
