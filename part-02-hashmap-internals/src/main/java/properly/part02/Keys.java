package properly.part02;

/** Keys with a hash code you choose, for putting entries in exactly the bucket you want. */
public final class Keys {

    /** Equal by id; hash code chosen by the caller. Not Comparable. */
    public record FixedHash(int id, int hash) {
        @Override
        public int hashCode() {
            return hash;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof FixedHash other && other.id == id;
        }
    }

    /** Same, but Comparable, so a tree bin can order the keys properly. */
    public record ComparableFixedHash(int id, int hash) implements Comparable<ComparableFixedHash> {
        @Override
        public int hashCode() {
            return hash;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof ComparableFixedHash other && other.id == id;
        }

        @Override
        public int compareTo(ComparableFixedHash other) {
            return Integer.compare(id, other.id);
        }
    }

    /** A mutable key whose hash code depends on fields that can change: the bug in Part 2. */
    public static final class MutablePoint {
        public int x;
        public int y;

        public MutablePoint(int x, int y) {
            this.x = x;
            this.y = y;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof MutablePoint p && p.x == x && p.y == y;
        }

        @Override
        public int hashCode() {
            return 31 * x + y;
        }
    }

    /** The fix: an immutable key. */
    public record Point(int x, int y) {
    }

    private Keys() {
    }
}
