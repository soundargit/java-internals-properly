package properly.part11;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

/** A record that validates in its compact constructor, so an invalid Money can't exist. */
public record Money(BigDecimal amount, Currency currency) {
    public Money {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currency, "currency");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Negative amount: " + amount);
        }
    }

    public static Money gbp(String amount) {
        return new Money(new BigDecimal(amount), Currency.getInstance("GBP"));
    }
}
