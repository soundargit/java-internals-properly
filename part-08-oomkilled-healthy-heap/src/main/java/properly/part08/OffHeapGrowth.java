package properly.part08;

import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Part 8's incident, reproducible: the heap stays calm while direct buffers grow outside it.
 * Each second it allocates another 32 MB direct buffer and prints heap used against the
 * process's resident memory (VmRSS from /proc on Linux).
 *
 * <pre>
 * java -Xmx256m -cp part-08-oomkilled-healthy-heap/target/classes properly.part08.OffHeapGrowth
 * java -Xmx256m -XX:MaxDirectMemorySize=96m -cp part-08-oomkilled-healthy-heap/target/classes properly.part08.OffHeapGrowth
 * </pre>
 *
 * Without MaxDirectMemorySize the limit is roughly the max heap, so a 256 MB heap may use
 * another 256 MB of direct memory. In a container with a memory limit, the kernel's OOM killer
 * stops the process first, with nothing in the logs: see docker/oomkill-demo.sh.
 */
public final class OffHeapGrowth {

    static long rssMb() {
        try {
            for (String line : Files.readAllLines(Path.of("/proc/self/status"))) {
                if (line.startsWith("VmRSS:")) return Long.parseLong(line.replaceAll("\\D+", "")) / 1024;
            }
        } catch (Exception e) {
            // not Linux
        }
        return -1;
    }

    public static void main(String[] args) throws InterruptedException {
        int steps = args.length > 0 ? Integer.parseInt(args[0]) : 20;
        List<ByteBuffer> buffers = new ArrayList<>();
        for (int i = 1; i <= steps; i++) {
            ByteBuffer b = ByteBuffer.allocateDirect(32 << 20);
            for (int p = 0; p < b.capacity(); p += 4096) b.put(p, (byte) 1); // touch every page so it's resident
            buffers.add(b);
            long heapUsed = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed() >> 20;
            System.out.printf("t=%2ds  heap used=%4d MB  direct=%5d MB  process RSS=%5d MB%n",
                    i, heapUsed, (long) buffers.size() * 32, rssMb());
            Thread.sleep(1_000);
        }
    }

    private OffHeapGrowth() {
    }
}
