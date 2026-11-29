package so.alaz.refiller.core;

import java.util.List;

/** Planned slot writes and the number of items they move. */
public record Plan(List<SlotChange> changes, int moved) {
    public static final Plan EMPTY = new Plan(List.of(), 0);

    public Plan {
        changes = List.copyOf(changes);
    }

    public boolean isEmpty() {
        return changes.isEmpty();
    }
}
