package properly.part20;

import java.util.ArrayList;
import java.util.List;

/**
 * Part 20: a final field read as null. The superclass constructor calls an overridable
 * method before the subclass constructor has assigned its final field.
 *
 * <pre>java -cp part-20-memory-model/target/classes properly.part20.ThisEscape</pre>
 * prints {@code currency = null}.
 *
 * This module compiles with {@code -Xlint:all}, which includes {@code this-escape} (JDK 21+),
 * so the build log shows a warning for {@link Base} and for {@link Listener}. That warning
 * is the point of this class; don't fix it.
 */
public final class ThisEscape {

    static String lastDescription;

    public static class Base {
        public Base() {
            describe();
        }

        public void describe() {
        }
    }

    public static class Account extends Base {
        private final String currency;

        public Account(String currency) {
            super();
            this.currency = currency;
        }

        @Override
        public void describe() {
            lastDescription = "currency = " + currency;
            System.out.println(lastDescription);
        }
    }

    /** Registers itself from inside its own constructor: other code can see it half-built. */
    public static class Listener {
        private final List<String> events;

        public Listener(List<Listener> registry) {
            registry.add(this);
            this.events = new ArrayList<>();
        }

        public List<String> events() {
            return events;
        }
    }

    public static void main(String[] args) {
        new Account("GBP");
    }

    private ThisEscape() {
    }
}
