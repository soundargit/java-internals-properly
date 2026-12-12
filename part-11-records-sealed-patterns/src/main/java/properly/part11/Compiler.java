package properly.part11;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.tools.ToolProvider;

/**
 * Compiles small Java sources at run time and returns javac's verdict, so the module can show
 * what the compiler accepts and rejects: exhaustiveness, dominance, and the runtime
 * MatchException for separately compiled code.
 */
public final class Compiler {

    /** javac's exit status and messages. */
    public record Result(boolean ok, String messages, Path classes) {
    }

    /** Compiles every source (file name to content) into {@code out}, with {@code classpath} folders. */
    public static Result compile(Path work, String out, Map<String, String> sources, Path... classpath) {
        try {
            Path src = Files.createDirectories(work.resolve("src-" + out));
            Path classes = Files.createDirectories(work.resolve(out));
            List<String> args = new ArrayList<>(List.of("-d", classes.toString(), "-proc:none", "-Xlint:none"));
            if (classpath.length > 0) {
                StringBuilder cp = new StringBuilder();
                for (Path p : classpath) cp.append(cp.isEmpty() ? "" : java.io.File.pathSeparator).append(p);
                args.add("-cp");
                args.add(cp.toString());
            }
            for (var e : sources.entrySet()) {
                Path file = src.resolve(e.getKey());
                Files.createDirectories(file.getParent());
                Files.writeString(file, e.getValue());
                args.add(file.toString());
            }
            ByteArrayOutputStream messages = new ByteArrayOutputStream();
            int status = ToolProvider.getSystemJavaCompiler().run(null, messages, messages, args.toArray(String[]::new));
            return new Result(status == 0, messages.toString(StandardCharsets.UTF_8), classes);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Compiler() {
    }
}
