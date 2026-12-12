package properly.part09;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The usual suspect from Part 9: a cache that only ever grows, and the bounded fix. */
public final class SessionCache {

    /** What the cache holds: an id plus some per-session data. */
    public static final class Session {
        final String id;
        final byte[] data = new byte[10 * 1024];

        Session(String id) {
            this.id = id;
        }
    }

    /** The leak: a static map that every request adds to and nothing ever removes from. */
    public static final class Leaky {
        static final Map<String, Session> CACHE = new ConcurrentHashMap<>();

        public static void onRequest(String sessionId) {
            CACHE.computeIfAbsent(sessionId, Session::new);
        }

        public static int size() {
            return CACHE.size();
        }

        static void clear() {
            CACHE.clear();
        }
    }

    /** The fix: a size limit with least-recently-used eviction. */
    public static final class Bounded {
        private final Map<String, Session> cache;

        public Bounded(int maxEntries) {
            cache = new LinkedHashMap<>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Session> eldest) {
                    return size() > maxEntries;
                }
            };
        }

        public synchronized void onRequest(String sessionId) {
            cache.computeIfAbsent(sessionId, Session::new);
        }

        public synchronized int size() {
            return cache.size();
        }

        public synchronized boolean contains(String sessionId) {
            return cache.containsKey(sessionId);
        }
    }

    private SessionCache() {
    }
}
