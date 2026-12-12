package properly.part18;

/** The small programs Part 18 compiles and breaks, as source strings. */
final class Sources {

    /** Cause 1: an app that prints, then uses a library class. */
    static final String MAIN = """
            package app;
            public class Main {
                public static void main(String[] args) {
                    System.out.println("starting");
                    System.out.println(lib.Helper.hi());
                }
            }
            """;

    static final String HELPER = """
            package lib;
            public class Helper {
                public static String hi() { return "hi"; }
            }
            """;

    /** Cause 3: two versions of one library; 2.0 changes price(String) to price(String, String). */
    static final String PRICING_V1 = """
            package lib;
            public class Pricing {
                public static String version() { return "1.0"; }
                public static long price(String sku) { return 100; }
            }
            """;

    static final String PRICING_V2 = """
            package lib;
            public class Pricing {
                public static String version() { return "2.0"; }
                public static long price(String sku, String currency) { return 120; }
            }
            """;

    /** Compiled against Pricing 1.0. */
    static final String APP = """
            public class App {
                public static void main(String[] args) {
                    System.out.println("Pricing " + lib.Pricing.version());
                    System.out.println(lib.Pricing.price("A1"));
                }
            }
            """;

    /** Cause 5: code in one plugin that casts an object it was handed to its own lib.Pricing. */
    static final String CASTER = """
            public class Caster {
                public static String describe(Object o) {
                    lib.Pricing pricing = (lib.Pricing) o;
                    return "cast worked: " + pricing;
                }
            }
            """;

    private Sources() {
    }
}
