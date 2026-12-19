package io.pengudev.arcana.client.gui.arcanum;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.research.arcanum.ResearchEntry;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * The frame drawn behind an entry in a research tab, from {@link #TEXTURE}: a shape and a colour,
 * which together say how its knowledge is unlocked. See {@link #of(ResearchEntry)}.
 *
 * @param shape  how the knowledge is unlocked
 * @param colour whether it is automatic, waits for a trigger, or neither
 */
public record EntryFrame(Shape shape, Colour colour) {

    public static final ResourceLocation TEXTURE = Constants.resource("textures/gui/research/research_bases.png");
    private static final int TEXTURE_SIZE = 256;

    public enum Shape {

        MILESTONE(0, 0, 26, 26),
        AUTOMATIC(28, 2, 22, 22),
        RESEARCH_NOTE(54, 2, 22, 22),
        BOUGHT_RESEARCH(81, 2, 20, 22);

        private final int u;
        private final int v;
        private final int width;
        private final int height;

        Shape(int u, int v, int width, int height) {
            this.u = u;
            this.v = v;
            this.width = width;
            this.height = height;
        }
    }

    public enum Colour {

        REQUIRES_RESEARCH(0),
        REQUIRES_TRIGGER(26),
        AUTOMATIC(52);

        private final int offset;

        Colour(int offset) {
            this.offset = offset;
        }
    }

    public static EntryFrame of(ResearchEntry entry) {
        Knowledge knowledge = entry.knowledge();
        if (knowledge == null) {
            return new EntryFrame(Shape.AUTOMATIC, Colour.AUTOMATIC);
        }
        Shape shape = knowledge.milestone() ? Shape.MILESTONE : switch (knowledge.unlockMethod()) {
            case AUTOMATIC -> Shape.AUTOMATIC;
            case RESEARCH -> Shape.RESEARCH_NOTE;
            case PURCHASE -> Shape.BOUGHT_RESEARCH;
        };
        Colour colour = knowledge.triggered() ? Colour.REQUIRES_TRIGGER :
                knowledge.unlockMethod() == Knowledge.UnlockMethod.AUTOMATIC ? Colour.AUTOMATIC :
                        Colour.REQUIRES_RESEARCH;
        return new EntryFrame(shape, colour);
    }

    public void draw(GuiGraphics graphics, int centreX, int centreY) {
        graphics.blit(TEXTURE, centreX - shape.width / 2, centreY - shape.height / 2, shape.u,
                shape.v + colour.offset, shape.width, shape.height, TEXTURE_SIZE, TEXTURE_SIZE);
    }
}
