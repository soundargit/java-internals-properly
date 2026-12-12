package properly.part18;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.stream.Stream;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

/**
 * A small lab for Part 18: compile source strings into folders and jars, then load them
 * through class loaders you control. Every cause in the article is rebuilt from these
 * pieces, inside one JVM, with no files left behind except under the given work folder.
 */
public final class ClassLab {

    private final Path work;

    public ClassLab(Path work) {
        this.work = work;
    }

    public static ClassLab inTempFolder() {
        try {
            return new ClassLab(Files.createTempDirectory("part18-"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Path work() {
        return work;
    }

    /**
     * Compiles one source file into {@code work/outDir}.
     *
     * @param outDir    folder name under the work folder
     * @param className fully qualified name, used for the file path
     * @param source    the Java source
     * @param classpath folders or jars the source compiles against
     */
    public Path compile(String outDir, String className, String source, Path... classpath) {
        try {
            Path srcRoot = work.resolve("src-" + outDir);
            Path file = srcRoot.resolve(className.replace('.', '/') + ".java");
            Files.createDirectories(file.getParent());
            Files.writeString(file, source);
            Path out = work.resolve(outDir);
            Files.createDirectories(out);

            List<String> args = new ArrayList<>(List.of("-d", out.toString(), "-proc:none"));
            if (classpath.length > 0) {
                args.add("-cp");
                args.add(String.join(java.io.File.pathSeparator, Stream.of(classpath).map(Path::toString).toList()));
            }
            args.add(file.toString());

            JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
            if (javac == null) throw new IllegalStateException("needs a JDK, not a JRE");
            ByteArrayOutputStream errors = new ByteArrayOutputStream();
            int status = javac.run(null, null, errors, args.toArray(String[]::new));
            if (status != 0) throw new IllegalStateException("compile failed:\n" + errors);
            return out;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Packs a folder of classes into {@code work/jarName}. */
    public Path jar(Path classesDir, String jarName) {
        Path jar = work.resolve(jarName);
        try (OutputStream file = Files.newOutputStream(jar);
             JarOutputStream out = new JarOutputStream(file);
             Stream<Path> paths = Files.walk(classesDir)) {
            for (Path p : paths.filter(Files::isRegularFile).toList()) {
                out.putNextEntry(new JarEntry(classesDir.relativize(p).toString().replace('\\', '/')));
                out.write(Files.readAllBytes(p));
                out.closeEntry();
            }
            return jar;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * A named class loader over the given folders and jars, searched in order. Its parent is
     * the platform loader, so it sees the JDK but not this project's classpath.
     */
    public static URLClassLoader loader(String name, Path... entries) {
        URL[] urls = Stream.of(entries).map(ClassLab::url).toArray(URL[]::new);
        return new URLClassLoader(name, urls, ClassLoader.getPlatformClassLoader());
    }

    /**
     * Runs {@code main} of the named class and returns what it printed. If main throws, the
     * output so far is attached to the exception as a suppressed {@link PrintedOutput}.
     */
    public static String runMain(ClassLoader loader, String className) throws Throwable {
        Method main = Class.forName(className, true, loader).getMethod("main", String[].class);
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream original = System.out;
        System.setOut(new PrintStream(buffer, true));
        try {
            main.invoke(null, (Object) new String[0]);
            return buffer.toString();
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            cause.addSuppressed(new PrintedOutput(buffer.toString()));
            throw cause;
        } finally {
            System.setOut(original);
        }
    }

    /** Carries what a failed main printed before it threw. */
    public static final class PrintedOutput extends Exception {
        private static final long serialVersionUID = 1L;

        public PrintedOutput(String output) {
            super(output, null, false, false);
        }
    }

    /** Rewrites a class file's major version, as if a newer javac had produced it. */
    public static void setMajorVersion(Path classFile, int major) {
        try {
            byte[] bytes = Files.readAllBytes(classFile);
            bytes[6] = (byte) (major >> 8);
            bytes[7] = (byte) major;
            Files.write(classFile, bytes);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The class file major version this JVM writes and reads: 65 for Java 21, 69 for Java 25. */
    public static int runtimeMajorVersion() {
        return Runtime.version().feature() + 44;
    }

    private static URL url(Path p) {
        try {
            return p.toUri().toURL();
        } catch (MalformedURLException e) {
            throw new IllegalArgumentException(e);
        }
    }
}
