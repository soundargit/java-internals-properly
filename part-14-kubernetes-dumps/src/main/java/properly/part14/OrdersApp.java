package properly.part14;

import com.sun.management.HotSpotDiagnosticMXBean;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.zip.GZIPOutputStream;

/**
 * A stand-in for a service in a locked-down pod, with Part 14's Route 1 built in: it serves its
 * own dumps on a management port, the way Spring Boot Actuator's threaddump and heapdump
 * endpoints do. No jcmd, shell or tar needed in the image.
 *
 * <pre>
 * java -cp part-14-kubernetes-dumps/target/classes properly.part14.OrdersApp
 * curl localhost:8081/threaddump          # classic text dump (platform threads)
 * curl localhost:8081/threads.json        # new-style dump, includes virtual threads
 * curl -o heap.hprof.gz localhost:8081/heapdump
 * </pre>
 *
 * Only expose this port inside the cluster: a heap dump contains secrets and customer data.
 */
public final class OrdersApp {

    static final CountDownLatch NEVER = new CountDownLatch(1);

    public static HttpServer start(int port) throws IOException {
        // Some "work": parked virtual threads, which a classic thread dump doesn't show.
        for (int i = 0; i < 3; i++) {
            Thread.ofVirtual().name("order-worker-" + i).start(() -> {
                try {
                    NEVER.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/threaddump", OrdersApp::threadDump);
        server.createContext("/threads.json", OrdersApp::threadsJson);
        server.createContext("/heapdump", OrdersApp::heapDump);
        server.createContext("/", ex -> send(ex, "text/plain", "orders up\n".getBytes()));
        server.start();
        return server;
    }

    static void threadDump(HttpExchange ex) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (ThreadInfo info : ManagementFactory.getThreadMXBean().dumpAllThreads(true, true)) sb.append(info);
        send(ex, "text/plain", sb.toString().getBytes());
    }

    static void threadsJson(HttpExchange ex) throws IOException {
        Path file = Files.createTempDirectory("threads").resolve("threads.json");
        ManagementFactory.getPlatformMXBean(HotSpotDiagnosticMXBean.class)
                .dumpThreads(file.toString(), HotSpotDiagnosticMXBean.ThreadDumpFormat.JSON);
        send(ex, "application/json", Files.readAllBytes(file));
        Files.deleteIfExists(file);
    }

    static void heapDump(HttpExchange ex) throws IOException {
        Path file = Files.createTempDirectory("heap").resolve("heap.hprof"); // dumpHeap needs .hprof
        ManagementFactory.getPlatformMXBean(HotSpotDiagnosticMXBean.class).dumpHeap(file.toString(), true);
        ex.getResponseHeaders().add("Content-Type", "application/gzip");
        ex.sendResponseHeaders(200, 0);
        try (OutputStream body = ex.getResponseBody(); GZIPOutputStream gz = new GZIPOutputStream(body)) {
            Files.copy(file, gz);
        }
        Files.deleteIfExists(file);
    }

    static void send(HttpExchange ex, String type, byte[] body) throws IOException {
        ex.getResponseHeaders().add("Content-Type", type);
        ex.sendResponseHeaders(200, body.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(body);
        }
    }

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8081;
        start(port);
        System.out.println("orders listening on " + port + ", pid " + ProcessHandle.current().pid());
        NEVER.await();
    }

    private OrdersApp() {
    }
}
