package properly.part13;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/**
 * Prints the class histogram of a JVM holding a million-element list, the way Part 13 got
 * its byte counts: 24 bytes per {@code LinkedList$Node}, about 5 bytes per element for the
 * {@code ArrayList} backing array, 16 bytes per {@code Integer}.
 *
 * <pre>
 * java -cp part-13-arraylist-vs-linkedlist/target/classes properly.part13.ListSizes array
 * java -cp part-13-arraylist-vs-linkedlist/target/classes properly.part13.ListSizes linked
 * </pre>
 *
 * The histogram is taken in-process (see {@link Jcmd}); from outside, the same command is
 * {@code jcmd <pid> GC.class_histogram}.
 */
public final class ListSizes {

    static List<Integer> keep;

    public static void main(String[] args) {
        String kind = args.length > 0 ? args[0] : "linked";
        List<Integer> list = kind.equals("array") ? new ArrayList<>() : new LinkedList<>();
        for (int i = 0; i < 1_000_000; i++) list.add(i);
        keep = list;

        String histogram = Jcmd.run("gcClassHistogram"); // what jcmd <pid> GC.class_histogram prints
        System.out.println(kind + " list of " + keep.size() + " Integers:");
        histogram.lines()
                .filter(line -> line.contains("num ") || line.contains("LinkedList$Node")
                        || line.contains("java.lang.Integer ") || line.contains("[Ljava.lang.Object;"))
                .limit(6)
                .forEach(System.out::println);
    }

    private ListSizes() {
    }
}
