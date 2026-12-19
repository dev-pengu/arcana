package io.pengudev.arcana.client.gui.arcanum;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.corruption.CorruptionText;
import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.network.packet.PurchaseKnowledgePacket;
import io.pengudev.arcana.common.network.packet.WriteResearchNotePacket;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.research.ResearchNotes;
import io.pengudev.arcana.corruption.CorruptionType;
import io.pengudev.arcana.module.KnowledgeAPI;
import io.pengudev.arcana.module.ResearchAPI;
import io.pengudev.arcana.module.ResearchPointsAPI;
import io.pengudev.arcana.research.Knowledge;
import io.pengudev.arcana.research.KnowledgeTrigger;
import io.pengudev.arcana.research.arcanum.ResearchEntry;
import io.pengudev.arcana.research.arcanum.Tab;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.datafixers.util.Either;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * The arcanum's research tabs: a frame filling most of the screen, showing the selected tab's
 * entries on its background, with the unlocked tabs down both sides and further pages of them
 * behind arrows at the bottom corners if they don't all fit.
 *
 * <p>
 * Drag to move around a tab. Entries the player can see but not yet read are dimmed with a
 * padlock, and their tooltip lists the knowledge they need, ticked once unlocked. The tab and how
 * far it was moved are kept for the next time the book is opened.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ArcanumScreen extends Screen implements ArcanumView {

    private static final int GRID = 30;
    private static final int MARGIN_X = 30;
    private static final int MARGIN_Y = 10;
    private static final int MIN_FRAME_SIZE = 140;
    private static final int BORDER_LEFT = 22;
    private static final int BORDER_TOP = 23;
    private static final int BORDER_RIGHT = 22;
    private static final int BORDER_BOTTOM = 21;
    private static final int TAB_WIDTH = 23;
    private static final int TAB_HEIGHT = 24;
    private static final int TAB_SPACING = TAB_HEIGHT;
    private static final int FIRST_TAB_TOP_OFFSET = 30;
    private static final int SELECTED_TAB_INSET = 3;
    private static final int ADDITIONAL_UNSELECTED_TAB_INSET = 8;
    private static final int TAB_BOTTOM_MARGIN = 30;
    private static final int ARROW_WIDTH = 12;
    private static final int ARROW_HEIGHT = 6;
    private static final int FRAME_DEPTH = 250;
    private static final int FRAME_SLICE_SIZE = 140;
    private static final int FRAME_SLICE_CORNER = 69;
    private static final ResourceLocation CORRUPTION_ICON = Constants.resource("textures/research/eldritch.png");
    private static final int CORRUPTION_INSET = 4;
    private static final ResourceLocation FORBIDDEN_CLOUD = Constants
            .resource("textures/gui/research/forbidden_cloud.png");
    private static final int CLOUD_SIZE = 40;
    private static final int CLOUD_FRAMES = 16;
    private static final int CLOUD_FRAME_MILLIS = 150;
    private static final int ENTRY_CLICKABLE_RADIUS = 11;
    private static final double CLICK_DRAG_TOLERANCE = 3;
    private static final float BACKGROUND_PARALLAX = 0.5F;
    private static final int BACKGROUND_SIZE = 512;
    private static final int TOOLTIP_WIDTH = 160;
    private static final int LINE_UNLOCKED = 0xFFD8C08A;
    private static final int LINE_LOCKED = 0xFF5C4B3E;
    private static final float LOCKED_SHADE = 0.55F;
    private static final double RESEARCHABLE_ENTRY_PULSE_HZ = 0.75;
    private static final float RESEARCHABLE_ENTRY_PULSE_GROWTH = 0.08F;

    private static @Nullable ResourceLocation lastTab;
    private static final Map<ResourceLocation, float[]> PANS = new HashMap<>();

    private List<Tab> tabs = List.of();
    private @Nullable Tab tab;
    private int tabPage;
    private List<ResearchEntry> entries = List.of();
    private Set<ResearchEntry> shown = Set.of();
    private Set<ResearchEntry> unlocked = Set.of();
    private Set<ResearchEntry> researchable = Set.of();
    private @Nullable ResearchEntry tooltipEntry;
    private List<Either<FormattedText, TooltipComponent>> tooltipLines = List.of();
    private float panX;
    private float panY;
    private int frameX;
    private int frameY;
    private int frameWidth;
    private int frameHeight;
    private boolean dragging;
    private double dragDistance;

    public ArcanumScreen() {
        super(ArcanaItems.ARCANUM.get().getDescription());
    }

    private static ResearchAPI research() {
        return ArcanaAPI.get().research();
    }

    private static KnowledgeAPI knowledge() {
        return ArcanaAPI.get().knowledge();
    }

    private static ResearchPointsAPI points() {
        return ArcanaAPI.get().researchPoints();
    }

    private Player player() {
        return minecraft.player;
    }

    @Override
    protected void init() {
        frameWidth = Math.max(MIN_FRAME_SIZE, width - 2 * MARGIN_X);
        frameHeight = Math.max(MIN_FRAME_SIZE, height - 2 * MARGIN_Y);
        frameX = (width - frameWidth) / 2;
        frameY = (height - frameHeight) / 2;
        tabs = research().getTabs().stream().filter(t -> research().isTabUnlocked(player(), t)).toList();
        Tab selected = tabs.stream().filter(t -> t.id().equals(lastTab)).findFirst()
                .orElse(tabs.isEmpty() ? null : tabs.get(0));
        showTab(selected);
        tabPage = selected == null ? 0 : tabs.indexOf(selected) / tabsPerPage();
    }

    @Override
    public void tick() {
        // Unlocking knowledge while reading can reveal entries.
        refreshEntries();
    }

    private void showTab(@Nullable Tab selected) {
        rememberPan();
        tab = selected;
        refreshEntries();
        if (tab != null) {
            lastTab = tab.id();
            float[] pan = PANS.get(tab.id());
            if (pan != null) {
                panX = pan[0];
                panY = pan[1];
            } else {
                panX = -(minGridX() + maxGridX()) * GRID / 2.0F;
                panY = -(minGridY() + maxGridY()) * GRID / 2.0F;
            }
            clampPan();
        }
    }

    private void refreshEntries() {
        entries = tab == null ? List.of() : research().getVisibleEntries(player(), tab);
        shown = new HashSet<>(entries);
        unlocked = new HashSet<>();
        researchable = new HashSet<>();
        for (ResearchEntry entry : entries) {
            if (research().isUnlocked(player(), entry)) {
                unlocked.add(entry);
            } else if (ResearchNotes.check(player(), entry.knowledge()).wanted()) {
                researchable.add(entry);
            }
        }
        tooltipEntry = null;
    }

    private void rememberPan() {
        if (tab != null) {
            PANS.put(tab.id(), new float[] { panX, panY });
        }
    }

    @Override
    public void removed() {
        rememberPan();
    }

    // ---- Layout ----

    private int contentLeft() {
        return frameX + BORDER_LEFT;
    }

    private int contentTop() {
        return frameY + BORDER_TOP;
    }

    private int contentRight() {
        return frameX + frameWidth - BORDER_RIGHT;
    }

    private int contentBottom() {
        return frameY + frameHeight - BORDER_BOTTOM;
    }

    private boolean inContent(double x, double y) {
        return x >= contentLeft() && x < contentRight() && y >= contentTop() && y < contentBottom();
    }

    private int entryX(ResearchEntry entry) {
        return (contentLeft() + contentRight()) / 2 + Math.round(panX) + entry.coordinates().x() * GRID;
    }

    private int entryY(ResearchEntry entry) {
        return (contentTop() + contentBottom()) / 2 + Math.round(panY) + entry.coordinates().y() * GRID;
    }

    private int tabsPerSide() {
        return Math.max(1, (frameHeight - FIRST_TAB_TOP_OFFSET - TAB_BOTTOM_MARGIN) / TAB_SPACING);
    }

    private int tabsPerPage() {
        return 2 * tabsPerSide();
    }

    private int tabPages() {
        return Math.max(1, Mth.positiveCeilDiv(tabs.size(), tabsPerPage()));
    }

    private List<Tab> pageTabs() {
        int from = Math.min(tabPage * tabsPerPage(), tabs.size());
        return tabs.subList(from, Math.min(from + tabsPerPage(), tabs.size()));
    }

    private boolean onRight(int slot) {
        return slot >= tabsPerSide();
    }

    private int tabX(int slot, boolean selected) {
        int inset = selected ? 0 : ADDITIONAL_UNSELECTED_TAB_INSET;
        return onRight(slot) ? frameX + frameWidth - SELECTED_TAB_INSET - inset :
                frameX - TAB_WIDTH + SELECTED_TAB_INSET + inset;
    }

    private int tabY(int slot) {
        return frameY + FIRST_TAB_TOP_OFFSET + (slot % tabsPerSide()) * TAB_SPACING;
    }

    private int arrowY() {
        return frameY + frameHeight - (TAB_BOTTOM_MARGIN + ARROW_HEIGHT) / 2;
    }

    private int previousArrowX() {
        return frameX - ARROW_WIDTH - 2;
    }

    private int nextArrowX() {
        return frameX + frameWidth + 2;
    }

    private boolean hasPreviousPage() {
        return tabPage > 0;
    }

    private boolean hasNextPage() {
        return tabPage < tabPages() - 1;
    }

    private static boolean within(double x, double y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }

    private int minGridX() {
        return entries.stream().mapToInt(e -> e.coordinates().x()).min().orElse(0);
    }

    private int maxGridX() {
        return entries.stream().mapToInt(e -> e.coordinates().x()).max().orElse(0);
    }

    private int minGridY() {
        return entries.stream().mapToInt(e -> e.coordinates().y()).min().orElse(0);
    }

    private int maxGridY() {
        return entries.stream().mapToInt(e -> e.coordinates().y()).max().orElse(0);
    }

    private void clampPan() {
        panX = Mth.clamp(panX, -maxGridX() * GRID, -minGridX() * GRID);
        panY = Mth.clamp(panY, -maxGridY() * GRID, -minGridY() * GRID);
    }

    private @Nullable ResearchEntry entryAt(double x, double y) {
        if (!inContent(x, y)) {
            return null;
        }
        for (int i = entries.size() - 1; i >= 0; i--) {
            ResearchEntry entry = entries.get(i);
            if (Math.abs(x - entryX(entry)) <= ENTRY_CLICKABLE_RADIUS &&
                    Math.abs(y - entryY(entry)) <= ENTRY_CLICKABLE_RADIUS) {
                return entry;
            }
        }
        return null;
    }

    private @Nullable Tab tabAt(double x, double y) {
        List<Tab> shownTabs = pageTabs();
        for (int slot = 0; slot < shownTabs.size(); slot++) {
            Tab each = shownTabs.get(slot);
            int left = tabX(slot, each.equals(tab));
            boolean outside = onRight(slot) ? x >= frameX + frameWidth : x < frameX;
            if (outside && within(x, y, left, tabY(slot), TAB_WIDTH, TAB_HEIGHT)) {
                return each;
            }
        }
        return null;
    }

    // ---- Drawing ----

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        renderTabs(graphics);
        if (tab != null) {
            graphics.enableScissor(contentLeft(), contentTop(), contentRight(), contentBottom());
            renderTabBackground(graphics, tab);
            renderLines(graphics);
            renderEntries(graphics);
            graphics.disableScissor();
        }
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, FRAME_DEPTH);
        renderFrame(graphics);
        graphics.pose().popPose();
        renderPageArrows(graphics, mouseX, mouseY);
        renderCorruption(graphics);
        if (tab == null) {
            graphics.drawCenteredString(font, ArcanumGuiText.NOTHING_TO_READ.text(), width / 2, height / 2 - 4,
                    0xFFFFFF);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltips(graphics, mouseX, mouseY);
    }

    private void renderTabs(GuiGraphics graphics) {
        List<Tab> shownTabs = pageTabs();
        for (int slot = 0; slot < shownTabs.size(); slot++) {
            Tab each = shownTabs.get(slot);
            boolean selected = each.equals(tab);
            int x = tabX(slot, selected);
            int y = tabY(slot);
            int u = selected ? 156 : 184;
            int iconY = y + (TAB_HEIGHT - 16) / 2;
            if (onRight(slot)) {
                graphics.pose().pushPose();
                graphics.pose().translate(x + TAB_WIDTH, y, 0);
                graphics.pose().scale(-1, 1, 1);
                RenderSystem.disableCull();
                graphics.blit(ArcanumTextures.MENU, 0, 0, u, 232, TAB_WIDTH, TAB_HEIGHT);
                RenderSystem.enableCull();
                graphics.pose().popPose();
                graphics.renderItem(each.icon(), x + TAB_WIDTH - 4 - 16, iconY);
            } else {
                graphics.blit(ArcanumTextures.MENU, x, y, u, 232, TAB_WIDTH, TAB_HEIGHT);
                graphics.renderItem(each.icon(), x + 4, iconY);
            }
        }
    }

    private void renderPageArrows(GuiGraphics graphics, int mouseX, int mouseY) {
        if (hasPreviousPage()) {
            renderArrow(graphics, previousArrowX(), 0, mouseX, mouseY);
        }
        if (hasNextPage()) {
            renderArrow(graphics, nextArrowX(), ARROW_WIDTH, mouseX, mouseY);
        }
    }

    private void renderArrow(GuiGraphics graphics, int x, int u, int mouseX, int mouseY) {
        float shade = within(mouseX, mouseY, x, arrowY(), ARROW_WIDTH, ARROW_HEIGHT) ? 1.0F : 0.6F;
        graphics.setColor(shade, shade, shade, 1.0F);
        graphics.blit(ArcanumTextures.BOOK, x, arrowY(), u, 185, ARROW_WIDTH, ARROW_HEIGHT);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void renderTabBackground(GuiGraphics graphics, Tab tab) {
        int width = contentRight() - contentLeft();
        int height = contentBottom() - contentTop();
        graphics.blit(tab.background(), contentLeft(), contentTop(), width, height,
                -panX * BACKGROUND_PARALLAX, -panY * BACKGROUND_PARALLAX, width, height, BACKGROUND_SIZE,
                BACKGROUND_SIZE);
    }

    private void renderLines(GuiGraphics graphics) {
        for (ResearchEntry entry : entries) {
            int color = unlocked.contains(entry) ? LINE_UNLOCKED : LINE_LOCKED;
            for (ResearchEntry parent : entry.parents()) {
                if (shown.contains(parent)) {
                    ArcanumLines.drawCurve(graphics, entryX(parent), entryY(parent), entryX(entry), entryY(entry),
                            color);
                }
            }
        }
    }

    private void renderEntries(GuiGraphics graphics) {
        for (ResearchEntry entry : entries) {
            int x = entryX(entry);
            int y = entryY(entry);
            if (x < contentLeft() - GRID || x > contentRight() + GRID || y < contentTop() - GRID ||
                    y > contentBottom() + GRID) {
                continue;
            }
            boolean unlocked = this.unlocked.contains(entry);
            boolean pulsing = researchable.contains(entry);
            Knowledge knowledge = entry.knowledge();
            if (knowledge != null && knowledge.forbidden()) {
                renderCloud(graphics, x, y);
            }
            graphics.pose().pushPose();
            if (pulsing) {
                float wave = (float) (0.5 +
                        0.5 * Math.sin(Util.getMillis() / 1000.0 * Math.PI * 2 * RESEARCHABLE_ENTRY_PULSE_HZ));
                float shade = LOCKED_SHADE + (1.0F - LOCKED_SHADE) * wave;
                float scale = 1.0F + RESEARCHABLE_ENTRY_PULSE_GROWTH * wave;
                graphics.pose().translate(x, y, 0);
                graphics.pose().scale(scale, scale, 1.0F);
                graphics.pose().translate(-x, -y, 0);
                graphics.setColor(shade, shade, shade, 1.0F);
            } else if (!unlocked) {
                graphics.setColor(LOCKED_SHADE, LOCKED_SHADE, LOCKED_SHADE, 1.0F);
            }
            EntryFrame.of(entry).draw(graphics, x, y);
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            graphics.renderItem(entry.icon(), x - 8, y - 8);
            if (!unlocked) {
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.blit(ArcanumTextures.LOCKED_ENTRY, x - 8, y - 8, 0, 0, 16, 16, 16, 16);
                graphics.pose().popPose();
            }
            graphics.pose().popPose();
        }
    }

    private static void renderCloud(GuiGraphics graphics, int centreX, int centreY) {
        int frame = (int) (Util.getMillis() / CLOUD_FRAME_MILLIS % CLOUD_FRAMES);
        RenderSystem.enableBlend();
        graphics.blit(FORBIDDEN_CLOUD, centreX - CLOUD_SIZE / 2, centreY - CLOUD_SIZE / 2, 0, frame * CLOUD_SIZE,
                CLOUD_SIZE, CLOUD_SIZE, CLOUD_SIZE, CLOUD_SIZE * CLOUD_FRAMES);
        RenderSystem.disableBlend();
    }

    private int corruptionX() {
        return contentLeft() + CORRUPTION_INSET;
    }

    private int corruptionY() {
        return contentBottom() - CORRUPTION_INSET - 16;
    }

    /** The player's corruption, in the content's bottom left corner, once they have any. */
    private void renderCorruption(GuiGraphics graphics) {
        int total = ArcanaAPI.get().corruption().total(player());
        if (total <= 0) {
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, FRAME_DEPTH);
        graphics.blit(CORRUPTION_ICON, corruptionX(), corruptionY(), 0, 0, 16, 16, 16, 16);
        graphics.drawString(font, String.valueOf(total), corruptionX() + 18, corruptionY() + 4, 0xC080FF);
        graphics.pose().popPose();
    }

    private List<Component> corruptionTooltip() {
        List<Component> lines = new ArrayList<>();
        lines.add(ArcanumGuiText.CORRUPTION_TOTAL.text(ArcanaAPI.get().corruption().total(player()))
                .withStyle(ChatFormatting.DARK_PURPLE));
        for (CorruptionType type : CorruptionType.values()) {
            lines.add(ArcanumGuiText.CORRUPTION_KIND.text(CorruptionText.name(type),
                    ArcanaAPI.get().corruption().get(player(), type)).withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    /**
     * The frame's border, from the 140 by 140 nine-slice in {@link ArcanumTextures#MENU_RESIZABLE}. Its
     * edges are the same along their length, so they are stretched rather than tiled, and its middle is
     * empty, so it isn't drawn: 8 blits, where {@code blitNineSliced} tiles the 2 pixel middle and
     * edges in thousands, which cost about 17 ms a frame.
     */
    private void renderFrameBorder(GuiGraphics graphics) {
        ResourceLocation texture = ArcanumTextures.MENU_RESIZABLE;
        int corner = FRAME_SLICE_CORNER;
        int edge = FRAME_SLICE_SIZE - 2 * corner;
        int right = frameX + frameWidth - corner;
        int bottom = frameY + frameHeight - corner;
        int innerWidth = frameWidth - 2 * corner;
        int innerHeight = frameHeight - 2 * corner;
        int far = FRAME_SLICE_SIZE - corner;
        graphics.blit(texture, frameX, frameY, 0, 0, corner, corner);
        graphics.blit(texture, right, frameY, far, 0, corner, corner);
        graphics.blit(texture, frameX, bottom, 0, far, corner, corner);
        graphics.blit(texture, right, bottom, far, far, corner, corner);
        if (innerWidth > 0) {
            graphics.blit(texture, frameX + corner, frameY, innerWidth, corner, corner, 0, edge, corner, 256, 256);
            graphics.blit(texture, frameX + corner, bottom, innerWidth, corner, corner, far, edge, corner, 256, 256);
        }
        if (innerHeight > 0) {
            graphics.blit(texture, frameX, frameY + corner, corner, innerHeight, 0, corner, corner, edge, 256, 256);
            graphics.blit(texture, right, frameY + corner, corner, innerHeight, far, corner, corner, edge, 256, 256);
        }
    }

    private void renderFrame(GuiGraphics graphics) {
        renderFrameBorder(graphics);
        int middleX = frameX + frameWidth / 2;
        int middleY = frameY + frameHeight / 2;
        graphics.blit(ArcanumTextures.MENU_RESIZABLE, middleX - 36, frameY, 140, 0, 72, 17);
        graphics.blit(ArcanumTextures.MENU_RESIZABLE, middleX - 36, frameY + frameHeight - 18, 140, 17, 72, 18);
        graphics.blit(ArcanumTextures.MENU_RESIZABLE, frameX, middleY - 35, 140, 35, 17, 70);
        graphics.blit(ArcanumTextures.MENU_RESIZABLE, frameX + frameWidth - 17, middleY - 35, 157, 35, 17, 70);
    }

    private void renderTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (dragging) {
            return;
        }
        Tab hoveredTab = tabAt(mouseX, mouseY);
        if (hoveredTab != null) {
            graphics.renderTooltip(font, Component.translatable(hoveredTab.name()), mouseX, mouseY);
            return;
        }
        if (ArcanaAPI.get().corruption().total(player()) > 0 &&
                within(mouseX, mouseY, corruptionX(), corruptionY(), 16, 16)) {
            graphics.renderComponentTooltip(font, corruptionTooltip(), mouseX, mouseY);
            return;
        }
        ResearchEntry hovered = entryAt(mouseX, mouseY);
        if (hovered != null) {
            if (hovered != tooltipEntry) {
                tooltipEntry = hovered;
                tooltipLines = entryTooltip(hovered);
            }
            graphics.renderComponentTooltipFromElements(font, tooltipLines, mouseX, mouseY, ItemStack.EMPTY);
        }
    }

    private List<Either<FormattedText, TooltipComponent>> entryTooltip(ResearchEntry entry) {
        List<Either<FormattedText, TooltipComponent>> lines = new ArrayList<>();
        lines.add(Either.left(entry.researchName()));
        Component description = entry.researchText().copy().withStyle(ChatFormatting.GRAY);
        font.getSplitter().splitLines(description, TOOLTIP_WIDTH, Style.EMPTY)
                .forEach(line -> lines.add(Either.left(line)));
        Knowledge needed = entry.knowledge();
        if (needed != null && !research().isUnlocked(player(), entry) && !needed.preRequisite().isEmpty()) {
            lines.add(Either.left(ArcanumGuiText.REQUIRES.text().withStyle(ChatFormatting.GRAY)));
            for (Knowledge prerequisite : needed.preRequisite()) {
                lines.add(Either.right(new PrerequisiteTooltip(nameOf(prerequisite),
                        knowledge().hasUnlocked(player(), prerequisite))));
            }
        }
        if (needed != null && needed.forbidden() && !research().isUnlocked(player(), entry)) {
            lines.add(Either.left(ArcanumGuiText.FORBIDDEN.text().withStyle(ChatFormatting.DARK_PURPLE)));
            needed.corruption().forEach((type, amount) -> lines.add(Either.left(
                    ArcanumGuiText.CORRUPTION_GAIN.text(amount, CorruptionText.name(type))
                            .withStyle(ChatFormatting.DARK_PURPLE))));
        }
        KnowledgeTrigger trigger = needed != null ? needed.trigger() : null;
        if (trigger != null && !research().isUnlocked(player(), entry)) {
            lines.add(Either.left(ArcanumGuiText.DISCOVER.text().withStyle(ChatFormatting.GRAY)));
            for (KnowledgeTrigger part : trigger.parts()) {
                Component hint = part.description();
                lines.add(Either.right(new PrerequisiteTooltip(
                        hint != null ? hint : ArcanumGuiText.DISCOVER_UNKNOWN.text(), part.isMet(player()))));
            }
        }
        if (needed != null && needed.unlockMethod() == Knowledge.UnlockMethod.PURCHASE &&
                !research().isUnlocked(player(), entry) && !needed.aspects().isEmpty()) {
            lines.add(Either.left(ArcanumGuiText.COSTS.text().withStyle(ChatFormatting.GRAY)));
            for (AspectStack stack : needed.aspects()) {
                lines.add(Either.right(new CostTooltip(stack.getAspect(), (int) stack.getAmount(),
                        points().getPoints(player(), stack.getAspect()))));
            }
        }
        ResearchNotes.Check note = ResearchNotes.check(player(), needed);
        if (needed != null && note.wanted()) {
            lines.add(Either.left(ArcanumGuiText.NOTE_NEEDS.text().withStyle(ChatFormatting.GRAY)));
            lines.add(Either.right(new PrerequisiteTooltip(ArcanumGuiText.NOTE_PAPER.text(),
                    note != ResearchNotes.Check.NO_PAPER)));
            lines.add(Either.right(new PrerequisiteTooltip(
                    ArcanumGuiText.NOTE_INK.text(ResearchNotes.inkCost(needed)), note == ResearchNotes.Check.OK)));
            if (note == ResearchNotes.Check.OK) {
                lines.add(Either.left(ArcanumGuiText.CLICK_TO_WRITE_NOTE.text().withStyle(ChatFormatting.GOLD)));
            }
        } else if (note == ResearchNotes.Check.HAS_NOTE) {
            lines.add(Either.left(ArcanumGuiText.HAS_NOTE.text().withStyle(ChatFormatting.DARK_AQUA)));
        }
        if (needed != null && needed.unlockMethod() == Knowledge.UnlockMethod.PURCHASE &&
                knowledge().canUnlock(player(), needed)) {
            lines.add(points().canAfford(player(), needed.aspects()) ?
                    Either.left(ArcanumGuiText.CLICK_TO_PURCHASE.text().withStyle(ChatFormatting.GOLD)) :
                    Either.left(ArcanumGuiText.CANNOT_AFFORD.text().withStyle(ChatFormatting.RED)));
        }
        return lines;
    }

    private boolean canPurchase(ResearchEntry entry) {
        Knowledge needed = entry.knowledge();
        return needed != null && needed.unlockMethod() == Knowledge.UnlockMethod.PURCHASE &&
                !research().isUnlocked(player(), entry) && knowledge().canUnlock(player(), needed) &&
                points().canAfford(player(), needed.aspects());
    }

    private void purchase(ResearchEntry entry) {
        NetworkService.sendToServer(new PurchaseKnowledgePacket(Objects.requireNonNull(entry.knowledge()).id()));
    }

    private Component nameOf(Knowledge knowledge) {
        for (ResearchEntry entry : research().getEntries()) {
            if (knowledge.equals(entry.knowledge()) && research().isVisible(player(), entry)) {
                return entry.researchName();
            }
        }
        return ArcanumGuiText.UNKNOWN_RESEARCH.text();
    }

    // ---- Input ----

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (hasPreviousPage() && within(mouseX, mouseY, previousArrowX(), arrowY(), ARROW_WIDTH, ARROW_HEIGHT)) {
                turnTabPage(-1);
                return true;
            }
            if (hasNextPage() && within(mouseX, mouseY, nextArrowX(), arrowY(), ARROW_WIDTH, ARROW_HEIGHT)) {
                turnTabPage(1);
                return true;
            }
            Tab clicked = tabAt(mouseX, mouseY);
            if (clicked != null) {
                if (!clicked.equals(tab)) {
                    showTab(clicked);
                    minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
                }
                return true;
            }
            if (inContent(mouseX, mouseY)) {
                dragging = true;
                dragDistance = 0;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging && button == 0) {
            panX += (float) dragX;
            panY += (float) dragY;
            clampPan();
            dragDistance += Math.abs(dragX) + Math.abs(dragY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging && button == 0) {
            dragging = false;
            if (dragDistance < CLICK_DRAG_TOLERANCE) {
                ResearchEntry clicked = entryAt(mouseX, mouseY);
                if (clicked != null && research().isUnlocked(player(), clicked)) {
                    openEntry(clicked);
                } else if (clicked != null && canPurchase(clicked)) {
                    purchase(clicked);
                } else if (clicked != null &&
                        ResearchNotes.check(player(), clicked.knowledge()) == ResearchNotes.Check.OK) {
                            NetworkService.sendToServer(
                                    new WriteResearchNotePacket(Objects.requireNonNull(clicked.knowledge()).id()));
                        }
            }
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void turnTabPage(int by) {
        tabPage = Mth.clamp(tabPage + by, 0, tabPages() - 1);
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
    }

    private void openEntry(ResearchEntry entry) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        minecraft.setScreen(new EntryScreen(entry));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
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
}
