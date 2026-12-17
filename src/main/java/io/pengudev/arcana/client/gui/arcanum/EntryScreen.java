package io.pengudev.arcana.client.gui.arcanum;

import io.pengudev.arcana.client.gui.arcanum.page.BookPage;
import io.pengudev.arcana.client.gui.arcanum.page.PageLayouts;
import io.pengudev.arcana.research.arcanum.EntryPage;
import io.pengudev.arcana.research.arcanum.RecipeEntryPage;
import io.pengudev.arcana.research.arcanum.ResearchEntry;
import io.pengudev.arcana.research.arcanum.SummaryEntryPage;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * An entry open in the arcanum: two pages at a time, turned with the arrows in the pages' bottom
 * corners, the mouse wheel or the arrow keys. The back arrow at the foot of the left page, a
 * right-click or backspace goes back to the research tabs.
 *
 * <p>
 * Bookmarks stick out of the book's edge for the entry's first summary page (the gold one, at the
 * top) and its first recipe page (just below it). A bookmark sits on the side its page is on: the left for pages
 * already passed, the right for pages to come, and tucked in a little on the side of the page when
 * it is open. Clicking one turns to its page.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EntryScreen extends Screen implements ArcanumView {

    private static final int BOOK_WIDTH = 256;
    private static final int BOOK_HEIGHT = 181;
    private static final int BOOK_RAISE = 5;
    private static final int PAGE_X = 17;
    private static final int PAGE_Y = 10;
    private static final int RIGHT_PAGE_OFFSET = 119;
    private static final int COVER_LEFT = 4;
    private static final int COVER_RIGHT = 252;
    private static final int ARROW_WIDTH = 12;
    private static final int ARROW_HEIGHT = 6;
    private static final int BACK_WIDTH = 15;
    private static final int BACK_HEIGHT = 8;
    private static final int BOOKMARK_WIDTH = 32;
    private static final int BOOKMARK_HEIGHT = 18;
    private static final int BOOKMARK_OUT = 22;
    private static final int BOOKMARK_OUT_OPEN = 17;
    private static final int BOOKMARK_OUT_HOVER_DELTA = 3;
    private static final int SUMMARY_BOOKMARK_Y = 24;
    private static final int RECIPE_BOOKMARK_Y = SUMMARY_BOOKMARK_Y + BOOKMARK_HEIGHT + 4;
    private static final int BUTTON_ROW_Y = PAGE_Y + BookPage.HEIGHT + 5;
    private static final int BUTTON_GAP = 6;

    private static final Map<ResourceLocation, Integer> LAST_SPREAD = new HashMap<>();

    private final ResearchEntry entry;
    private final List<BookPage> pages = new ArrayList<>();
    private final List<Bookmark> bookmarks = new ArrayList<>();
    private int spread;

    /**
     * A bookmark to a book page.
     *
     * @param page    the index of the book page it opens to
     * @param summary whether it is the summary's gold bookmark, rather than the recipe's
     */
    private record Bookmark(int page, boolean summary) {}

    public EntryScreen(ResearchEntry entry) {
        super(entry.researchName());
        this.entry = entry;
    }

    @Override
    protected void init() {
        pages.clear();
        bookmarks.clear();
        Bookmark recipe = null;
        Bookmark summary = null;
        for (EntryPage page : entry.pages()) {
            int first = pages.size();
            pages.addAll(PageLayouts.layout(page, font));
            if (recipe == null && page instanceof RecipeEntryPage) {
                recipe = new Bookmark(first, false);
            }
            if (summary == null && page instanceof SummaryEntryPage) {
                summary = new Bookmark(first, true);
            }
        }
        if (recipe != null) {
            bookmarks.add(recipe);
        }
        if (summary != null) {
            bookmarks.add(summary);
        }
        spread = Mth.clamp(LAST_SPREAD.getOrDefault(entry.id(), 0), 0, lastSpread());
    }

    @Override
    public void removed() {
        LAST_SPREAD.put(entry.id(), spread);
    }

    // ---- Layout ----

    private int bookX() {
        return (width - BOOK_WIDTH) / 2;
    }

    private int bookY() {
        return (height - BOOK_HEIGHT) / 2 - BOOK_RAISE;
    }

    private int arrowY() {
        return bookY() + BUTTON_ROW_Y + (BACK_HEIGHT - ARROW_HEIGHT) / 2;
    }

    private int previousArrowX() {
        return backX() + BACK_WIDTH + BUTTON_GAP;
    }

    private int nextArrowX() {
        return bookX() + PAGE_X + RIGHT_PAGE_OFFSET + BookPage.WIDTH - ARROW_WIDTH;
    }

    private int backX() {
        return bookX() + PAGE_X;
    }

    private int backY() {
        return bookY() + BUTTON_ROW_Y;
    }

    private int lastSpread() {
        return Math.max(0, (pages.size() - 1) & ~1);
    }

    private boolean canTurnBack() {
        return spread > 0;
    }

    private boolean canTurnOn() {
        return spread < lastSpread();
    }

    private static boolean within(double x, double y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }

    private static int spreadOf(int page) {
        return page & ~1;
    }

    private boolean bookmarkOnRight(Bookmark bookmark) {
        int target = spreadOf(bookmark.page());
        return target == spread ? bookmark.page() % 2 == 1 : target > spread;
    }

    private int bookmarkX(Bookmark bookmark, int out) {
        return bookmarkOnRight(bookmark) ? bookX() + COVER_RIGHT + out - BOOKMARK_WIDTH : bookX() + COVER_LEFT - out;
    }

    private int bookmarkY(Bookmark bookmark) {
        return bookY() + (bookmark.summary() ? SUMMARY_BOOKMARK_Y : RECIPE_BOOKMARK_Y);
    }

    private int restingOut(Bookmark bookmark) {
        return spreadOf(bookmark.page()) == spread ? BOOKMARK_OUT_OPEN : BOOKMARK_OUT;
    }

    private @Nullable Bookmark bookmarkAt(double x, double y) {
        for (Bookmark bookmark : bookmarks) {
            int out = restingOut(bookmark);
            int left = bookmarkOnRight(bookmark) ? bookX() + COVER_RIGHT : bookX() + COVER_LEFT - out;
            if (within(x, y, left, bookmarkY(bookmark), out, BOOKMARK_HEIGHT)) {
                return bookmark;
            }
        }
        return null;
    }

    // ---- Drawing ----

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        Bookmark hovered = bookmarkAt(mouseX, mouseY);
        for (Bookmark bookmark : bookmarks) {
            renderBookmark(graphics, bookmark, bookmark.equals(hovered));
        }
        graphics.blit(ArcanumTextures.BOOK, bookX(), bookY(), 0, 0, BOOK_WIDTH, BOOK_HEIGHT);
        renderPage(graphics, spread, bookX() + PAGE_X, mouseX, mouseY, partialTick);
        renderPage(graphics, spread + 1, bookX() + PAGE_X + RIGHT_PAGE_OFFSET, mouseX, mouseY, partialTick);
        if (canTurnBack()) {
            renderButton(graphics, previousArrowX(), arrowY(), 0, 185, ARROW_WIDTH, ARROW_HEIGHT, mouseX, mouseY);
        }
        if (canTurnOn()) {
            renderButton(graphics, nextArrowX(), arrowY(), ARROW_WIDTH, 185, ARROW_WIDTH, ARROW_HEIGHT, mouseX,
                    mouseY);
        }
        renderButton(graphics, backX(), backY(), 41, 204, BACK_WIDTH, BACK_HEIGHT, mouseX, mouseY);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (hovered != null) {
            graphics.renderTooltip(font, (hovered.summary() ? ArcanumGuiText.BOOKMARK_SUMMARY :
                    ArcanumGuiText.BOOKMARK_RECIPE).text(), mouseX, mouseY);
        } else if (within(mouseX, mouseY, backX(), backY(), BACK_WIDTH, BACK_HEIGHT)) {
            graphics.renderTooltip(font, ArcanumGuiText.BACK_TO_TABS.text(), mouseX, mouseY);
        } else {
            renderPageTooltip(graphics, spread, bookX() + PAGE_X, mouseX, mouseY);
            renderPageTooltip(graphics, spread + 1, bookX() + PAGE_X + RIGHT_PAGE_OFFSET, mouseX, mouseY);
        }
    }

    private void renderPageTooltip(GuiGraphics graphics, int index, int x, int mouseX, int mouseY) {
        if (index < pages.size()) {
            pages.get(index).renderTooltip(graphics, font, x, bookY() + PAGE_Y, mouseX, mouseY);
        }
    }

    private void renderPage(GuiGraphics graphics, int index, int x, int mouseX, int mouseY, float partialTick) {
        if (index < pages.size()) {
            pages.get(index).render(graphics, x, bookY() + PAGE_Y, mouseX, mouseY, partialTick);
        }
    }

    private void renderButton(GuiGraphics graphics, int x, int y, int u, int v, int width, int height, int mouseX,
                              int mouseY) {
        float shade = within(mouseX, mouseY, x, y, width, height) ? 1.0F : 0.6F;
        graphics.setColor(shade, shade, shade, 1.0F);
        graphics.blit(ArcanumTextures.BOOK, x, y, u, v, width, height);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void renderBookmark(GuiGraphics graphics, Bookmark bookmark, boolean hovered) {
        int out = restingOut(bookmark) + (hovered ? BOOKMARK_OUT_HOVER_DELTA : 0);
        boolean right = bookmarkOnRight(bookmark);
        graphics.blit(ArcanumTextures.BOOK, bookmarkX(bookmark, out), bookmarkY(bookmark), right ? 16 : 64,
                bookmark.summary() ? 238 : 218, BOOKMARK_WIDTH, BOOKMARK_HEIGHT);
    }

    // ---- Input ----

    private void turnTo(int newSpread) {
        int target = Mth.clamp(spreadOf(newSpread), 0, lastSpread());
        if (target != spread) {
            spread = target;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        }
    }

    private void backToTabs() {
        minecraft.setScreen(new ArcanumScreen());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            backToTabs();
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (within(mouseX, mouseY, backX(), backY(), BACK_WIDTH, BACK_HEIGHT)) {
                backToTabs();
                return true;
            }
            if (canTurnBack() && within(mouseX, mouseY, previousArrowX(), arrowY(), ARROW_WIDTH, ARROW_HEIGHT)) {
                turnTo(spread - 2);
                return true;
            }
            if (canTurnOn() && within(mouseX, mouseY, nextArrowX(), arrowY(), ARROW_WIDTH, ARROW_HEIGHT)) {
                turnTo(spread + 2);
                return true;
            }
            Bookmark bookmark = bookmarkAt(mouseX, mouseY);
            if (bookmark != null) {
                turnTo(bookmark.page());
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (delta != 0) {
            turnTo(spread + (delta > 0 ? -2 : 2));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        switch (keyCode) {
            case GLFW.GLFW_KEY_LEFT -> {
                turnTo(spread - 2);
                return true;
            }
            case GLFW.GLFW_KEY_RIGHT -> {
                turnTo(spread + 2);
                return true;
            }
            case GLFW.GLFW_KEY_BACKSPACE -> {
                backToTabs();
                return true;
            }
            default -> {}
        }
        if (minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public Component getNarrationMessage() {
        return entry.researchName();
    }
}
