package properly.part16;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Prints every trap from Part 16, in the article's order.
 *
 * <pre>java -cp part-16-equality-traps/target/classes properly.part16.EqualityTraps</pre>
 */
public final class EqualityTraps {

    @SuppressWarnings({"NumberEquality", "unlikely-arg-type"})
    public static void main(String[] args) {
        // Trap 1: Integer comparisons that break at 128
        Integer a = 127, b = 127, c = 128, d = 128;
        System.out.println("1. Integer 127 == 127: " + (a == b)
                + ",  128 == 128: " + (c == d)
                + ",  128.equals(128): " + c.equals(d));

        // Trap 2: a Map<Long, ...> that can't find key 1
        Map<Long, String> users = new HashMap<>();
        users.put(1L, "alice");
        int id = 1;
        System.out.println("2. Map<Long,..>.get(1) [int]: " + users.get(id)
                + ",  get(1L): " + users.get(1L)
                + ",  Long.valueOf(1).equals(1): " + Long.valueOf(1).equals(1));

        // Trap 3: BigDecimal keys that disappear from a TreeMap
        BigDecimal x = new BigDecimal("1.0"), y = new BigDecimal("1.00");
        System.out.println("3. 1.0 equals 1.00: " + x.equals(y)
                + ",  compareTo: " + x.compareTo(y)
                + ",  HashSet size: " + new HashSet<>(List.of(x, y)).size()
                + ",  TreeSet size: " + new TreeSet<>(List.of(x, y)).size()
                + ",  stripTrailingZeros equal: " + x.stripTrailingZeros().equals(y.stripTrailingZeros()));

        // Trap 4: new BigDecimal(0.1) is not 0.1
        System.out.println("4. new BigDecimal(0.1) = " + new BigDecimal(0.1));
        System.out.println("   BigDecimal.valueOf(0.1) = " + BigDecimal.valueOf(0.1)
                + ",  new BigDecimal(\"0.1\") = " + new BigDecimal("0.1"));
        System.out.println("   0.1 + 0.2 == 0.3: " + (0.1 + 0.2 == 0.3) + "  (0.1 + 0.2 = " + (0.1 + 0.2) + ")");

        // Trap 5: the entity that vanishes from a HashSet after save
        Set<AllFieldsOrder> pending = new HashSet<>();
        AllFieldsOrder order = new AllFieldsOrder("ORD-42");
        pending.add(order);
        order.id = 1001L; // the ORM assigns the generated id on save
        System.out.println("5. after save: contains(o): " + pending.contains(order)
                + ",  remove(o): " + pending.remove(order)
                + ",  size still: " + pending.size());

        // Bonus: NaN and negative zero
        System.out.println("6. NaN == NaN: " + (Double.NaN == Double.NaN)
                + ",  Double.valueOf(NaN).equals(NaN): " + Double.valueOf(Double.NaN).equals(Double.NaN)
                + ",  0.0 == -0.0: " + (0.0 == -0.0)
                + ",  Double.valueOf(0.0).equals(-0.0): " + Double.valueOf(0.0).equals(-0.0));
    }

    private EqualityTraps() {
    }
}
