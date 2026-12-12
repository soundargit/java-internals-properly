package properly.part16;

/**
 * Prints whether {@code 128 == 128} for boxed Integers. The answer changes with
 * {@code -XX:AutoBoxCacheMax}, which is why Trap 1 can appear and disappear with a JVM flag.
 *
 * <pre>
 * java -cp part-16-equality-traps/target/classes properly.part16.BoxCache
 * java -XX:AutoBoxCacheMax=1000 -cp part-16-equality-traps/target/classes properly.part16.BoxCache
 * </pre>
 */
public final class BoxCache {

    @SuppressWarnings("NumberEquality")
    public static void main(String[] args) {
        Integer c = 128, d = 128;
        System.out.println("128 == 128: " + (c == d));
    }

    private BoxCache() {
    }
}
