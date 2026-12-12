package properly.part20.jcstress;

import static org.openjdk.jcstress.annotations.Expect.ACCEPTABLE;
import static org.openjdk.jcstress.annotations.Expect.ACCEPTABLE_INTERESTING;
import static org.openjdk.jcstress.annotations.Expect.FORBIDDEN;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import org.openjdk.jcstress.annotations.Actor;
import org.openjdk.jcstress.annotations.JCStressTest;
import org.openjdk.jcstress.annotations.Outcome;
import org.openjdk.jcstress.annotations.State;
import org.openjdk.jcstress.infra.results.II_Result;

/**
 * Part 20's Dekker test as jcstress litmus tests. jcstress runs each one millions of times
 * across many thread schedules and reports how often each (r1, r2) outcome appeared.
 *
 * <pre>
 * mvn -pl part-20-memory-model -Pjcstress package -DskipTests
 * java -jar part-20-memory-model/target/jcstress.jar -t DekkerStress
 * </pre>
 */
public final class DekkerStress {

    @JCStressTest
    @Outcome(id = {"0, 1", "1, 0", "1, 1"}, expect = ACCEPTABLE, desc = "Some interleaving of the four lines")
    @Outcome(id = "0, 0", expect = ACCEPTABLE_INTERESTING, desc = "Store-load reordering: allowed for plain fields")
    @State
    public static class Plain {
        int x;
        int y;

        @Actor
        public void actor1(II_Result r) {
            x = 1;
            r.r1 = y;
        }

        @Actor
        public void actor2(II_Result r) {
            y = 1;
            r.r2 = x;
        }
    }

    @JCStressTest
    @Outcome(id = {"0, 1", "1, 0", "1, 1"}, expect = ACCEPTABLE, desc = "Some interleaving of the four lines")
    @Outcome(id = "0, 0", expect = ACCEPTABLE_INTERESTING, desc = "Release/acquire doesn't order a store before a later load")
    @State
    public static class ReleaseAcquire {
        int x;
        int y;
        static final VarHandle X;
        static final VarHandle Y;

        static {
            try {
                MethodHandles.Lookup lookup = MethodHandles.lookup();
                X = lookup.findVarHandle(ReleaseAcquire.class, "x", int.class);
                Y = lookup.findVarHandle(ReleaseAcquire.class, "y", int.class);
            } catch (ReflectiveOperationException e) {
                throw new ExceptionInInitializerError(e);
            }
        }

        @Actor
        public void actor1(II_Result r) {
            X.setRelease(this, 1);
            r.r1 = (int) Y.getAcquire(this);
        }

        @Actor
        public void actor2(II_Result r) {
            Y.setRelease(this, 1);
            r.r2 = (int) X.getAcquire(this);
        }
    }

    @JCStressTest
    @Outcome(id = {"0, 1", "1, 0", "1, 1"}, expect = ACCEPTABLE, desc = "Some interleaving of the four lines")
    @Outcome(id = "0, 0", expect = FORBIDDEN, desc = "Volatile accesses are totally ordered")
    @State
    public static class Volatile {
        volatile int x;
        volatile int y;

        @Actor
        public void actor1(II_Result r) {
            x = 1;
            r.r1 = y;
        }

        @Actor
        public void actor2(II_Result r) {
            y = 1;
            r.r2 = x;
        }
    }

    private DekkerStress() {
    }
}
