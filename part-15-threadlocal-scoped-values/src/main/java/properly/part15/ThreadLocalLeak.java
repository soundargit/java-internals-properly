package properly.part15;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Part 15's opening bug: a request handler sets the current user in a ThreadLocal when the
 * request is authenticated and never removes it. On a pooled thread, the next anonymous
 * request sees the previous user.
 *
 * <pre>
 * request(auth=alice) sees user=alice on http-worker-1
 * request(auth=null) sees user=alice on http-worker-1
 * </pre>
 */
public final class ThreadLocalLeak {

    static final ThreadLocal<String> CURRENT_USER = new ThreadLocal<>();

    /** The buggy handler: sets the user when authenticated, never cleans up. */
    static String handle(String authenticatedUser) {
        if (authenticatedUser != null) CURRENT_USER.set(authenticatedUser);
        String who = CURRENT_USER.get();
        return "request(auth=" + authenticatedUser + ") sees user=" + who
                + " on " + Thread.currentThread().getName();
    }

    /** The fixed handler: set and remove in one place, in a finally block. */
    static String handleSafely(String authenticatedUser) {
        if (authenticatedUser != null) CURRENT_USER.set(authenticatedUser);
        try {
            String who = CURRENT_USER.get();
            return "request(auth=" + authenticatedUser + ") sees user=" + who
                    + " on " + Thread.currentThread().getName();
        } finally {
            CURRENT_USER.remove();
        }
    }

    /** One worker thread, like a web server's pool under light load. */
    static ExecutorService oneWorkerPool() {
        return Executors.newFixedThreadPool(1, r -> new Thread(r, "http-worker-1"));
    }

    public static void main(String[] args) throws InterruptedException, ExecutionException {
        ExecutorService pool = oneWorkerPool();
        try {
            System.out.println("Without remove():");
            System.out.println("  " + pool.submit(() -> handle("alice")).get());
            System.out.println("  " + pool.submit(() -> handle(null)).get());
        } finally {
            pool.shutdown();
        }

        ExecutorService fixed = oneWorkerPool();
        try {
            System.out.println("With remove() in finally:");
            System.out.println("  " + fixed.submit(() -> handleSafely("alice")).get());
            System.out.println("  " + fixed.submit(() -> handleSafely(null)).get());
        } finally {
            fixed.shutdown();
        }
    }

    private ThreadLocalLeak() {
    }
}
