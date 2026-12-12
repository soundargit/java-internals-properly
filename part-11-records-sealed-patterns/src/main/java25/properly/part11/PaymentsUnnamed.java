package properly.part11;

/**
 * The article's describe method exactly, with the unnamed pattern {@code _} (final in Java 22,
 * JEP 456). Compiled only on JDK 25+ builds; see the java25 profile in this module's pom.
 */
public final class PaymentsUnnamed {

    public static String describe(PaymentResult r) {
        return switch (r) {
            case PaymentResult.Approved(var code, var amt) -> "OK " + amt.amount();
            case PaymentResult.Declined(var why, var retry) when retry -> "Retry: " + why;
            case PaymentResult.Declined(var why, _) -> "No: " + why;
            case PaymentResult.Pending(var until) -> "Wait until " + until;
        };
    }

    private PaymentsUnnamed() {
    }
}
