package properly.part10;

import java.util.regex.Pattern;

/**
 * A realistic CPU hog for practising Part 10's four steps: a thread named "report-builder"
 * validating input with a regex that backtracks catastrophically on a string that almost
 * matches. Everything else in the JVM is idle.
 *
 * <pre>
 * java -cp part-10-high-cpu/target/classes properly.part10.RunawayRegex &
 * bash part-10-high-cpu/scripts/find-hot-thread.sh $!
 * </pre>
 */
public final class RunawayRegex {

    /** (a+)+$ against "aaaa...ab" tries every way to split the a's before failing. */
    static final Pattern NESTED = Pattern.compile("(a+)+$");

    static boolean validate(String input) {
        return NESTED.matcher(input).matches();
    }

    /** Starts the hog thread and returns it. */
    public static Thread start() {
        Thread t = new Thread(() -> {
            String almost = "a".repeat(28) + "b";
            while (!Thread.currentThread().isInterrupted()) validate(almost);
        }, "report-builder");
        t.setDaemon(true);
        t.start();
        return t;
    }

    public static void main(String[] args) throws InterruptedException {
        start();
        System.out.println("pid " + ProcessHandle.current().pid() + ": report-builder is burning a CPU. Ctrl+C to stop.");
        Thread.sleep(Long.MAX_VALUE);
    }

    private RunawayRegex() {
    }
}
