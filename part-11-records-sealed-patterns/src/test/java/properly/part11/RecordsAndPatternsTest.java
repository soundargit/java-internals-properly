package properly.part11;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RecordsAndPatternsTest {

    @TempDir
    Path work;

    @Test
    void compactConstructorRejectsInvalidMoney() {
        assertThrows(NullPointerException.class, () -> new Money(null, java.util.Currency.getInstance("GBP")));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> Money.gbp("-1.00"));
        assertEquals("Negative amount: -1.00", e.getMessage());
        assertEquals(new BigDecimal("12.50"), Money.gbp("12.50").amount(), "accessor is amount(), not getAmount()");
    }

    @Test
    void recordsAreFinalAndGenerateEqualsHashCodeToString() {
        assertTrue(Modifier.isFinal(Money.class.getModifiers()));
        assertEquals(Money.gbp("1.00"), Money.gbp("1.00"));
        assertEquals(Money.gbp("1.00").hashCode(), Money.gbp("1.00").hashCode());
        assertEquals("Money[amount=1.00, currency=GBP]", Money.gbp("1.00").toString());
    }

    @Test
    void mutableComponentChangesTheRecordsHashCodeUnderAHashSet() {
        List<Orders.OrderLine> lines = new ArrayList<>(List.of(new Orders.OrderLine("A", 1)));
        Orders.LeakyOrder order = new Orders.LeakyOrder("o-1", lines);
        Set<Orders.LeakyOrder> set = new HashSet<>(Set.of(order));
        lines.add(new Orders.OrderLine("B", 2)); // the caller still holds the list
        assertEquals(2, order.lines().size());
        assertFalse(set.contains(order), "the record's hash changed: Part 2's mutable-key bug");
    }

    @Test
    void defensiveCopyMakesTheRecordReallyImmutable() {
        List<Orders.OrderLine> lines = new ArrayList<>(List.of(new Orders.OrderLine("A", 1)));
        Orders.Order order = new Orders.Order("o-1", lines);
        lines.add(new Orders.OrderLine("B", 2));
        assertEquals(1, order.lines().size());
        assertThrows(UnsupportedOperationException.class, () -> order.lines().add(new Orders.OrderLine("C", 3)));
    }

    @Test
    void arraysBreakRecordEqualityUnlessYouOverrideIt() {
        assertNotEquals(new Orders.Blob(new byte[] {1, 2}), new Orders.Blob(new byte[] {1, 2}));
        assertEquals(new Orders.FixedBlob(new byte[] {1, 2}), new Orders.FixedBlob(new byte[] {1, 2}));
    }

    @Test
    void sealedInterfaceListsItsPermittedRecords() {
        assertTrue(PaymentResult.class.isSealed());
        assertEquals(3, PaymentResult.class.getPermittedSubclasses().length);
    }

    @Test
    void switchUsesRecordPatternsAndGuardsInOrder() {
        assertEquals("Approved 12.50 (A1)", Payments.describe(new PaymentResult.Approved("A1", Money.gbp("12.50"))));
        assertEquals("Declined, will retry: timeout", Payments.describe(new PaymentResult.Declined("timeout", true)));
        assertEquals("Declined: card stolen", Payments.describe(new PaymentResult.Declined("card stolen", false)));
        assertEquals("Pending until 2026-12-31T23:59:59Z",
                Payments.describe(new PaymentResult.Pending(Instant.parse("2026-12-31T23:59:59Z"))));
    }

    @Test
    void nullThrowsUnlessThereIsACaseNull() {
        assertThrows(NullPointerException.class, () -> Payments.describe(null));
        assertEquals("no result", Payments.describeOrNull(null));
    }

    @Test
    void addingAPermittedTypeBreaksEverySwitchWithoutADefault() {
        Compiler.Result result = ExhaustivenessDemo.compileAfterAddingACase(work, ExhaustivenessDemo.REPORT_NO_DEFAULT);
        assertFalse(result.ok());
        assertTrue(result.messages().contains("the switch expression does not cover all possible input values"),
                result.messages());
    }

    @Test
    void aDefaultSilencesTheCompiler() {
        assertTrue(ExhaustivenessDemo.compileAfterAddingACase(work, ExhaustivenessDemo.REPORT_WITH_DEFAULT).ok());
    }

    @Test
    void separatelyCompiledSwitchFailsLoudlyWithMatchException() throws Exception {
        assertInstanceOf(MatchException.class, ExhaustivenessDemo.separatelyCompiledSwitch(work));
    }

    @Test
    void aDominatedCaseIsACompileError() {
        String source = """
                package demo;
                sealed interface S permits A, B {}
                record A(boolean flag) implements S {}
                record B() implements S {}
                class Use {
                    static int f(S s) {
                        return switch (s) {
                            case A a -> 1;
                            case A a when a.flag() -> 2;
                            case B b -> 3;
                        };
                    }
                }
                """;
        Compiler.Result result = Compiler.compile(work, "dominance", Map.of("demo/Use.java", source));
        assertFalse(result.ok());
        assertTrue(result.messages().contains("dominated"), result.messages());
    }
}
