package properly.part15;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Part 15's fix: the same two requests with a ScopedValue (final in Java 25, JEP 506).
 * The binding ends when the call returns, so the anonymous request can't see Alice.
 *
 * <pre>
 * request(auth=alice) sees user=alice
 * request(auth=null) sees user=&lt;unbound&gt;
 * get() outside a binding: NoSuchElementException
 * </pre>
 *
 * Compiled only on JDK 25+ (see the java25 profile in this module's pom).
 */
public final class ScopedUser {

    static final ScopedValue<String> CURRENT_USER = ScopedValue.newInstance();

    static String whoAmI() {
        return CURRENT_USER.isBound() ? CURRENT_USER.get() : "<unbound>";
    }

    static String handle(String authenticatedUser) throws Exception {
        if (authenticatedUser == null) {
            return "request(auth=null) sees user=" + whoAmI();
        }
        return ScopedValue.where(CURRENT_USER, authenticatedUser)
                .call(() -> "request(auth=" + authenticatedUser + ") sees user=" + whoAmI());
    }

    public static void main(String[] args) throws InterruptedException, ExecutionException {
        ExecutorService pool = Executors.newFixedThreadPool(1);
        try {
            System.out.println(pool.submit(() -> handle("alice")).get());
            System.out.println(pool.submit(() -> handle(null)).get());
        } finally {
            pool.shutdown();
        }
        try {
            CURRENT_USER.get();
        } catch (java.util.NoSuchElementException e) {
            System.out.println("get() outside a binding: " + e.getClass().getSimpleName());
        }
    }

    private ScopedUser() {
    }
}
