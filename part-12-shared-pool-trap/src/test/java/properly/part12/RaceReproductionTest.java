package properly.part12;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class RaceReproductionTest {

    /** The java.util.stream docs' anti-pattern: forEach into an ArrayList from a parallel stream. */
    @Test
    void parallelForEachIntoArrayListGivesWrongResults() {
        assumeTrue(Runtime.getRuntime().availableProcessors() >= 2, "races need at least two cores");
        boolean wrong = false;
        for (int attempt = 0; attempt < 5 && !wrong; attempt++) {
            List<Integer> results = new ArrayList<>();
            try {
                IntStream.range(0, 100_000).parallel().forEach(results::add);
                wrong = results.size() != 100_000 || results.contains(null);
            } catch (RuntimeException e) {
                wrong = true; // ArrayIndexOutOfBoundsException from a corrupted resize is also "wrong"
            }
        }
        assertTrue(wrong, "expected lost elements, nulls or an exception");
    }

    @Test
    void toListIsAlwaysRight() {
        assertEquals(100_000, IntStream.range(0, 100_000).parallel().boxed().toList().size());
    }
}
