package properly.part02;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static properly.part02.HashMapInspector.binKind;
import static properly.part02.HashMapInspector.binSize;
import static properly.part02.HashMapInspector.bucketIndex;
import static properly.part02.HashMapInspector.capacity;
import static properly.part02.HashMapInspector.occupiedBuckets;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Part 2's mechanics, checked against the real bucket table. These read OpenJDK
 * implementation details (Surefire adds --add-opens java.base/java.util=ALL-UNNAMED).
 */
class HashMapInternalsTest {

    @Test
    void spreadLetsHighBitsChooseTheBucket() {
        HashMap<Keys.FixedHash, String> map = new HashMap<>();
        for (int i = 1; i <= 12; i++) map.put(new Keys.FixedHash(i, i << 16), "v");
        assertEquals(16, capacity(map));
        // Without h ^ (h >>> 16) every one of these hashes masks to bucket 0.
        for (int i = 1; i <= 12; i++) assertEquals(0, (16 - 1) & (i << 16));
        assertEquals(12, occupiedBuckets(map));
    }

    @Test
    void capacityRoundsUpToAPowerOfTwo() {
        HashMap<String, String> map = new HashMap<>(100);
        assertEquals(0, capacity(map), "the table is created on the first put");
        map.put("k", "v");
        assertEquals(128, capacity(map));
    }

    @Test
    void defaultMapResizesAt75PercentByDoubling() {
        HashMap<Integer, String> map = new HashMap<>();
        int[] capacityAfter = new int[101];
        for (int i = 1; i <= 100; i++) {
            map.put(i, "v");
            capacityAfter[i] = capacity(map);
        }
        assertEquals(16, capacityAfter[12]);
        assertEquals(32, capacityAfter[13]);   // 13 > 16 x 0.75
        assertEquals(64, capacityAfter[25]);
        assertEquals(128, capacityAfter[49]);
        assertEquals(256, capacityAfter[97]);
    }

    @Test
    void resizeKeepsOrMovesEachEntryByTheOldCapacity() {
        // Hashes 3 and 19 share bucket 3 at 16 buckets; bit 4 decides where each goes at 32.
        assertEquals(3, bucketIndex(3, 16));
        assertEquals(3, bucketIndex(19, 16));
        assertEquals(3, bucketIndex(3, 32));
        assertEquals(3 + 16, bucketIndex(19, 32));
    }

    @Test
    void newHashMapIsSizedForEntriesButTheConstructorIsSizedForBuckets() {
        HashMap<Integer, String> presized = HashMap.newHashMap(100);
        HashMap<Integer, String> naive = new HashMap<>(100);
        presized.put(0, "v");
        naive.put(0, "v");
        int presizedStart = capacity(presized);
        assertEquals(128, capacity(naive));
        for (int i = 1; i < 100; i++) {
            presized.put(i, "v");
            naive.put(i, "v");
        }
        assertEquals(presizedStart, capacity(presized), "newHashMap(100) never resized");
        assertEquals(256, capacity(naive), "new HashMap<>(100) resized at the 97th entry");
    }

    @Test
    void ninthCollidingKeyResizesWhileTheTableIsSmallerThan64() {
        HashMap<Keys.ComparableFixedHash, String> map = new HashMap<>();
        for (int i = 1; i <= 8; i++) map.put(new Keys.ComparableFixedHash(i, 42), "v");
        int bin = bucketIndex(new Keys.ComparableFixedHash(0, 42), 16);
        assertEquals("list", binKind(map, bin));
        assertEquals(8, binSize(map, bin));

        map.put(new Keys.ComparableFixedHash(9, 42), "v");
        assertEquals(32, capacity(map), "below 64 buckets, a long chain resizes instead of treeifying");
        map.put(new Keys.ComparableFixedHash(10, 42), "v");
        assertEquals(64, capacity(map));
        int bin64 = bucketIndex(new Keys.ComparableFixedHash(0, 42), 64);
        assertEquals("list", binKind(map, bin64));

        map.put(new Keys.ComparableFixedHash(11, 42), "v");
        assertEquals("tree", binKind(map, bin64), "at 64+ buckets, a ninth entry in a full chain makes a tree");
        assertEquals(11, binSize(map, bin64));
    }

    @Test
    void chainOfEightBecomesATreeOnTheNinthWhenTheTableIsBigEnough() {
        HashMap<Keys.ComparableFixedHash, String> map = new HashMap<>(64);
        for (int i = 1; i <= 8; i++) map.put(new Keys.ComparableFixedHash(i, 5), "v");
        assertEquals(64, capacity(map));
        assertEquals("list", binKind(map, 5));
        map.put(new Keys.ComparableFixedHash(9, 5), "v");
        assertEquals("tree", binKind(map, 5));
    }

    @Test
    void resizeSplitTurnsASmallHalfBackIntoAList() {
        // At 64 buckets, hashes 5 and 69 share bucket 5. At 128 they split into 5 and 69.
        HashMap<Keys.ComparableFixedHash, String> map = new HashMap<>(64);
        int id = 0;
        for (int i = 0; i < 7; i++) map.put(new Keys.ComparableFixedHash(id++, 5), "v");
        for (int i = 0; i < 4; i++) map.put(new Keys.ComparableFixedHash(id++, 69), "v");
        assertEquals("tree", binKind(map, 5));
        assertEquals(11, binSize(map, 5));

        // Fill other buckets until the map passes 48 entries and doubles to 128.
        int filler = 1_000;
        while (capacity(map) == 64) map.put(new Keys.ComparableFixedHash(id++, filler++ * 128 + 10), "v");
        assertEquals(128, capacity(map));

        assertEquals(7, binSize(map, 5));
        assertEquals("tree", binKind(map, 5), "7 entries is above the untreeify threshold of 6");
        assertEquals(4, binSize(map, 69));
        assertEquals("list", binKind(map, 69), "4 entries is at or below 6, so the half became a list");
    }

    @Test
    void treeBinsStillFindEveryKeyEvenWhenKeysArentComparable() {
        HashMap<Keys.FixedHash, Integer> map = new HashMap<>();
        for (int i = 0; i < 200; i++) map.put(new Keys.FixedHash(i, 42), i);
        assertEquals("tree", binKind(map, bucketIndex(new Keys.FixedHash(0, 42), capacity(map))));
        for (int i = 0; i < 200; i++) assertEquals(i, map.get(new Keys.FixedHash(i, 42)));
    }

    @Test
    void mutatedKeyIsStrandedInItsOldBucket() {
        Set<Keys.MutablePoint> points = new HashSet<>();
        Keys.MutablePoint p = new Keys.MutablePoint(1, 2);
        points.add(p);
        int oldBucket = bucketIndex(p, 16);
        p.x = 99;

        assertFalse(points.contains(p));
        assertFalse(points.remove(p));
        assertEquals(1, points.size());
        assertTrue(HashMapInspector.keysInBin(HashMapInspector.backingMap((HashSet<Keys.MutablePoint>) points), oldBucket)
                .contains(p), "the entry still sits in the bucket chosen by its old hash");
    }

    @Test
    void immutableRecordKeyCantBeStranded() {
        Set<Keys.Point> points = new HashSet<>();
        points.add(new Keys.Point(1, 2));
        assertTrue(points.contains(new Keys.Point(1, 2)));
    }

    @Test
    void nullKeyLivesInBucketZero() {
        HashMap<String, String> map = new HashMap<>();
        map.put(null, "a");
        map.put("b", null);
        assertEquals(Arrays.asList((Object) null), HashMapInspector.keysInBin(map, 0));
        assertEquals("a", map.get(null));
        assertTrue(map.containsKey("b"));
    }
}
