package properly.part03;

import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The rules that follow from ConcurrentHashMap's design: no nulls, weakly consistent
 * iterators, and no updating the map from inside a compute function.
 *
 * <pre>java -cp part-03-concurrenthashmap/target/classes properly.part03.MapRules</pre>
 */
public final class MapRules {

    public static void main(String[] args) {
        Map<String, String> chm = new ConcurrentHashMap<>();
        try {
            chm.put(null, "v");
        } catch (NullPointerException e) {
            System.out.println("put(null, v): NullPointerException");
        }
        try {
            chm.put("k", null);
        } catch (NullPointerException e) {
            System.out.println("put(k, null): NullPointerException");
        }

        Map<Integer, Integer> plain = new HashMap<>(Map.of(1, 1, 2, 2, 3, 3));
        try {
            for (Integer k : plain.keySet()) plain.put(k + 100, 0);
        } catch (ConcurrentModificationException e) {
            System.out.println("HashMap: changing the map while iterating -> ConcurrentModificationException");
        }
        Map<Integer, Integer> concurrent = new ConcurrentHashMap<>(Map.of(1, 1, 2, 2, 3, 3));
        int seen = 0;
        for (Integer k : concurrent.keySet()) {
            concurrent.put(k + 100, 0);
            seen++;
        }
        System.out.printf("ConcurrentHashMap: no exception; the iterator saw %d keys while the map grew to %d%n",
                seen, concurrent.size());

        ConcurrentHashMap<String, Integer> nested = new ConcurrentHashMap<>();
        try {
            nested.computeIfAbsent("a", k -> nested.computeIfAbsent("a", k2 -> 1));
        } catch (IllegalStateException e) {
            System.out.println("updating the map inside computeIfAbsent: IllegalStateException: " + e.getMessage());
        }

        ConcurrentHashMap<Long, Long> big = new ConcurrentHashMap<>();
        for (long i = 0; i < 1_000; i++) big.put(i, i);
        System.out.printf("size() = %d, mappingCount() = %d (a long, preferred for large maps)%n", big.size(), big.mappingCount());
    }

    private MapRules() {
    }
}
