package properly.part10;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Steps 1 and 2 of Part 10 from inside the JVM: sample every thread's CPU time twice, rank the
 * threads by CPU used in between, and print the hottest one's stack. This is what
 * {@code top -H} followed by {@code jcmd Thread.print} does from outside.
 *
 * <pre>java -cp part-10-high-cpu/target/classes properly.part10.HotThreads</pre>
 */
public final class HotThreads {

    public record HotThread(String name, long cpuMillis, StackTraceElement[] stack) {
    }

    /** Threads ranked by CPU time used during {@code sampleMillis}, hottest first. */
    public static List<HotThread> sample(long sampleMillis) throws InterruptedException {
        ThreadMXBean mx = ManagementFactory.getThreadMXBean();
        Map<Long, Long> before = new HashMap<>();
        for (long id : mx.getAllThreadIds()) before.put(id, mx.getThreadCpuTime(id));
        Thread.sleep(sampleMillis);
        List<HotThread> ranked = new ArrayList<>();
        for (long id : mx.getAllThreadIds()) {
            long now = mx.getThreadCpuTime(id);
            Long then = before.get(id);
            if (now < 0 || then == null || then < 0) continue;
            ThreadInfo info = mx.getThreadInfo(id, 20);
            if (info != null) ranked.add(new HotThread(info.getThreadName(), (now - then) / 1_000_000, info.getStackTrace()));
        }
        ranked.sort((a, b) -> Long.compare(b.cpuMillis(), a.cpuMillis()));
        return ranked;
    }

    public static void main(String[] args) throws InterruptedException {
        RunawayRegex.start();
        List<HotThread> ranked = sample(2_000);
        System.out.println("CPU used in the last 2 s, by thread:");
        ranked.stream().limit(4).forEach(t -> System.out.printf("  %6d ms  %s%n", t.cpuMillis(), t.name()));
        HotThread hottest = ranked.get(0);
        System.out.println("\nHottest thread \"" + hottest.name() + "\":");
        for (int i = 0; i < Math.min(8, hottest.stack().length); i++) System.out.println("    at " + hottest.stack()[i]);
    }

    private HotThreads() {
    }
}
