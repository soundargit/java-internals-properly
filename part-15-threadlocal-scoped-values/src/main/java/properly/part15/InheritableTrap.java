package properly.part15;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Part 15: InheritableThreadLocal copies values when a thread is created, not when a task is
 * submitted. A pool creates its thread during the first request and keeps that request's
 * value for every request after it.
 *
 * <pre>
 * request trace-A -> async task logged trace-A
 * request trace-B -> async task logged trace-A
 * request trace-C -> async task logged trace-A
 * </pre>
 */
public final class InheritableTrap {

    static final InheritableThreadLocal<String> TRACE_ID = new InheritableThreadLocal<>();

    /** Runs each request on the calling thread and logs from a one-thread pool. */
    static List<String> run(List<String> requests) throws InterruptedException, ExecutionException {
        List<String> lines = new ArrayList<>();
        // The pool creates its only thread lazily, on the first submit, so that thread
        // inherits whatever TRACE_ID holds at that moment.
        ExecutorService pool = Executors.newFixedThreadPool(1);
        try {
            for (String request : requests) {
                TRACE_ID.set(request);
                String seen = pool.submit(TRACE_ID::get).get();
                lines.add("request " + request + " -> async task logged " + seen);
            }
        } finally {
            pool.shutdown();
            TRACE_ID.remove();
        }
        return lines;
    }

    public static void main(String[] args) throws InterruptedException, ExecutionException {
        run(List.of("trace-A", "trace-B", "trace-C")).forEach(System.out::println);
    }

    private InheritableTrap() {
    }
}
