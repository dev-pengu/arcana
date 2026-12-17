package io.pengudev.arcana.client.arcanum;

import io.pengudev.arcana.research.arcanum.EntryPage;

import java.util.List;

/**
 * Describes how one type of entry page looks in the arcanum, as a list of {@link PageElement}s. The
 * arcanum lays the elements out and draws them, carrying them on over more pages if they don't fit
 * on one. Layouts are registered with
 * {@link io.pengudev.arcana.client.event.RegisterPageLayoutsEvent}.
 *
 * <p>
 * A page is laid out each time its entry is opened, on the client.
 *
 * @param <T> the class of the pages it lays out
 */
@FunctionalInterface
public interface PageLayout<T extends EntryPage> {

    /** The width of a page's writing area, in pixels. */
    int PAGE_WIDTH = 105;
    /** The height of a page's writing area, in pixels. */
    int PAGE_HEIGHT = 145;

    /**
     * Returns the elements that make up a page, top to bottom.
     *
     * @param page the page
     */
    List<PageElement> layout(T page);
}
