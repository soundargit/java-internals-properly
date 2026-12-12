package properly.part16;

import java.util.Objects;

/**
 * The broken pattern from Trap 5: equals and hashCode over all fields, which is what
 * Lombok's {@code @Data} generates by default. The generated id is null until the entity is
 * saved, so saving changes the hash code of an object that may already be in a HashSet.
 */
public class AllFieldsOrder {

    Long id;
    final String ref;

    public AllFieldsOrder(String ref) {
        this.ref = ref;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof AllFieldsOrder other && Objects.equals(id, other.id) && Objects.equals(ref, other.ref);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, ref);
    }
}
