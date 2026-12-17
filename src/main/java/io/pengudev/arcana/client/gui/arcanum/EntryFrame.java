package io.pengudev.arcana.client.gui.arcanum;

import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.research.arcanum.ResearchEntry;

import net.minecraft.client.gui.GuiGraphics;

/**
 * The frames drawn behind entries in a research tab, from the bottom of
 * {@link ArcanumTextures#MENU}. Which one an entry gets says how its knowledge is unlocked, see
 * {@link #of(ResearchEntry)}.
 */
public enum EntryFrame {

    SQUARE(2, 232, 22, 22),
    SPIKED(26, 230, 26, 26),
    CIRCLE(54, 232, 22, 22),
    BEIGE_SQUARE(80, 232, 22, 22),
    HEX(107, 232, 20, 22),
    BEIGE_HEX(133, 232, 20, 22),
    BEIGE_CIRCLE(212, 232, 22, 22);

    private final int u;
    private final int v;
    private final int width;
    private final int height;

    EntryFrame(int u, int v, int width, int height) {
        this.u = u;
        this.v = v;
        this.width = width;
        this.height = height;
    }

    /**
     * The frame for an entry:
     * <ul>
     * <li>spiked for a milestone
     * <li>circle for knowledge unlocked automatically, or an entry needing no knowledge
     * <li>square for standard research, hexagon for knowledge bought with research points
     * <li>beige when an in-world trigger is needed first; a beige circle unlocks as soon as the
     * trigger is met
     * </ul>
     */
    public static EntryFrame of(ResearchEntry entry) {
        Knowledge knowledge = entry.knowledge();
        if (knowledge == null) {
            return CIRCLE;
        }
        if (knowledge.milestone()) {
            return SPIKED;
        }
        return switch (knowledge.unlockMethod()) {
            case AUTOMATIC -> knowledge.triggered() ? BEIGE_CIRCLE : CIRCLE;
            case RESEARCH -> knowledge.triggered() ? BEIGE_SQUARE : SQUARE;
            case PURCHASE -> knowledge.triggered() ? BEIGE_HEX : HEX;
        };
    }

    /** Draws the frame centred on a point. */
    public void draw(GuiGraphics graphics, int centreX, int centreY) {
        graphics.blit(ArcanumTextures.MENU, centreX - width / 2, centreY - height / 2, u, v, width, height);
    }
}
