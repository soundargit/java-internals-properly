package properly.part08;

import java.nio.ByteBuffer;

/**
 * Step 3 of the diagnosis: Native Memory Tracking. Allocates 128 MB of direct buffers, then
 * asks its own JVM for an NMT summary, the same output as
 * {@code jcmd <pid> VM.native_memory summary scale=MB}, run in-process (see {@link Jcmd}).
 * Direct buffers show up under "Other".
 *
 * <pre>
 * java -XX:NativeMemoryTracking=summary -cp part-08-oomkilled-healthy-heap/target/classes properly.part08.NativeMemorySnapshot
 * </pre>
 */
public final class NativeMemorySnapshot {

    public static void main(String[] args) throws Exception {
        ByteBuffer held = ByteBuffer.allocateDirect(128 << 20);
        String summary = Jcmd.run("vmNativeMemory", "summary", "scale=MB");
        summary.lines().filter(l -> l.contains("Total:") || l.contains("Java Heap") || l.contains("Other")
                || l.contains("Thread (") || l.contains("Code (") || l.contains("Class (")).forEach(System.out::println);
        System.out.println(Jcmd.run("systemTrimNativeHeap").lines().filter(l -> l.contains("Trim")).findFirst().orElse(""));
        if (held.capacity() == 0) System.out.print("");
    }

    private NativeMemorySnapshot() {
    }
}
