package properly.part11;

import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Part 11's payoff, replayed with the real compiler: add PartiallyRefunded to the sealed
 * interface and every switch without a case for it stops compiling, unless someone added a
 * default. Then the same change against a class compiled earlier: MatchException at runtime.
 *
 * <pre>java -cp part-11-records-sealed-patterns/target/classes properly.part11.ExhaustivenessDemo</pre>
 *
 * Needs a JDK (it runs javac).
 */
public final class ExhaustivenessDemo {

    static final String RESULT_V1 = """
            package demo;
            public sealed interface Result permits Approved, Declined, Pending {}
            """;
    static final String RESULT_V2 = """
            package demo;
            public sealed interface Result permits Approved, Declined, Pending, PartiallyRefunded {}
            """;
    static final Map<String, String> CASES = Map.of(
            "demo/Approved.java", "package demo; public record Approved(String code) implements Result {}",
            "demo/Declined.java", "package demo; public record Declined(String reason) implements Result {}",
            "demo/Pending.java", "package demo; public record Pending(long until) implements Result {}");
    static final String PARTIAL = "package demo; public record PartiallyRefunded(long pence) implements Result {}";

    static final String REPORT_NO_DEFAULT = """
            package demo;
            public class Report {
                public static String status(Result r) {
                    return switch (r) {
                        case Approved a -> "ok";
                        case Declined d -> "failed";
                        case Pending p -> "waiting";
                    };
                }
            }
            """;
    static final String REPORT_WITH_DEFAULT = """
            package demo;
            public class Report {
                public static String status(Result r) {
                    return switch (r) {
                        case Approved a -> "ok";
                        default -> "failed";
                    };
                }
            }
            """;

    static Map<String, String> with(Map<String, String> base, String file, String content) {
        var m = new java.util.HashMap<>(base);
        m.put(file, content);
        return m;
    }

    /** Version 2 of the hierarchy plus a report switch: does it compile? */
    static Compiler.Result compileAfterAddingACase(Path work, String report) {
        var sources = with(with(with(CASES, "demo/Result.java", RESULT_V2), "demo/PartiallyRefunded.java", PARTIAL),
                "demo/Report.java", report);
        return Compiler.compile(work, "v2-" + Math.abs(report.hashCode()), sources);
    }

    /**
     * Compiles Report against version 1, then the hierarchy as version 2 on its own, and calls
     * the old Report with the new case. Returns the exception the call threw.
     */
    static Throwable separatelyCompiledSwitch(Path work) throws Exception {
        Compiler.Result v1 = Compiler.compile(work, "v1", with(with(CASES, "demo/Result.java", RESULT_V1),
                "demo/Report.java", REPORT_NO_DEFAULT));
        if (!v1.ok()) throw new IllegalStateException(v1.messages());
        Compiler.Result v2 = Compiler.compile(work, "v2-lib",
                with(with(CASES, "demo/Result.java", RESULT_V2), "demo/PartiallyRefunded.java", PARTIAL));
        if (!v2.ok()) throw new IllegalStateException(v2.messages());

        Path oldReport = Files.createDirectories(work.resolve("old-report/demo"));
        Files.copy(v1.classes().resolve("demo/Report.class"), oldReport.resolve("Report.class"));

        URL[] urls = {work.resolve("old-report").toUri().toURL(), v2.classes().toUri().toURL()};
        try (URLClassLoader loader = new URLClassLoader(urls, ClassLoader.getPlatformClassLoader())) {
            Class<?> resultType = loader.loadClass("demo.Result");
            Object refund = loader.loadClass("demo.PartiallyRefunded").getConstructor(long.class).newInstance(500L);
            try {
                loader.loadClass("demo.Report").getMethod("status", resultType).invoke(null, refund);
                return null;
            } catch (InvocationTargetException e) {
                return e.getCause();
            }
        }
    }

    public static void main(String[] args) throws Exception {
        Path work = Files.createTempDirectory("part11-");
        Compiler.Result noDefault = compileAfterAddingACase(work, REPORT_NO_DEFAULT);
        System.out.println("Added PartiallyRefunded, switch without default: compiles = " + noDefault.ok());
        noDefault.messages().lines().filter(l -> l.contains("error")).forEach(l -> System.out.println("  " + l.trim()));
        Compiler.Result withDefault = compileAfterAddingACase(work, REPORT_WITH_DEFAULT);
        System.out.println("Added PartiallyRefunded, switch with default:    compiles = " + withDefault.ok()
                + "  (the bug from the article's opening)");
        System.out.println("Old compiled switch meets the new case at runtime: " + separatelyCompiledSwitch(work));
    }

    private ExhaustivenessDemo() {
    }
}
