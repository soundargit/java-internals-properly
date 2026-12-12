package properly.part14;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.zip.GZIPInputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Route 1: the app serves its own dumps, so the image needs no jcmd, shell or tar. */
class DumpEndpointsTest {

    HttpServer server;
    final HttpClient client = HttpClient.newHttpClient();

    @BeforeEach
    void start() throws Exception {
        server = OrdersApp.start(0);
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    byte[] get(String path) throws Exception {
        HttpResponse<byte[]> r = client.send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + server.getAddress().getPort() + path)).build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200, r.statusCode());
        return r.body();
    }

    @Test
    void classicThreadDumpMissesParkedVirtualThreads() throws Exception {
        String dump = new String(get("/threaddump"));
        assertTrue(dump.contains("\"main\""), "platform threads are there");
        assertFalse(dump.contains("order-worker-0"), "parked virtual threads are not");
    }

    @Test
    void jsonThreadDumpIncludesVirtualThreads() throws Exception {
        String json = new String(get("/threads.json"));
        assertTrue(json.contains("\"order-worker-0\""), json.substring(0, Math.min(300, json.length())));
    }

    @Test
    void heapDumpComesBackAsAGzippedHprof() throws Exception {
        byte[] gz = get("/heapdump");
        try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(gz))) {
            assertEquals("JAVA PROFILE 1.0.2", new String(in.readNBytes(18)));
        }
    }
}
