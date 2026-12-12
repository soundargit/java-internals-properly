package properly.part04;

import java.util.concurrent.atomic.AtomicInteger;

/** Part 4's three safe lazy singletons. Each counts how many times its constructor ran. */
public final class Singletons {

    /** Double-checked locking. Without volatile, a reader could see a half-built object. */
    public static final class DclConfig {
        static final AtomicInteger CONSTRUCTED = new AtomicInteger();
        private static volatile DclConfig instance;
        private final String region;

        private DclConfig() {
            CONSTRUCTED.incrementAndGet();
            region = "eu-west-2";
        }

        public static DclConfig getInstance() {
            DclConfig local = instance;          // one volatile read on the fast path
            if (local == null) {
                synchronized (DclConfig.class) {
                    local = instance;
                    if (local == null) {
                        local = new DclConfig();
                        instance = local;        // volatile write publishes the constructor's writes
                    }
                }
            }
            return local;
        }

        public String region() {
            return region;
        }
    }

    /**
     * Initialisation-on-demand holder: lazy and thread-safe with no volatile, because the JVM
     * initialises Holder exactly once, under its own lock, on first use (JLS 12.4.2).
     */
    public static final class HolderConfig {
        static final AtomicInteger CONSTRUCTED = new AtomicInteger();

        private HolderConfig() {
            CONSTRUCTED.incrementAndGet();
        }

        private static final class Holder {
            static final HolderConfig INSTANCE = new HolderConfig();
        }

        public static HolderConfig getInstance() {
            return Holder.INSTANCE;
        }

        /** Touches the outer class without touching Holder. */
        public static String describe() {
            return "holder idiom";
        }
    }

    /** A single-constant enum: also created once, and safe against reflection and serialization tricks. */
    public enum EnumConfig {
        INSTANCE;

        public String region() {
            return "eu-west-2";
        }
    }

    private Singletons() {
    }
}
