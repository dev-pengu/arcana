package io.pengudev.arcana.client.gui.arcanum.page;

import io.pengudev.arcana.client.arcanum.PageElement;
import io.pengudev.arcana.client.arcanum.RecipeDisplay;
import io.pengudev.arcana.client.gui.arcanum.ArcanumGuiText;
import io.pengudev.arcana.client.gui.arcanum.ArcanumTextures;
import io.pengudev.arcana.client.gui.arcanum.page.PageText.Title;
import io.pengudev.arcana.research.arcanum.ArcanumText;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Lays {@link PageElement}s out down book pages and draws them. Text and bullets split between
 * lines at the foot of a page; everything else is kept whole, and a title moves to the next page
 * with whatever follows it.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class PageComposer {

    /** The space between elements, except after a title, which has its own. */
    public static final int GAP = 6;
    public static final int ERROR_COLOR = 0x9A2A2A;
    private static final int BULLET_INDENT = 8;
    private static final int LINE_HEIGHT = 9;
    private static final int RESULT_U = 1;
    private static final int RESULT_V = 167;
    private static final int RESULT_WIDTH = 58;
    private static final int RESULT_HEIGHT = 20;
    private static final int RESULT_ITEM_X = 21;
    private static final int RESULT_ITEM_Y = 2;
    private static final int SLOT_SIZE = 16;

    /** Something drawn at a fixed height. */
    private interface Block {

        int height();

        void render(GuiGraphics graphics, Font font, int x, int y, int mouseX, int mouseY, float partialTick);

        default void renderTooltip(GuiGraphics graphics, Font font, int x, int y, int mouseX, int mouseY) {}
    }

    /** One line of body text: the start of a bullet point, or not. */
    private record Line(FormattedCharSequence text, boolean bullet, int indent) {}

    /** An element, measured: lines that can split, a whole block, a break or some space. */
    private sealed interface Piece {}

    private record Lines(List<Line> lines) implements Piece {}

    private record Whole(Block block, boolean title) implements Piece {}

    private record Break() implements Piece {}

    private record Space(int height) implements Piece {}

    private record Placed(Block block, int y) {}

    /** Returns the recipe with an id, from the client level, or null if there is none. */
    public static @Nullable Recipe<?> findRecipe(@Nullable ResourceLocation id) {
        Minecraft minecraft = Minecraft.getInstance();
        if (id == null || minecraft.level == null) {
            return null;
        }
        return minecraft.level.getRecipeManager().byKey(id).orElse(null);
    }

    /** Lays elements out over as many book pages as they need: at least one. */
    public static List<BookPage> compose(List<PageElement> elements, Font font) {
        List<Piece> pieces = new ArrayList<>();
        for (PageElement element : elements) {
            pieces.add(measure(element, font));
        }

        List<List<Placed>> pages = new ArrayList<>();
        List<Placed> page = new ArrayList<>();
        int y = 0;
        boolean gapNext = false;
        for (int i = 0; i < pieces.size(); i++) {
            Piece piece = pieces.get(i);
            if (piece instanceof Break) {
                if (!page.isEmpty()) {
                    pages.add(page);
                    page = new ArrayList<>();
                    y = 0;
                    gapNext = false;
                }
            } else if (piece instanceof Space space) {
                if (!page.isEmpty()) {
                    y += space.height();
                    gapNext = false;
                }
            } else if (piece instanceof Lines lines) {
                int start = 0;
                while (start < lines.lines().size()) {
                    int gap = gapNext ? GAP : 0;
                    int fit = linesThatFit(BookPage.HEIGHT - y - gap);
                    if (fit <= 0 && !page.isEmpty()) {
                        pages.add(page);
                        page = new ArrayList<>();
                        y = 0;
                        gap = 0;
                        fit = linesThatFit(BookPage.HEIGHT);
                    }
                    int end = Math.min(lines.lines().size(), start + Math.max(fit, 1));
                    TextBlock block = new TextBlock(List.copyOf(lines.lines().subList(start, end)));
                    page.add(new Placed(block, y + gap));
                    y += gap + block.height();
                    gapNext = true;
                    start = end;
                }
            } else if (piece instanceof Whole whole) {
                int gap = gapNext ? GAP : 0;
                int needed = whole.block().height() + (whole.title() ? firstHeight(pieces, i + 1) : 0);
                if (!page.isEmpty() && y + gap + needed > BookPage.HEIGHT) {
                    pages.add(page);
                    page = new ArrayList<>();
                    y = 0;
                    gap = 0;
                }
                page.add(new Placed(whole.block(), y + gap));
                y += gap + whole.block().height();
                gapNext = !whole.title();
            }
        }
        if (!page.isEmpty() || pages.isEmpty()) {
            pages.add(page);
        }

        List<BookPage> book = new ArrayList<>();
        for (List<Placed> placed : pages) {
            book.add(new ComposedPage(font, List.copyOf(placed)));
        }
        return book;
    }

    private static int firstHeight(List<Piece> pieces, int index) {
        if (index >= pieces.size()) {
            return 0;
        }
        Piece next = pieces.get(index);
        if (next instanceof Lines lines) {
            return lines.lines().isEmpty() ? 0 : textHeight(1);
        }
        return next instanceof Whole whole ? whole.block().height() : 0;
    }

    private static int linesThatFit(int height) {
        return PageText.linesThatFit(height);
    }

    private static int textHeight(int lines) {
        return (int) Math.ceil(lines * PageText.BODY_LINE_HEIGHT);
    }

    private static Piece measure(PageElement element, Font font) {
        if (element instanceof PageElement.Title title) {
            return new Whole(new TitleBlock(Title.of(font, PageText.component(title.text()), title.separator())),
                    true);
        } else if (element instanceof PageElement.Text text) {
            return text(font, text.text());
        } else if (element instanceof PageElement.Bullets bullets) {
            List<Line> lines = new ArrayList<>();
            for (ArcanumText point : bullets.points()) {
                List<FormattedCharSequence> wrapped = PageText.wrapBody(font, PageText.component(point),
                        PageText.BODY_WIDTH - BULLET_INDENT);
                for (int i = 0; i < wrapped.size(); i++) {
                    lines.add(new Line(wrapped.get(i), i == 0, BULLET_INDENT));
                }
            }
            return new Lines(lines);
        } else if (element instanceof PageElement.Image image) {
            return new Whole(new ImageBlock(image), false);
        } else if (element instanceof PageElement.Display display) {
            return new Whole(new DisplayBlock(display.display()), false);
        } else if (element instanceof PageElement.Recipe recipe) {
            return recipe(font, recipe.recipeId());
        } else if (element instanceof PageElement.Spacer spacer) {
            return new Space(Math.max(0, spacer.height()));
        } else if (element instanceof PageElement.PageBreak) {
            return new Break();
        } else if (element instanceof PageElement.Custom custom) {
            return new Whole(new CustomBlock(custom), false);
        }
        throw new IllegalArgumentException("Unknown page element: " + element);
    }

    private static Lines text(Font font, ArcanumText text) {
        List<Line> lines = new ArrayList<>();
        for (FormattedCharSequence line : PageText.wrapBody(font, PageText.component(text), PageText.BODY_WIDTH)) {
            lines.add(new Line(line, false, 0));
        }
        return new Lines(lines);
    }

    private static Piece recipe(Font font, ResourceLocation id) {
        Recipe<?> recipe = findRecipe(id);
        Minecraft minecraft = Minecraft.getInstance();
        if (recipe == null || minecraft.level == null) {
            return text(font, new ArcanumText(ArcanumGuiText.RECIPE_NOT_FOUND.text(id.toString())
                    .withStyle(style -> style.withColor(ERROR_COLOR))));
        }
        RegistryAccess registries = minecraft.level.registryAccess();
        return new Whole(new RecipeBlock(recipe.getResultItem(registries), RecipeDisplays.display(recipe, registries)),
                false);
    }

    private static boolean overSlot(int slotX, int slotY, int mouseX, int mouseY) {
        return mouseX >= slotX && mouseX < slotX + SLOT_SIZE && mouseY >= slotY && mouseY < slotY + SLOT_SIZE;
    }

    /** A book page of placed blocks. */
    private record ComposedPage(Font font, List<Placed> placed) implements BookPage {

        @Override
        public void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY, float partialTick) {
            for (Placed p : placed) {
                p.block().render(graphics, font, x, y + p.y(), mouseX, mouseY, partialTick);
            }
        }

        @Override
        public void renderTooltip(GuiGraphics graphics, Font font, int x, int y, int mouseX, int mouseY) {
            for (Placed p : placed) {
                p.block().renderTooltip(graphics, font, x, y + p.y(), mouseX, mouseY);
            }
        }
    }

    private record TitleBlock(Title title) implements Block {

        @Override
        public int height() {
            return title.height();
        }

        @Override
        public void render(GuiGraphics graphics, Font font, int x, int y, int mouseX, int mouseY,
                           float partialTick) {
            title.render(graphics, font, x, y);
        }
    }

    private record TextBlock(List<Line> lines) implements Block {

        @Override
        public int height() {
            return textHeight(lines.size());
        }

        @Override
        public void render(GuiGraphics graphics, Font font, int x, int y, int mouseX, int mouseY,
                           float partialTick) {
            graphics.pose().pushPose();
            graphics.pose().translate(x, y, 0);
            graphics.pose().scale(PageText.SCALE, PageText.SCALE, 1);
            for (int i = 0; i < lines.size(); i++) {
                Line line = lines.get(i);
                if (line.bullet()) {
                    graphics.drawString(font, "•", 1, i * LINE_HEIGHT, PageText.INK_COLOR, false);
                }
                graphics.drawString(font, line.text(), line.indent(), i * LINE_HEIGHT, PageText.INK_COLOR, false);
            }
            graphics.pose().popPose();
        }
    }

    private record ImageBlock(PageElement.Image image) implements Block {

        @Override
        public int height() {
            return image.drawnHeight();
        }

        @Override
        public void render(GuiGraphics graphics, Font font, int x, int y, int mouseX, int mouseY,
                           float partialTick) {
            graphics.pose().pushPose();
            graphics.pose().translate(x + (BookPage.WIDTH - image.drawnWidth()) / 2.0F, y, 0);
            graphics.pose().scale(image.scale(), image.scale(), 1);
            graphics.blit(image.texture(), 0, 0, image.u(), image.v(), image.width(), image.height(),
                    image.textureWidth(), image.textureHeight());
            graphics.pose().popPose();
        }
    }

    private record DisplayBlock(RecipeDisplay display) implements Block {

        private int left(int x) {
            return x + (BookPage.WIDTH - display.drawnWidth()) / 2;
        }

        @Override
        public int height() {
            return display.drawnHeight();
        }

        @Override
        public void render(GuiGraphics graphics, Font font, int x, int y, int mouseX, int mouseY,
                           float partialTick) {
            RecipeDisplayRenderer.render(display, graphics, font, left(x), y);
        }

        @Override
        public void renderTooltip(GuiGraphics graphics, Font font, int x, int y, int mouseX, int mouseY) {
            ItemStack hovered = RecipeDisplayRenderer.itemAt(display, left(x), y, mouseX, mouseY);
            RecipeDisplay.AspectSlot aspect = RecipeDisplayRenderer.aspectAt(display, left(x), y, mouseX, mouseY);
            if (aspect != null) {
                RecipeDisplayRenderer.renderAspectTooltip(graphics, font, aspect, mouseX, mouseY);
            } else if (!hovered.isEmpty()) {
                graphics.renderTooltip(font, hovered, mouseX, mouseY);
            }
        }
    }

    /** A recipe's result in its frame, with the recipe's display below it. */
    private record RecipeBlock(ItemStack result, RecipeDisplay display) implements Block {

        private int resultX(int x) {
            return x + (BookPage.WIDTH - RESULT_WIDTH) / 2 + RESULT_ITEM_X;
        }

        private int displayX(int x) {
            return x + (BookPage.WIDTH - display.drawnWidth()) / 2;
        }

        @Override
        public int height() {
            return RESULT_HEIGHT + GAP + display.drawnHeight();
        }

        @Override
        public void render(GuiGraphics graphics, Font font, int x, int y, int mouseX, int mouseY,
                           float partialTick) {
            graphics.blit(ArcanumTextures.BACKDROPS, x + (BookPage.WIDTH - RESULT_WIDTH) / 2, y, RESULT_U,
                    RESULT_V, RESULT_WIDTH, RESULT_HEIGHT);
            graphics.renderItem(result, resultX(x), y + RESULT_ITEM_Y);
            graphics.renderItemDecorations(font, result, resultX(x), y + RESULT_ITEM_Y);
            RecipeDisplayRenderer.render(display, graphics, font, displayX(x), y + RESULT_HEIGHT + GAP);
        }

        @Override
        public void renderTooltip(GuiGraphics graphics, Font font, int x, int y, int mouseX, int mouseY) {
            ItemStack hovered = RecipeDisplayRenderer.itemAt(display, displayX(x), y + RESULT_HEIGHT + GAP, mouseX,
                    mouseY);
            if (hovered.isEmpty() && overSlot(resultX(x), y + RESULT_ITEM_Y, mouseX, mouseY)) {
                hovered = result;
            }
            RecipeDisplay.AspectSlot aspect = RecipeDisplayRenderer.aspectAt(display, displayX(x),
                    y + RESULT_HEIGHT + GAP, mouseX, mouseY);
            if (aspect != null) {
                RecipeDisplayRenderer.renderAspectTooltip(graphics, font, aspect, mouseX, mouseY);
            } else if (!hovered.isEmpty()) {
                graphics.renderTooltip(font, hovered, mouseX, mouseY);
            }
        }
    }

    private record CustomBlock(PageElement.Custom custom) implements Block {

        @Override
        public int height() {
            return Math.max(0, custom.height());
        }

        @Override
        public void render(GuiGraphics graphics, Font font, int x, int y, int mouseX, int mouseY,
                           float partialTick) {
            custom.renderer().render(graphics, x, y, mouseX, mouseY, partialTick);
        }

        @Override
        public void renderTooltip(GuiGraphics graphics, Font font, int x, int y, int mouseX, int mouseY) {
            custom.renderer().renderTooltip(graphics, x, y, mouseX, mouseY);
        }
    }
}
