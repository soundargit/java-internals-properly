package properly.part11;

/**
 * Pattern matching over the sealed PaymentResult, Java 21 syntax (named variables).
 * The Java 22+ version with the unnamed pattern {@code _} is {@code PaymentsUnnamed},
 * compiled on JDK 25 builds.
 *
 * <pre>java -cp part-11-records-sealed-patterns/target/classes properly.part11.Payments</pre>
 */
public final class Payments {

    /** No default: adding a new PaymentResult breaks the build here. */
    public static String describe(PaymentResult result) {
        return switch (result) {
            case PaymentResult.Approved(var code, var amount) -> "Approved " + amount.amount() + " (" + code + ")";
            case PaymentResult.Declined(var reason, var retryable) when retryable -> "Declined, will retry: " + reason;
            case PaymentResult.Declined(var reason, var retryable) -> "Declined: " + reason;
            case PaymentResult.Pending(var expiresAt) -> "Pending until " + expiresAt;
        };
    }

    /** null is still an NPE unless you ask for it. */
    public static String describeOrNull(PaymentResult result) {
        return switch (result) {
            case null -> "no result";
            case PaymentResult r -> describe(r);
        };
    }

    public static void main(String[] args) {
        System.out.println(describe(new PaymentResult.Approved("A1", Money.gbp("12.50"))));
        System.out.println(describe(new PaymentResult.Declined("insufficient funds", true)));
        System.out.println(describe(new PaymentResult.Declined("card stolen", false)));
        System.out.println(describe(new PaymentResult.Pending(java.time.Instant.parse("2026-12-31T23:59:59Z"))));
        System.out.println(describeOrNull(null));
    }

    private Payments() {
    }
}
