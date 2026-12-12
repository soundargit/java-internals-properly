package properly.part03;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * "Atomic per key, not across keys": moving money between two accounts touches two entries,
 * so no single ConcurrentHashMap method can make it atomic.
 */
public final class Transfers {

    /** Two merge calls: each is atomic, the pair isn't. A reader can see the money in flight. */
    public static final class PerKeyAccounts {
        final Map<String, Long> balances = new ConcurrentHashMap<>();

        public PerKeyAccounts(long a, long b) {
            balances.put("A", a);
            balances.put("B", b);
        }

        public void transfer(long amount) {
            balances.merge("A", -amount, Long::sum);
            balances.merge("B", amount, Long::sum);
        }

        public long total() {
            return balances.get("A") + balances.get("B");
        }
    }

    /** One lock around the whole operation, reads included. */
    public static final class LockedAccounts {
        private long a;
        private long b;

        public LockedAccounts(long a, long b) {
            this.a = a;
            this.b = b;
        }

        public synchronized void transfer(long amount) {
            a -= amount;
            b += amount;
        }

        public synchronized long total() {
            return a + b;
        }
    }

    private Transfers() {
    }
}
