package io.pengudev.arcana.research.arcanum;

import org.jetbrains.annotations.Nullable;

/** A page of text, with an optional title. Its type is {@code arcana:text}. */
public interface TextEntryPage extends EntryPage {

    /** Returns the title shown at the top of the page, or {@code null} if it has none. */
    @Nullable
    ArcanumText title();

    /** Returns whether the {@linkplain #title() title} is read as markdown rather than plain text. */
    boolean titleIsMarkdown();

    /** Returns whether a separator line is drawn under the title. Has no effect without a title. */
    boolean showTitleSeparator();

    /** Returns the page's body text. */
    ArcanumText text();
}
