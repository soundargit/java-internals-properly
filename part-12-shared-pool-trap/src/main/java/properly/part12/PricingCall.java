package properly.part12;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Part 12's copy-paste kit as a class: an executor you own, a Semaphore that protects the
 * downstream service, and a timeout so no future waits forever.
 */
public final class PricingCall {

    private final ExecutorService executor;
    private final Semaphore limit;
    private final long timeoutMillis;

    public PricingCall(ExecutorService executor, int maxConcurrent, long timeoutMillis) {
        this.executor = executor;
        this.limit = new Semaphore(maxConcurrent);
        this.timeoutMillis = timeoutMillis;
    }

    public <T> CompletableFuture<T> call(Supplier<T> remoteCall) {
        return CompletableFuture
                .supplyAsync(() -> {
                    try {
                        limit.acquire();
                        try {
                            return remoteCall.get();
                        } finally {
                            limit.release();
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new CompletionException(e);
                    }
                }, executor)                                      // never omit the executor
                .orTimeout(timeoutMillis, TimeUnit.MILLISECONDS); // never wait forever
    }
}
