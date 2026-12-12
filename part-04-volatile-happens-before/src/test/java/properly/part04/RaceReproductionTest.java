package properly.part04;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import org.junit.jupiter.api.Test;

class RaceReproductionTest {

    /** volatile makes each read and write visible, not count++ atomic. Up to five attempts. */
    @Test
    void volatilePlusPlusLosesUpdates() throws InterruptedException {
        assumeTrue(Runtime.getRuntime().availableProcessors() >= 2, "races need at least two cores");
        boolean lost = false;
        for (int i = 0; i < 5 && !lost; i++) lost = Atomicity.volatileIncrement(1_000_000) < 4_000_000;
        assertTrue(lost, "expected volatile ++ to lose at least one update");
    }
}
