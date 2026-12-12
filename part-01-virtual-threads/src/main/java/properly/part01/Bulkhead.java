package properly.part01;

import java.util.concurrent.Semaphore;
import java.util.function.Supplier;

/**
 * Part 1's fix for "limits downstream of your service": virtual threads remove the accidental
 * limit a thread pool used to give you, so put the intentional one back with a Semaphore.
 */
public final class Bulkhead {

    private final Semaphore permits;

    public Bulkhead(int maxConcurrent) {
        this.permits = new Semaphore(maxConcurrent);
    }

    public <T> T call(Supplier<T> fragileResource) throws InterruptedException {
        permits.acquire(); // parks the virtual thread; the carrier is free
        try {
            return fragileResource.get();
        } finally {
            permits.release();
        }
    }
}
