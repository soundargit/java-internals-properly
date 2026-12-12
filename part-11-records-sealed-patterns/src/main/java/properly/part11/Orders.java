package properly.part11;

import java.util.Arrays;
import java.util.List;

/** The two places records still bite: mutable components and arrays. */
public final class Orders {

    public record OrderLine(String sku, int quantity) {
    }

    /** Looks immutable, isn't: the caller still holds the list. */
    public record LeakyOrder(String id, List<OrderLine> lines) {
    }

    /** The fix: an unmodifiable copy in the compact constructor. */
    public record Order(String id, List<OrderLine> lines) {
        public Order {
            lines = List.copyOf(lines);
        }
    }

    /** Default equals compares the array reference, not its contents. */
    public record Blob(byte[] data) {
    }

    /** The fix for arrays: override equals and hashCode (and toString) with Arrays.*. */
    public record FixedBlob(byte[] data) {
        @Override
        public boolean equals(Object o) {
            return o instanceof FixedBlob other && Arrays.equals(data, other.data);
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(data);
        }

        @Override
        public String toString() {
            return "FixedBlob" + Arrays.toString(data);
        }
    }

    private Orders() {
    }
}
