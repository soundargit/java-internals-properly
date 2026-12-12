package properly.part19;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import jdk.jfr.Category;
import jdk.jfr.Event;
import jdk.jfr.Label;
import jdk.jfr.Name;

/**
 * Part 19's test app: flat CPU, rising latency. Each "checkout" renders a page (allocation),
 * updates a shared total under a lock (contention), parses a bad quantity (an exception), and
 * records a custom JFR event.
 *
 * <pre>
 * java -XX:StartFlightRecording=filename=shop.jfr -cp part-19-jfr-beyond-hot-methods/target/classes properly.part19.Shop
 * jfr view contention-by-site shop.jfr
 * jfr view allocation-by-site shop.jfr
 * jfr view hot-methods shop.jfr
 * jfr view exception-by-site shop.jfr
 * jfr view com.acme.Checkout shop.jfr
 * </pre>
 */
public final class Shop {

    @Name("com.acme.Checkout")
    @Label("Checkout")
    @Category("Acme")
    static class CheckoutEvent extends Event {
        @Label("Order Id")
        String orderId;

        @Label("Items")
        int items;
    }

    static final Object LOCK = new Object();
    static long total;

    static String render(int i) {
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < 200; k++) sb.append("item-").append(i).append(k);
        return sb.toString();
    }

    static int parse(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    static void checkout(int i) {
        CheckoutEvent ev = new CheckoutEvent();
        ev.begin();
        String page = render(i);
        synchronized (LOCK) {
            total += page.length();
            try {
                Thread.sleep(0, 200_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        parse("qty-" + i);
        ev.orderId = "ord-" + i;
        ev.items = i % 7;
        ev.commit();
    }

    /** Runs checkouts on 4 threads for {@code seconds}. */
    static void run(int seconds) throws InterruptedException {
        ThreadPoolExecutor pool = new ThreadPoolExecutor(4, 4, 0, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(100), new ThreadPoolExecutor.CallerRunsPolicy());
        long end = System.currentTimeMillis() + seconds * 1_000L;
        int n = 0;
        while (System.currentTimeMillis() < end) {
            int i = n++;
            pool.submit(() -> checkout(i));
        }
        pool.shutdown();
        pool.awaitTermination(30, TimeUnit.SECONDS);
    }

    public static void main(String[] args) throws InterruptedException {
        run(args.length > 0 ? Integer.parseInt(args[0]) : 12);
    }

    private Shop() {
    }
}
