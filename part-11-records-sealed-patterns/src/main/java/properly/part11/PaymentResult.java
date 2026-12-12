package properly.part11;

import java.time.Instant;

/** A sealed interface with its records nested inside, so the permits clause can be left out. */
public sealed interface PaymentResult {

    record Approved(String authCode, Money amount) implements PaymentResult {
    }

    record Declined(String reason, boolean retryable) implements PaymentResult {
    }

    record Pending(Instant expiresAt) implements PaymentResult {
    }
}
