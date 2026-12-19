package io.pengudev.arcana.research.arcanum;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A page summing up an entry as a bulleted list, with an optional title. Its type is
 * {@code arcana:summary}. The arcanum's gold bookmark jumps to an entry's first summary page.
 */
public interface SummaryEntryPage extends EntryPage {

    /** Returns the title shown above the list, or {@code null} if it has none. */
    @Nullable
    ArcanumText title();

    /** Returns the bullet points, in order. */
    List<ArcanumText> points();
}
