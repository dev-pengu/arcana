package io.pengudev.arcana.client.gui.arcanum.page;

import io.pengudev.arcana.client.gui.arcanum.ArcanumTextures;
import io.pengudev.arcana.research.arcanum.ArcanumText;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Laying out and drawing text on arcanum pages. Titles are full size; body text is drawn smaller,
 * at {@link #SCALE}, so more fits on a page.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class PageText {

    public static final float SCALE = 0.8F;
    public static final int INK_COLOR = 0x3A2A1C;
    public static final int BODY_WIDTH = (int) (BookPage.WIDTH / SCALE);
    public static final float BODY_LINE_HEIGHT = 9 * SCALE;
    private static final int TITLE_LINE_HEIGHT = 10;
    private static final int SEPARATOR_WIDTH = 86;
    private static final int SEPARATOR_HEIGHT = 3;
    private static final int TITLE_BOTTOM_PADDING = 4;

    public static Component component(ArcanumText text) {
        return text.component() != null ? text.component() : Component.literal(text.string());
    }

    public static List<FormattedCharSequence> wrapBody(Font font, Component text, int width) {
        return font.split(text, width);
    }

    public static int linesThatFit(int height) {
        return Math.max(0, (int) (height / BODY_LINE_HEIGHT));
    }

    public record Title(List<FormattedCharSequence> lines, boolean separator) {

        public static Title of(Font font, Component title, boolean separator) {
            return new Title(font.split(title, BookPage.WIDTH), separator);
        }

        public int height() {
            return lines.size() * TITLE_LINE_HEIGHT + (separator ? SEPARATOR_HEIGHT + 2 : 0) + TITLE_BOTTOM_PADDING;
        }

        public int render(GuiGraphics graphics, Font font, int x, int y) {
            int lineY = y;
            for (FormattedCharSequence line : lines) {
                graphics.drawString(font, line, x + (BookPage.WIDTH - font.width(line)) / 2, lineY,
                        INK_COLOR, false);
                lineY += TITLE_LINE_HEIGHT;
            }
            if (separator) {
                graphics.blit(ArcanumTextures.BOOK, x + (BookPage.WIDTH - SEPARATOR_WIDTH) / 2, lineY, 29, 184,
                        SEPARATOR_WIDTH, SEPARATOR_HEIGHT);
            }
            return height();
        }
    }
}
