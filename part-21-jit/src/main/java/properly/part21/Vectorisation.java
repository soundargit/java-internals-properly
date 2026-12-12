package properly.part21;

/**
 * Optimisation 3: auto-vectorisation (SuperWord). A simple loop over arrays becomes SIMD
 * instructions. The article measured, on JDK 21 with AVX-512: int[] add 0.11 ns per element,
 * 0.32 to 0.34 with -XX:-UseSuperWord; summing a million ints into a long 0.12 ms, 0.30 ms
 * without. Results depend heavily on the CPU's vector width.
 *
 * <pre>
 * java -cp part-21-jit/target/classes properly.part21.Vectorisation
 * java -XX:-UseSuperWord -cp part-21-jit/target/classes properly.part21.Vectorisation
 * </pre>
 */
public final class Vectorisation {

    static void add(int[] a, int[] b, int[] c) {
        for (int i = 0; i < c.length; i++) c[i] = a[i] + b[i];
    }

    static long sum(int[] a) {
        long s = 0;
        for (int v : a) s += v;
        return s;
    }

    public static void main(String[] args) {
        int n = 1 << 16;
        int[] a = new int[n], b = new int[n], c = new int[n];
        for (int i = 0; i < n; i++) {
            a[i] = i;
            b[i] = 2 * i;
        }
        for (int w = 0; w < 20_000; w++) add(a, b, c);
        long best = Long.MAX_VALUE;
        for (int r = 0; r < 5; r++) {
            long t = System.nanoTime();
            for (int k = 0; k < 20_000; k++) add(a, b, c);
            best = Math.min(best, System.nanoTime() - t);
        }
        System.out.printf("int[] add: %.3f ns per element (%d)%n", best / (20_000.0 * n), c[n - 1]);

        int[] big = new int[1_000_000];
        for (int i = 0; i < big.length; i++) big[i] = i;
        long sink = 0;
        for (int w = 0; w < 3_000; w++) sink += sum(big);
        long bestSum = Long.MAX_VALUE;
        for (int r = 0; r < 20; r++) {
            long t = System.nanoTime();
            sink += sum(big);
            bestSum = Math.min(bestSum, System.nanoTime() - t);
        }
        System.out.printf("sum of 1,000,000 ints into a long: %.3f ms (%d)%n", bestSum / 1e6, sink & 1);
    }

    private Vectorisation() {
    }
}
