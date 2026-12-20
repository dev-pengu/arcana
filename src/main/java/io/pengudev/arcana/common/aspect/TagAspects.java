package io.pengudev.arcana.common.aspect;

import io.pengudev.arcana.aspect.AspectList;

import org.jetbrains.annotations.Nullable;

/**
 * Combines the tag entries that match one thing, by {@linkplain AspectEntry#priority() priority}:
 * only the highest-priority entries count, and entries tied at that priority are added together.
 *
 * @param <T> the kind of tag, e.g. {@code TagKey<Item>}
 */
public final class TagAspects<T> {

    private int priority = Integer.MIN_VALUE;
    private AspectList aspects = AspectList.EMPTY;
    private @Nullable T tag;
    private int count;

    /** Adds one matching tag entry. */
    public void accept(T tag, AspectEntry entry) {
        if (entry.priority() > priority) {
            priority = entry.priority();
            aspects = entry.aspects();
            this.tag = tag;
            count = 1;
        } else if (entry.priority() == priority) {
            aspects = aspects.add(entry.aspects());
            count++;
        }
    }

    /** Whether any entry matched. */
    public boolean matched() {
        return count > 0;
    }

    /** The combined value. */
    public AspectList aspects() {
        return aspects;
    }

    /** The tag the value came from, or {@code null} if no tag matched or several were added together. */
    public @Nullable T tag() {
        return count == 1 ? tag : null;
    }
}
