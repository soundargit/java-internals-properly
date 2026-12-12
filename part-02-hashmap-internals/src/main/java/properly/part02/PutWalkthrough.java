package properly.part02;

import static properly.part02.HashMapInspector.binKind;
import static properly.part02.HashMapInspector.binSize;
import static properly.part02.HashMapInspector.bucketIndex;
import static properly.part02.HashMapInspector.capacity;
import static properly.part02.HashMapInspector.occupiedBuckets;
import static properly.part02.HashMapInspector.spread;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

/**
 * Walks through Part 2 step by step, printing what is really inside the map.
 *
 * <pre>
 * java --add-opens java.base/java.util=ALL-UNNAMED \
 *      -cp part-02-hashmap-internals/target/classes properly.part02.PutWalkthrough
 * </pre>
 */
public final class PutWalkthrough {

    public static void main(String[] args) {
        System.out.println("== Step 1: spread the hash");
        HashMap<Keys.FixedHash, String> highBits = new HashMap<>();
        for (int i = 1; i <= 12; i++) highBits.put(new Keys.FixedHash(i, i << 16), "v");
        System.out.printf("12 keys whose hash codes differ only above bit 16: without the spread they would all use bucket %d;%n",
                ((16 - 1) & (1 << 16)));
        System.out.printf("with it, they occupy %d of %d buckets%n", occupiedBuckets(highBits), capacity(highBits));

        System.out.println("\n== Step 2: capacity is a power of two, index is a bit-mask");
        HashMap<String, String> asked100 = new HashMap<>(100);
        asked100.put("k", "v");
        System.out.printf("new HashMap<>(100) -> %d buckets; \"k\" goes to bucket %d (spread hash %d & %d)%n",
                capacity(asked100), bucketIndex("k", 128), spread("k".hashCode()), 127);

        System.out.println("\n== Step 4: long chains turn into trees (8 in a bucket, 64+ buckets)");
        HashMap<Keys.ComparableFixedHash, String> colliding = new HashMap<>();
        for (int i = 1; i <= 11; i++) {
            colliding.put(new Keys.ComparableFixedHash(i, 42), "v");
            int bin = bucketIndex(new Keys.ComparableFixedHash(i, 42), capacity(colliding));
            System.out.printf("  %2d colliding keys: %3d buckets, bucket %2d is a %s of %d%n",
                    i, capacity(colliding), bin, binKind(colliding, bin), binSize(colliding, bin));
        }

        System.out.println("\n== Step 5: resizing at 75% full, each entry stays or moves by the old capacity");
        HashMap<Integer, String> growing = new HashMap<>();
        int last = 0;
        for (int i = 1; i <= 100; i++) {
            growing.put(i, "v");
            if (capacity(growing) != last) {
                System.out.printf("  after %3d entries: %3d buckets%n", i, capacity(growing));
                last = capacity(growing);
            }
        }
        System.out.printf("  key 3 and key 19 at 16 buckets: %d and %d; at 32 buckets: %d and %d%n",
                bucketIndex(3, 16), bucketIndex(19, 16), bucketIndex(3, 32), bucketIndex(19, 32));

        HashMap<Integer, String> presized = HashMap.newHashMap(100);
        HashMap<Integer, String> naive = new HashMap<>(100);
        int naiveResizes = 0;
        int naiveCapacity = 0;
        for (int i = 0; i < 100; i++) {
            presized.put(i, "v");
            naive.put(i, "v");
            if (capacity(naive) != naiveCapacity) {
                if (naiveCapacity != 0) naiveResizes++;
                naiveCapacity = capacity(naive);
            }
        }
        System.out.printf("  100 entries: HashMap.newHashMap(100) -> %d buckets, no resize; new HashMap<>(100) -> %d buckets after %d resize(s)%n",
                capacity(presized), capacity(naive), naiveResizes);

        System.out.println("\n== The bug: mutating a key after it was stored");
        Set<Keys.MutablePoint> points = new HashSet<>();
        Keys.MutablePoint p = new Keys.MutablePoint(1, 2);
        points.add(p);
        p.x = 99;
        System.out.printf("  contains: %s, remove: %s, size: %d%n", points.contains(p), points.remove(p), points.size());

        System.out.println("\n== The null key lives in bucket 0");
        HashMap<String, String> withNull = new HashMap<>();
        withNull.put(null, "null key");
        System.out.printf("  bucket 0 holds %s%n", HashMapInspector.keysInBin(withNull, 0));
    }

    private PutWalkthrough() {
    }
}
