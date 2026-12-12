package properly.part04;

/**
 * Part 4's happens-before chain: a plain {@code data} field published by a volatile
 * {@code ready} flag. The reader is guaranteed to see 42 because
 * data = 42 -> (program order) ready = true -> (volatile rule) reader sees ready -> (program
 * order) reader reads data.
 *
 * <pre>java -cp part-04-volatile-happens-before/target/classes properly.part04.Publication</pre>
 */
public final class Publication {

    static final class Message {
        int data;               // plain field
        volatile boolean ready; // volatile flag
    }

    /** Hands {@code runs} fresh messages from a writer to a reader; returns how many reads saw data != 42. */
    static long staleReads(int runs) throws InterruptedException {
        long stale = 0;
        for (int i = 0; i < runs; i++) {
            Message m = new Message();
            int[] seen = new int[1];
            Thread reader = new Thread(() -> {
                while (!m.ready) {
                    Thread.onSpinWait();
                }
                seen[0] = m.data;
            });
            reader.start();
            m.data = 42;
            m.ready = true;
            reader.join();
            if (seen[0] != 42) stale++;
        }
        return stale;
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.printf("volatile ready flag: %d stale reads of data in 10,000 hand-offs (must be 0)%n", staleReads(10_000));
    }

    private Publication() {
    }
}
