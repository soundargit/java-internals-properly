package properly.part08;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * Allocates 16 MB direct buffers until the JVM refuses, and prints how much it got. Shows that
 * without -XX:MaxDirectMemorySize the limit is the max heap size.
 *
 * <pre>
 * java -Xmx256m -cp part-08-oomkilled-healthy-heap/target/classes properly.part08.DirectMemoryLimit
 * java -Xmx256m -XX:MaxDirectMemorySize=64m -cp ... properly.part08.DirectMemoryLimit
 * </pre>
 */
public final class DirectMemoryLimit {

    public static void main(String[] args) {
        List<ByteBuffer> keep = new ArrayList<>();
        long total = 0;
        try {
            while (true) {
                keep.add(ByteBuffer.allocateDirect(16 << 20));
                total += 16 << 20;
            }
        } catch (OutOfMemoryError e) {
            System.out.println("directMB=" + (total >> 20) + " message=" + e.getMessage());
        }
    }

    private DirectMemoryLimit() {
    }
}
