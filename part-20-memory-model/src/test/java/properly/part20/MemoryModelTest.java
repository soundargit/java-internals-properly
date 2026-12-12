package properly.part20;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MemoryModelTest {

    /**
     * The one outcome the Java Memory Model forbids here: with volatile x and y, both threads
     * can never read 0. Plain and release/acquire are allowed to show it, so they're not
     * asserted; run Dekker's main or the jcstress tests to see them.
     */
    @Test
    void volatileDekkerNeverReadsBothZero() throws InterruptedException {
        assertEquals(0, Dekker.countBothZero(new Dekker.Volatile(), 200_000));
    }

    @Test
    void finalFieldIsReadAsNullWhenThisEscapesTheConstructor() {
        new ThisEscape.Account("GBP");
        assertEquals("currency = null", ThisEscape.lastDescription);
    }

    @Test
    void listenerRegisteredFromItsConstructorIsSeenHalfBuilt() {
        List<ThisEscape.Listener> registry = new ArrayList<>() {
            @Override
            public boolean add(ThisEscape.Listener listener) {
                assertNull(listener.events(), "the final field isn't assigned yet");
                return super.add(listener);
            }
        };
        new ThisEscape.Listener(registry);
        assertEquals(1, registry.size());
    }

    @Test
    void immutableConfigCopiesItsCollections() {
        Map<String, String> settings = new HashMap<>(Map.of("mode", "live"));
        List<String> hosts = new ArrayList<>(List.of("a", "b"));
        PublicationKit.Config config = new PublicationKit.Config(settings, hosts);
        settings.put("mode", "test");
        hosts.add("c");
        assertEquals("live", config.settings().get("mode"));
        assertEquals(List.of("a", "b"), config.hosts());
        assertThrows(UnsupportedOperationException.class, () -> config.hosts().add("d"));
    }

    @Test
    void volatileHolderPublishesTheNewConfigToAnotherThread() throws InterruptedException {
        PublicationKit.ConfigHolder holder = new PublicationKit.ConfigHolder(new PublicationKit.Config(Map.of(), List.of("old")));
        PublicationKit.Config fresh = new PublicationKit.Config(Map.of(), List.of("new"));
        Thread writer = new Thread(() -> holder.reload(fresh));
        writer.start();
        writer.join();
        assertSame(fresh, holder.current());
    }

    @Test
    void releaseAcquireHandsOverASnapshot() throws InterruptedException {
        PublicationKit.SnapshotHolder<List<String>> holder = new PublicationKit.SnapshotHolder<>();
        assertNull(holder.read());
        List<String> snapshot = List.of("x", "y");
        Thread producer = new Thread(() -> holder.publish(snapshot));
        producer.start();
        producer.join();
        assertSame(snapshot, holder.read());
    }

    @Test
    void factoryRegistersAFullyBuiltListener() {
        List<PublicationKit.Listener> registry = new ArrayList<>();
        PublicationKit.Listener listener = PublicationKit.Listener.create(registry);
        assertSame(listener, registry.get(0));
    }
}
