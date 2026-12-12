package properly.part20;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;

/**
 * Part 20, "What the stronger modes cost": 200 million writes in a tight loop as volatile,
 * setRelease and setOpaque. The article measured about 2,050 ms against about 40 ms for
 * setRelease on x86, and warned not to take the gap at face value: the compiler may merge the
 * cheaper stores, so the loop measures less work than it appears to.
 *
 * <pre>java -cp part-20-memory-model/target/classes properly.part20.StoreCost</pre>
 */
public final class StoreCost {

    static volatile long volatileField;
    static long plainField;
    static final VarHandle PLAIN;

    static {
        try {
            PLAIN = MethodHandles.lookup().findStaticVarHandle(StoreCost.class, "plainField", long.class);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public static void main(String[] args) {
        final long n = 200_000_000L;
        for (int round = 0; round < 6; round++) {
            long t0 = System.nanoTime();
            for (long i = 0; i < n; i++) volatileField = i;
            long volatileNs = System.nanoTime() - t0;

            t0 = System.nanoTime();
            for (long i = 0; i < n; i++) PLAIN.setRelease(i);
            long releaseNs = System.nanoTime() - t0;

            t0 = System.nanoTime();
            for (long i = 0; i < n; i++) PLAIN.setOpaque(i);
            long opaqueNs = System.nanoTime() - t0;

            if (round >= 3) {
                System.out.printf("200M writes: volatile %d ms, setRelease %d ms, setOpaque %d ms%n",
                        volatileNs / 1_000_000, releaseNs / 1_000_000, opaqueNs / 1_000_000);
            }
        }
    }

    private StoreCost() {
    }
}
