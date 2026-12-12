package properly.part18;

import java.net.URLClassLoader;
import java.nio.file.Path;

/**
 * Reproduces every error in Part 18, in the article's order, inside one JVM.
 *
 * <pre>java -cp part-18-noclassdeffounderror/target/classes properly.part18.FiveCauses</pre>
 *
 * Needs a JDK (it compiles the broken programs at run time). Leave APP_PORT unset.
 * For the command-line version with real jars, see scripts/reproduce.sh.
 */
public final class FiveCauses {

    public static void main(String[] args) throws Throwable {
        ClassLab lab = ClassLab.inTempFolder();
        System.out.println("(work folder: " + lab.work() + ")\n");

        section("ClassNotFoundException: a lookup by name");
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.out.println(e);
        }

        section("Cause 1: the class really is missing at runtime");
        Path lib = lab.compile("lib", "lib.Helper", Sources.HELPER);
        Path app = lab.compile("app", "app.Main", Sources.MAIN, lib);
        try (URLClassLoader withoutLib = ClassLab.loader("app", app)) {
            ClassLab.runMain(withoutLib, "app.Main");
        } catch (NoClassDefFoundError e) {
            printPrinted(e);
            printChain(e);
        }

        section("Cause 2: \"Could not initialize class\" (the class is there)");
        for (int call = 1; call <= 3; call++) {
            try {
                Config.port();
                System.out.println("call " + call + ": APP_PORT is set to a number, so nothing failed");
            } catch (Throwable t) {
                System.out.println("call " + call + ": " + t);
                if (t.getCause() != null) System.out.println("    cause: " + t.getCause());
            }
        }

        section("Cause 3: the class is there, but it's the wrong version");
        Path v1 = lab.jar(lab.compile("v1", "lib.Pricing", Sources.PRICING_V1), "pricing-1.0.jar");
        Path v2 = lab.jar(lab.compile("v2", "lib.Pricing", Sources.PRICING_V2), "pricing-2.0.jar");
        Path pricingApp = lab.compile("pricing-app", "App", Sources.APP, v1);
        try (URLClassLoader v1First = ClassLab.loader("app", pricingApp, v1, v2)) {
            System.out.println("-cp app:pricing-1.0.jar:pricing-2.0.jar");
            System.out.print(indent(ClassLab.runMain(v1First, "App")));
        }
        try (URLClassLoader v2First = ClassLab.loader("app", pricingApp, v2, v1)) {
            System.out.println("-cp app:pricing-2.0.jar:pricing-1.0.jar");
            ClassLab.runMain(v2First, "App");
        } catch (NoSuchMethodError e) {
            printPrinted(e);
            System.out.println("    " + e);
            Class<?> winner = Class.forName("lib.Pricing", false, ClassLab.loader("check", pricingApp, v2, v1));
            System.out.println("    lib.Pricing came from " + winner.getProtectionDomain().getCodeSource().getLocation());
        }

        section("Cause 4: compiled for a newer Java than you run");
        Path newer = lab.compile("newer", "App", Sources.APP, v1);
        ClassLab.setMajorVersion(newer.resolve("App.class"), ClassLab.runtimeMajorVersion() + 1);
        try (URLClassLoader loader = ClassLab.loader("app", newer, v1)) {
            Class.forName("App", false, loader);
        } catch (UnsupportedClassVersionError e) {
            System.out.println(e);
        }

        section("Cause 5: same name, different class loader");
        Path caster = lab.compile("caster", "Caster", Sources.CASTER, v1);
        try (URLClassLoader a = ClassLab.loader("plugin-a", v1);
             URLClassLoader b = ClassLab.loader("plugin-b", caster, v1)) {
            Class<?> fromA = a.loadClass("lib.Pricing");
            Class<?> fromB = b.loadClass("lib.Pricing");
            System.out.println("same name: " + fromA.getName().equals(fromB.getName()) + ", same class: " + (fromA == fromB));
            Object pricingFromA = fromA.getDeclaredConstructor().newInstance();
            b.loadClass("Caster").getMethod("describe", Object.class).invoke(null, pricingFromA);
        } catch (java.lang.reflect.InvocationTargetException e) {
            System.out.println(e.getCause());
        }
    }

    private static void section(String title) {
        System.out.println("\n== " + title);
    }

    private static void printPrinted(Throwable t) {
        for (Throwable s : t.getSuppressed()) {
            if (s instanceof ClassLab.PrintedOutput printed) System.out.print(indent(printed.getMessage()));
        }
    }

    private static void printChain(Throwable t) {
        System.out.println(t);
        for (Throwable c = t.getCause(); c != null; c = c.getCause()) System.out.println("Caused by: " + c);
    }

    private static String indent(String text) {
        return text.lines().map(line -> "    " + line + "\n").reduce("", String::concat);
    }

    private FiveCauses() {
    }
}
