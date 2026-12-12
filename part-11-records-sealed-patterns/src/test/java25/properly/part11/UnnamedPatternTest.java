package properly.part11;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Runs only on JDK 25+ builds. */
class UnnamedPatternTest {

    @Test
    void unnamedPatternIgnoresAComponent() {
        assertEquals("No: card stolen", PaymentsUnnamed.describe(new PaymentResult.Declined("card stolen", false)));
        assertEquals("Retry: timeout", PaymentsUnnamed.describe(new PaymentResult.Declined("timeout", true)));
        assertEquals("OK 9.99", PaymentsUnnamed.describe(new PaymentResult.Approved("A9", Money.gbp("9.99"))));
    }
}
