package properly.part18;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Every error in Part 18, rebuilt and checked. */
class FiveCausesTest {

    @TempDir
    Path work;

    @Test
    void classNotFoundExceptionIsACheckedLookupFailure() {
        ClassNotFoundException e = assertThrows(ClassNotFoundException.class,
                () -> Class.forName("com.mysql.cj.jdbc.Driver"));
        assertEquals("com.mysql.cj.jdbc.Driver", e.getMessage());
    }

    @Test
    void cause1MissingJarFailsOnFirstUseNotAtStartup() throws Throwable {
        ClassLab lab = new ClassLab(work);
        Path lib = lab.compile("lib", "lib.Helper", Sources.HELPER);
        Path app = lab.compile("app", "app.Main", Sources.MAIN, lib);

        try (URLClassLoader withLib = ClassLab.loader("app", app, lib)) {
            assertEquals("starting\nhi\n", ClassLab.runMain(withLib, "app.Main").replace("\r", ""));
        }
        try (URLClassLoader withoutLib = ClassLab.loader("app", app)) {
            NoClassDefFoundError e = assertThrows(NoClassDefFoundError.class, () -> ClassLab.runMain(withoutLib, "app.Main"));
            assertEquals("lib/Helper", e.getMessage());
            assertInstanceOf(ClassNotFoundException.class, e.getCause());
            assertEquals("lib.Helper", e.getCause().getMessage());
            assertTrue(printedBefore(e).startsWith("starting"), "main ran until it first touched Helper");
        }
    }

    @Test
    void cause2FailedStaticInitialiserBreaksTheClassForGood() {
        assumeTrue(System.getenv("APP_PORT") == null, "leave APP_PORT unset for this test");

        Throwable first = assertThrows(ExceptionInInitializerError.class, Config::port);
        assertInstanceOf(NumberFormatException.class, first.getCause());
        assertEquals("For input string: \"eighty\"", first.getCause().getMessage());

        for (int call = 2; call <= 3; call++) {
            NoClassDefFoundError later = assertThrows(NoClassDefFoundError.class, Config::port);
            assertEquals("Could not initialize class properly.part18.Config", later.getMessage());
            // Since JDK 18 (JDK-8048190) the later error carries the original failure as its cause.
            assertInstanceOf(ExceptionInInitializerError.class, later.getCause());
            assertTrue(later.getCause().getMessage().contains("NumberFormatException"), later.getCause().getMessage());
        }
    }

    @Test
    void cause3ClasspathOrderDecidesWhichVersionWins() throws Throwable {
        ClassLab lab = new ClassLab(work);
        Path v1 = lab.jar(lab.compile("v1", "lib.Pricing", Sources.PRICING_V1), "pricing-1.0.jar");
        Path v2 = lab.jar(lab.compile("v2", "lib.Pricing", Sources.PRICING_V2), "pricing-2.0.jar");
        Path app = lab.compile("app", "App", Sources.APP, v1);

        try (URLClassLoader v1First = ClassLab.loader("app", app, v1, v2)) {
            assertEquals("Pricing 1.0\n100\n", ClassLab.runMain(v1First, "App").replace("\r", ""));
        }
        try (URLClassLoader v2First = ClassLab.loader("app", app, v2, v1)) {
            NoSuchMethodError e = assertThrows(NoSuchMethodError.class, () -> ClassLab.runMain(v2First, "App"));
            assertEquals("'long lib.Pricing.price(java.lang.String)'", e.getMessage());
            assertEquals("Pricing 2.0\n", printedBefore(e).replace("\r", ""));
            Class<?> winner = v2First.loadClass("lib.Pricing");
            assertTrue(winner.getProtectionDomain().getCodeSource().getLocation().getPath().endsWith("pricing-2.0.jar"));
        }
    }

    @Test
    void cause4ClassFileFromANewerJavaIsRefused() throws Exception {
        ClassLab lab = new ClassLab(work);
        Path out = lab.compile("newer", "Hello", "public class Hello {}");
        int newer = ClassLab.runtimeMajorVersion() + 1;
        ClassLab.setMajorVersion(out.resolve("Hello.class"), newer);

        try (URLClassLoader loader = ClassLab.loader("app", out)) {
            UnsupportedClassVersionError e = assertThrows(UnsupportedClassVersionError.class,
                    () -> Class.forName("Hello", false, loader));
            assertTrue(e.getMessage().contains("class file version " + newer + ".0"), e.getMessage());
            assertTrue(e.getMessage().contains("up to " + ClassLab.runtimeMajorVersion() + ".0"), e.getMessage());
        }
    }

    @Test
    void cause5SameNameDifferentLoaderIsADifferentClass() throws Exception {
        ClassLab lab = new ClassLab(work);
        Path v1 = lab.jar(lab.compile("v1", "lib.Pricing", Sources.PRICING_V1), "pricing-1.0.jar");
        Path caster = lab.compile("caster", "Caster", Sources.CASTER, v1);

        try (URLClassLoader a = ClassLab.loader("plugin-a", v1); URLClassLoader b = ClassLab.loader("plugin-b", caster, v1)) {
            Class<?> fromA = a.loadClass("lib.Pricing");
            Class<?> fromB = b.loadClass("lib.Pricing");
            assertEquals(fromA.getName(), fromB.getName());
            assertNotSame(fromA, fromB);

            Object pricingFromA = fromA.getDeclaredConstructor().newInstance();
            var describe = b.loadClass("Caster").getMethod("describe", Object.class);
            var e = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> describe.invoke(null, pricingFromA));
            ClassCastException cce = assertInstanceOf(ClassCastException.class, e.getCause());
            String message = cce.getMessage();
            assertTrue(message.startsWith("class lib.Pricing cannot be cast to class lib.Pricing"), message);
            assertTrue(message.contains("loader 'plugin-a'") && message.contains("loader 'plugin-b'"), message);
        }
    }

    private static String printedBefore(Throwable t) {
        return Arrays.stream(t.getSuppressed())
                .filter(ClassLab.PrintedOutput.class::isInstance)
                .map(Throwable::getMessage)
                .findFirst()
                .orElse("");
    }
}
