package properly.part16;

/**
 * The fix for Trap 5: equality on an immutable business key that exists before the save.
 * The generated id can change; the hash code can't.
 */
public class BusinessKeyOrder {

    Long id;
    private final String ref;

    public BusinessKeyOrder(String ref) {
        this.ref = ref;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof BusinessKeyOrder other && ref.equals(other.ref);
    }

    @Override
    public int hashCode() {
        return ref.hashCode();
    }
}
