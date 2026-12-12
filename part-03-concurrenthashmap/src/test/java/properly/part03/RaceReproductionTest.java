package properly.part03;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The broken sequences from Part 3. A race is allowed, not guaranteed, so each test makes up
 * to five attempts and needs one to show the bug.
 */
class RaceReproductionTest {

    @BeforeEach
    void needsTwoCores() {
        assumeTrue(Runtime.getRuntime().availableProcessors() >= 2, "races need at least two cores");
    }

    @Test
    void containsKeyThenPutRunsTheLoaderMoreThanOnce() throws InterruptedException {
        boolean duplicated = false;
        for (int i = 0; i < 5 && !duplicated; i++) duplicated = CheckThenAct.containsKeyThenPut(4) > 1;
        assertTrue(duplicated, "expected two threads to both see the key missing and both load it");
    }

    @Test
    void getThenPutLosesIncrements() throws InterruptedException {
        boolean lost = false;
        for (int i = 0; i < 5 && !lost; i++) lost = CheckThenAct.getThenPut(4, 100_000) < 400_000;
        assertTrue(lost, "expected get-then-put to lose at least one increment");
    }

    @Test
    void perKeyTransferExposesMoneyInFlight() throws InterruptedException {
        boolean seen = false;
        for (int attempt = 0; attempt < 5 && !seen; attempt++) {
            Transfers.PerKeyAccounts accounts = new Transfers.PerKeyAccounts(1_000_000, 0);
            AtomicBoolean sawWrongTotal = new AtomicBoolean();
            AtomicBoolean done = new AtomicBoolean();
            Thread reader = new Thread(() -> {
                while (!done.get()) if (accounts.total() != 1_000_000) sawWrongTotal.set(true);
            });
            reader.start();
            CheckThenAct.runTogether(2, () -> {
                for (int i = 0; i < 100_000; i++) accounts.transfer(1);
            });
            done.set(true);
            reader.join();
            seen = sawWrongTotal.get();
        }
        assertTrue(seen, "expected a reader to see A debited before B was credited");
    }
}
