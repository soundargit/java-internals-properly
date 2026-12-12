package properly.part17;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The broken patterns from Part 17. A race is allowed, not guaranteed, to show up, so each
 * test makes up to five attempts and needs only one to show the bug. With 4 million
 * contended updates per attempt, one attempt has always been enough on 2+ cores.
 */
class RaceReproductionTest {

    static final int ATTEMPTS = 5;

    @BeforeEach
    void needsTwoCores() {
        assumeTrue(Runtime.getRuntime().availableProcessors() >= 2, "races need at least two cores");
    }

    @Test
    void volatilePlusPlusLosesUpdates() throws InterruptedException {
        boolean lost = false;
        for (int i = 0; i < ATTEMPTS && !lost; i++) lost = BrokenCounters.volatileIncrement(1_000_000) < 4_000_000;
        assertTrue(lost, "expected volatile ++ to lose at least one update");
    }

    @Test
    void getThenSetLosesUpdates() throws InterruptedException {
        boolean lost = false;
        for (int i = 0; i < ATTEMPTS && !lost; i++) lost = BrokenCounters.getThenSet(1_000_000) < 4_000_000;
        assertTrue(lost, "expected set(get() + 1) to lose at least one update");
    }

    @Test
    void longAdderSumAsAnIdProducesDuplicates() throws InterruptedException {
        boolean duplicated = false;
        for (int i = 0; i < ATTEMPTS && !duplicated; i++) duplicated = BrokenCounters.longAdderIdDuplicates(250_000) > 0;
        assertTrue(duplicated, "expected increment(); sum() to hand out at least one duplicate ID");
    }
}
