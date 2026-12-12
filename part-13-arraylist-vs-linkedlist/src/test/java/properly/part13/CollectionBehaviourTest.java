package properly.part13;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/**
 * The behaviour Part 13's advice relies on. Timings live in the harness and the JMH
 * benchmarks; these tests only check facts that hold on every machine.
 */
class CollectionBehaviourTest {

    enum Status { OK, CANCELLED }

    record Order(int id, Status status) {
    }

    record Step(String name, boolean needsRetry) {
        static Step retry() {
            return new Step("retry", false);
        }
    }

    @Test
    void removeIfRemovesTheSameElementsAsARemoveLoop() {
        List<Order> orders = IntStream.range(0, 10_000)
                .mapToObj(i -> new Order(i, i % 2 == 0 ? Status.CANCELLED : Status.OK))
                .toList();

        List<Order> withRemoveIf = new ArrayList<>(orders);
        withRemoveIf.removeIf(o -> o.status() == Status.CANCELLED);

        List<Order> withLoop = new ArrayList<>(orders);
        for (int i = withLoop.size() - 1; i >= 0; i--) {
            if (withLoop.get(i).status() == Status.CANCELLED) withLoop.remove(i);
        }

        assertEquals(withLoop, withRemoveIf);
        assertEquals(5_000, withRemoveIf.size());
    }

    @Test
    void listIteratorAddInsertsAtTheCursorAndSkipsTheNewElement() {
        LinkedList<Step> steps = new LinkedList<>(List.of(
                new Step("a", true), new Step("b", false), new Step("c", true)));

        ListIterator<Step> it = steps.listIterator();
        while (it.hasNext()) {
            if (it.next().needsRetry()) it.add(Step.retry());
        }

        // The loop doesn't revisit the steps it adds, so it terminates and each retry
        // lands straight after the step that needed it.
        assertEquals(List.of("a", "retry", "b", "c", "retry"),
                steps.stream().map(Step::name).toList());
    }

    @Test
    void arrayDequeRejectsNull() {
        Deque<String> queue = new ArrayDeque<>();
        assertThrows(NullPointerException.class, () -> queue.offer(null));

        // LinkedList accepts null, so swapping it for ArrayDeque can surface hidden nulls.
        Deque<String> linked = new LinkedList<>();
        linked.offer(null);
        assertEquals(1, linked.size());
    }

    @Test
    void arrayDequeWorksAsAQueueAndAStack() {
        Deque<Integer> queue = new ArrayDeque<>();
        queue.offer(1);
        queue.offer(2);
        assertEquals(1, queue.poll());

        Deque<Integer> stack = new ArrayDeque<>();
        stack.push(1);
        stack.push(2);
        assertEquals(2, stack.pop());
    }

    @Test
    void arrayListHasSequencedMethodsSinceJava21() {
        ArrayList<Integer> list = new ArrayList<>(List.of(1, 2, 3));
        list.addFirst(0);
        assertEquals(0, list.removeFirst());
        assertEquals(3, list.getLast());
    }

    @Test
    void scatteredListHoldsTheSameValuesInOrder() {
        LinkedList<Integer> scattered = ListHarness.scatteredLinkedList(1_000, new java.util.Random(42));
        assertEquals(IntStream.range(0, 1_000).boxed().toList(), scattered);
    }
}
