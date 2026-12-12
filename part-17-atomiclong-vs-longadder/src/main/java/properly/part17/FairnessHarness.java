package properly.part17;

/**
 * Finding 3: four threads doing 500,000 increments each behind a non-fair and a fair
 * ReentrantLock. The article measured the fair lock taking 74 to 436 times longer.
 *
 * <pre>java -cp part-17-atomiclong-vs-longadder/target/classes properly.part17.FairnessHarness</pre>
 */
public final class FairnessHarness {

    public static void main(String[] args) throws InterruptedException {
        for (int round = 0; round < 3; round++) {
            long nonFair = CounterHarness.run(new CounterHarness.LockCounter(false), 4, 500_000);
            long fair = CounterHarness.run(new CounterHarness.LockCounter(true), 4, 500_000);
            System.out.printf("4 threads x 500k: non-fair %d ms (%.0f M/s), fair %d ms (%.1f M/s), fair/non-fair %.0fx%n",
                    nonFair / 1_000_000, 2e6 / (nonFair / 1e9) / 1e6,
                    fair / 1_000_000, 2e6 / (fair / 1e9) / 1e6,
                    (double) fair / nonFair);
        }
    }

    private FairnessHarness() {
    }
}
