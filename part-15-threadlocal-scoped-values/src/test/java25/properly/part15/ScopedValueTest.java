package properly.part15;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.NoSuchElementException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;

/** Runs only on JDK 25+ (see the java25 profile in this module's pom). */
class ScopedValueTest {

    @Test
    void anonymousRequestSeesNoUser() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(1);
        try {
            assertEquals("request(auth=alice) sees user=alice", pool.submit(() -> ScopedUser.handle("alice")).get());
            assertEquals("request(auth=null) sees user=<unbound>", pool.submit(() -> ScopedUser.handle(null)).get());
        } finally {
            pool.shutdown();
        }
    }

    @Test
    void getOutsideABindingThrows() {
        assertFalse(ScopedUser.CURRENT_USER.isBound());
        assertThrows(NoSuchElementException.class, ScopedUser.CURRENT_USER::get);
    }

    @Test
    void nestedRebindingIsUndoneWhenTheInnerCallReturns() {
        ScopedValue.where(ScopedUser.CURRENT_USER, "alice").run(() -> {
            String inner = ScopedValue.where(ScopedUser.CURRENT_USER, "admin").call(ScopedUser::whoAmI);
            assertEquals("admin", inner);
            assertEquals("alice", ScopedUser.whoAmI());
        });
        assertFalse(ScopedUser.CURRENT_USER.isBound());
    }
}
