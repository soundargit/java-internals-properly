package properly.part15;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.concurrent.ExecutorService;
import org.junit.jupiter.api.Test;

class ThreadLocalTest {

    @Test
    void anonymousRequestSeesThePreviousUsersIdentity() throws Exception {
        ExecutorService pool = ThreadLocalLeak.oneWorkerPool();
        try {
            assertEquals("request(auth=alice) sees user=alice on http-worker-1",
                    pool.submit(() -> ThreadLocalLeak.handle("alice")).get());
            assertEquals("request(auth=null) sees user=alice on http-worker-1",
                    pool.submit(() -> ThreadLocalLeak.handle(null)).get());
        } finally {
            pool.shutdown();
        }
    }

    @Test
    void removeInFinallyStopsTheLeak() throws Exception {
        ExecutorService pool = ThreadLocalLeak.oneWorkerPool();
        try {
            pool.submit(() -> ThreadLocalLeak.handleSafely("alice")).get();
            assertEquals("request(auth=null) sees user=null on http-worker-1",
                    pool.submit(() -> ThreadLocalLeak.handleSafely(null)).get());
        } finally {
            pool.shutdown();
        }
    }

    @Test
    void inheritableThreadLocalFreezesTheFirstRequestsValueInAPool() throws Exception {
        assertEquals(List.of(
                        "request trace-A -> async task logged trace-A",
                        "request trace-B -> async task logged trace-A",
                        "request trace-C -> async task logged trace-A"),
                InheritableTrap.run(List.of("trace-A", "trace-B", "trace-C")));
    }
}
