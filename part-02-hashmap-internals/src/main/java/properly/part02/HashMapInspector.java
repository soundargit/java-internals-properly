package properly.part02;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

/**
 * Looks inside a {@link HashMap}'s private bucket table, so the mechanics in Part 2 can be
 * seen rather than taken on trust. It reads OpenJDK implementation fields by reflection,
 * which needs:
 *
 * <pre>--add-opens java.base/java.util=ALL-UNNAMED</pre>
 *
 * The tests set this through Surefire; add it yourself when running the experiments.
 * These are implementation details, not API: they hold for OpenJDK 8 to 25 and may change.
 */
public final class HashMapInspector {

    private static final Field TABLE = field(HashMap.class, "table");
    private static final Field SET_MAP = field(HashSet.class, "map");

    /** The spread step from HashMap.hash(): fold the high 16 bits into the low 16. */
    public static int spread(int hashCode) {
        return hashCode ^ (hashCode >>> 16);
    }

    /** The bucket a key goes to in a table of the given (power-of-two) capacity. */
    public static int bucketIndex(Object key, int capacity) {
        int h = key == null ? 0 : spread(key.hashCode());
        return (capacity - 1) & h;
    }

    /** Number of buckets; 0 before the first put, because the table is created lazily. */
    public static int capacity(HashMap<?, ?> map) {
        Object[] table = table(map);
        return table == null ? 0 : table.length;
    }

    /** The map behind a HashSet. */
    @SuppressWarnings("unchecked")
    public static <E> HashMap<E, Object> backingMap(HashSet<E> set) {
        try {
            return (HashMap<E, Object>) SET_MAP.get(set);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** What a bucket holds: "empty", "list" (plain nodes) or "tree" (red-black tree nodes). */
    public static String binKind(HashMap<?, ?> map, int index) {
        Object first = table(map)[index];
        if (first == null) return "empty";
        return first.getClass().getSimpleName().equals("TreeNode") ? "tree" : "list";
    }

    /** How many entries a bucket holds. Tree bins keep their next links, so this works for both kinds. */
    public static int binSize(HashMap<?, ?> map, int index) {
        int size = 0;
        for (Object node = table(map)[index]; node != null; node = next(node)) size++;
        return size;
    }

    /** The keys stored in one bucket, in chain order. */
    public static List<Object> keysInBin(HashMap<?, ?> map, int index) {
        List<Object> keys = new ArrayList<>();
        for (Object node = table(map)[index]; node != null; node = next(node)) keys.add(read(node, "key"));
        return keys;
    }

    /** How many buckets hold at least one entry. */
    public static int occupiedBuckets(HashMap<?, ?> map) {
        int count = 0;
        for (Object bin : table(map)) if (bin != null) count++;
        return count;
    }

    private static Object[] table(HashMap<?, ?> map) {
        try {
            return (Object[]) TABLE.get(map);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object next(Object node) {
        return read(node, "next");
    }

    private static Object read(Object node, String name) {
        try {
            Field f = nodeField(node.getClass(), name);
            return f.get(node);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Field nodeField(Class<?> type, String name) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
                // keep looking in the superclass: TreeNode extends LinkedHashMap.Entry extends HashMap.Node
            }
        }
        throw new IllegalStateException("no field " + name + " on " + type);
    }

    private static Field field(Class<?> type, String name) {
        try {
            Field f = type.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException(e);
        } catch (RuntimeException e) {
            throw new IllegalStateException(
                    "Run with --add-opens java.base/java.util=ALL-UNNAMED to look inside HashMap", e);
        }
    }

    private HashMapInspector() {
    }
}
