package properly.part21;

/**
 * Speculation and deoptimisation. For 20,000 calls total() only sees Square, so C2 inlines
 * Square.area() behind a class check. Then a Rect arrives, the check fails, and the compiled
 * code is thrown away ("made not entrant") and recompiled with both types inlined.
 *
 * <pre>
 * java -Xlog:deoptimization=debug -cp part-21-jit/target/classes properly.part21.Deoptimisation | grep class_check
 * java -XX:+PrintCompilation -cp part-21-jit/target/classes properly.part21.Deoptimisation | grep total
 * java -XX:+UnlockDiagnosticVMOptions -XX:+PrintInlining -cp part-21-jit/target/classes properly.part21.Deoptimisation | grep area
 * </pre>
 */
public final class Deoptimisation {

    interface Shape {
        int area();
    }

    static final class Square implements Shape {
        final int s;

        Square(int s) {
            this.s = s;
        }

        @Override
        public int area() {
            return s * s;
        }
    }

    static final class Rect implements Shape {
        final int w;
        final int h;

        Rect(int w, int h) {
            this.w = w;
            this.h = h;
        }

        @Override
        public int area() {
            return w * h;
        }
    }

    static long total(Shape[] shapes) {
        long t = 0;
        for (Shape s : shapes) t += s.area();
        return t;
    }

    public static void main(String[] args) {
        Shape[] squares = new Shape[1000];
        for (int i = 0; i < 1000; i++) squares[i] = new Square(i);
        long sink = 0;
        for (int i = 0; i < 20_000; i++) sink += total(squares); // only Square: monomorphic call site
        System.out.println("--- now a Rect arrives ---");
        Shape[] mixed = new Shape[1000];
        for (int i = 0; i < 1000; i++) mixed[i] = i % 2 == 0 ? new Square(i) : new Rect(i, 2);
        for (int i = 0; i < 20_000; i++) sink += total(mixed);
        System.out.println("(sink " + (sink & 1) + ")");
    }

    private Deoptimisation() {
    }
}
