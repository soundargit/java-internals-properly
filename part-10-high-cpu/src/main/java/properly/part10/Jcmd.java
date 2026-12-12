package properly.part10;

import java.lang.management.ManagementFactory;
import javax.management.JMException;
import javax.management.MBeanServer;
import javax.management.ObjectName;

/**
 * Runs a jcmd diagnostic command against this JVM, in-process, through the
 * {@code com.sun.management:type=DiagnosticCommand} MBean. The output is the same text the
 * {@code jcmd <pid> ...} command line prints, but nothing is attached and no process is
 * started, so it can't hang on the attach mechanism and needs no jcmd on the PATH.
 *
 * <p>Operation names are the command names in camel case: GC.class_histogram is
 * {@code gcClassHistogram}, Thread.print is {@code threadPrint}, VM.native_memory is
 * {@code vmNativeMemory}, System.trim_native_heap is {@code systemTrimNativeHeap}.
 */
public final class Jcmd {

    public static String run(String operation, String... args) {
        try {
            MBeanServer server = ManagementFactory.getPlatformMBeanServer();
            ObjectName name = new ObjectName("com.sun.management:type=DiagnosticCommand");
            return (String) server.invoke(name, operation, new Object[] {args}, new String[] {String[].class.getName()});
        } catch (JMException e) {
            throw new IllegalStateException("diagnostic command " + operation + " failed", e);
        }
    }

    private Jcmd() {
    }
}
