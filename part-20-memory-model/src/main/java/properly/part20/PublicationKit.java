package properly.part20;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.List;
import java.util.Map;

/** Part 20's copy-paste kit as compilable, tested classes. */
public final class PublicationKit {

    /** 1. Immutable: safe to share through any reference. */
    public record Price(String currency, long minor) {
    }

    /** An immutable config whose list is copied, so the final-field guarantee covers it. */
    public record Config(Map<String, String> settings, List<String> hosts) {
        public Config {
            settings = Map.copyOf(settings);
            hosts = List.copyOf(hosts);
        }
    }

    /** 2. One-time publication of a new object: a volatile reference. */
    public static final class ConfigHolder {
        private volatile Config config;

        public ConfigHolder(Config initial) {
            config = initial;
        }

        public void reload(Config fresh) {
            config = fresh; // every write made while building fresh is published with it
        }

        public Config current() {
            return config;
        }
    }

    /** 3. Library-style hand-off with VarHandle release/acquire. */
    public static final class SnapshotHolder<T> {
        private T snapshot;
        private static final VarHandle SNAPSHOT;

        static {
            try {
                SNAPSHOT = MethodHandles.lookup().findVarHandle(SnapshotHolder.class, "snapshot", Object.class);
            } catch (ReflectiveOperationException e) {
                throw new ExceptionInInitializerError(e);
            }
        }

        public void publish(T value) {
            SNAPSHOT.setRelease(this, value);
        }

        @SuppressWarnings("unchecked")
        public T read() {
            return (T) SNAPSHOT.getAcquire(this);
        }
    }

    /** 4. Register listeners after construction, not inside it. */
    public static final class Listener {
        private Listener() {
        }

        public static Listener create(List<Listener> registry) {
            Listener listener = new Listener();
            registry.add(listener);
            return listener;
        }
    }

    private PublicationKit() {
    }
}
