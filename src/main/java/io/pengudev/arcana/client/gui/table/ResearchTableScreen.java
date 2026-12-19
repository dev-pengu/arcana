package io.pengudev.arcana.client.gui.table;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.CombinationAspect;
import io.pengudev.arcana.client.gui.AspectDisplay;
import io.pengudev.arcana.common.item.ResearchNoteItem;
import io.pengudev.arcana.common.item.ScribingText;
import io.pengudev.arcana.common.item.ScribingToolsItem;
import io.pengudev.arcana.common.menu.ResearchTableMenu;
import io.pengudev.arcana.common.menu.ResearchTableMenu.Action;
import io.pengudev.arcana.common.network.NetworkService;
import io.pengudev.arcana.common.network.packet.ResearchTableActionPacket;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.research.ResearchNotes;
import io.pengudev.arcana.common.research.puzzle.Hex;
import io.pengudev.arcana.common.research.puzzle.NotePuzzle;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ResearchTableScreen extends AbstractContainerScreen<ResearchTableMenu> {

    private static final ResourceLocation TEXTURE = Constants.resource("textures/gui/container/gui_researchbook.png");
    private static final ResourceLocation PARCHMENT = Constants.resource(
            "textures/gui/research/temp_puzzle_overlay.png");
    private static final ResourceLocation NO_INK = Constants.resource("textures/gui/research/no_ink_overlay.png");
    private static final ResourceLocation OUTLINE = Constants.resource("textures/gui/research/hex_outline.png");
    private static final ResourceLocation BLOCKED = Constants.resource("textures/gui/research/hex_blocked.png");
    private static final int TEXTURE_SIZE = 378;
    private static final int WIDTH = 378;
    private static final int HEIGHT = 279;

    // Aspect Panel
    private static final int PANEL_X = 11, PANEL_Y = 31, PANEL_COLUMNS = 6, PANEL_ROWS = 7, PANEL_STEP = 20;
    private static final int SEARCH_X = 13, SEARCH_Y = 14, SEARCH_WIDTH = 112;
    private static final int SELECTED_X = 69, SELECTED_Y = 183;

    // Work Area
    private static final int AREA_X = 136, AREA_Y = 29, AREA_WIDTH = 224, AREA_HEIGHT = 145;
    private static final int PARCHMENT_X = 141, PARCHMENT_Y = 34, PARCHMENT_WIDTH = 214, PARCHMENT_HEIGHT = 134;
    private static final int GRID_X = PARCHMENT_X + PARCHMENT_WIDTH / 2, GRID_Y = PARCHMENT_Y + PARCHMENT_HEIGHT / 2;
    private static final int HEX_STEP_X = 20, HEX_STEP_Y = 17, HEX_WIDTH = 21, HEX_HEIGHT = 23;
    private static final int ICON_SIZE = 16;
    private static final int LINK_WIDTH = 2, INK_COLOR = 0x8D5E4F;
    private static final float LOOSE_ALPHA = 0.45F;
    private static final int VIEW_INSET = 4;
    private static final double CLICK_DRAG_TOLERANCE = 3;
    private static final int NO_INK_WIDTH = 223, NO_INK_HEIGHT = 143;

    // Bottom Info Bar
    private static final int NAME_X = 142, NAME_Y = 184;
    private static final int INK_X = 236, INK_Y = 181, INK_WIDTH = 120, INK_HEIGHT = 15, INK_FULL_V = 285,
            INK_EMPTY_V = 300;

    private static final int TEXT_COLOR = 0xE0D0B0;
    /** How far messages in the work area keep from its sides. */
    private static final int TEXT_MARGIN = 12;
    private static final int DARK_TEXT_COLOR = 0x5A3A20;

    private double normalScale;
    private EditBox search;
    private int scrollRow;
    private @Nullable Aspect selected;
    private float panX, panY;
    private boolean dragging;
    private double dragDistance;
    private @Nullable Aspect pressedAspect;
    private double pressedX, pressedY;
    private boolean draggingAspect;

    public ResearchTableScreen(ResearchTableMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = WIDTH;
        imageHeight = HEIGHT;
    }

    @Override
    protected void init() {
        Window window = Minecraft.getInstance().getWindow();
        double scale = window.getGuiScale();
        double fit = Math.min((double) window.getWidth() / WIDTH, (double) window.getHeight() / HEIGHT);
        if (fit < scale) {
            if (normalScale == 0) {
                normalScale = scale;
            }
            window.setGuiScale(fit);
            width = window.getGuiScaledWidth();
            height = window.getGuiScaledHeight();
        }
        super.init();
        String query = search != null ? search.getValue() : "";
        search = new EditBox(font, leftPos + SEARCH_X, topPos + SEARCH_Y, SEARCH_WIDTH, 10,
                ScribingText.TABLE_SEARCH.get());
        search.setBordered(false);
        search.setTextColor(0xFFFFFF);
        search.setHint(ScribingText.TABLE_SEARCH.get().withStyle(ChatFormatting.DARK_GRAY));
        search.setValue(query);
        search.setResponder(value -> scrollRow = 0);
        addRenderableWidget(search);
    }

    @Override
    public void removed() {
        super.removed();
        if (normalScale != 0) {
            Minecraft.getInstance().getWindow().setGuiScale(normalScale);
            normalScale = 0;
        }
    }

    // -----------------------------------------------------------------
    // State
    // -----------------------------------------------------------------

    private List<Aspect> listedAspects() {
        String query = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        List<Aspect> aspects = new ArrayList<>();
        for (Aspect aspect : ArcanaAPI.get().researchPoints().getDiscovered(minecraft.player)) {
            if (query.isEmpty() || aspect.getDescription().getString().toLowerCase(Locale.ROOT).contains(query)) {
                aspects.add(aspect);
            }
        }
        return aspects;
    }

    private static boolean discovered(Aspect aspect) {
        return AspectDisplay.isKnown(aspect);
    }

    private static Component name(Aspect aspect) {
        return AspectDisplay.name(aspect);
    }

    private static @Nullable CombinationAspect combination(Aspect first, Aspect second) {
        return ArcanaAPI.get().aspect().getCompoundFromParts(first, second) instanceof CombinationAspect combined &&
                combined.id() != null ? combined : null;
    }

    private int points(Aspect aspect) {
        return ArcanaAPI.get().researchPoints().getPoints(minecraft.player, aspect);
    }

    private @Nullable NotePuzzle puzzle() {
        ItemStack note = menu.note();
        return note.is(ArcanaItems.RESEARCH_NOTE.get()) ? ResearchNoteItem.puzzle(note) : null;
    }

    private int maxScroll() {
        int rows = (listedAspects().size() + PANEL_COLUMNS - 1) / PANEL_COLUMNS;
        return Math.max(0, rows - PANEL_ROWS);
    }

    private @Nullable Aspect aspectAt(double mouseX, double mouseY) {
        int x = (int) Math.floor((mouseX - leftPos - PANEL_X) / PANEL_STEP);
        int y = (int) Math.floor((mouseY - topPos - PANEL_Y) / PANEL_STEP);
        if (x < 0 || x >= PANEL_COLUMNS || y < 0 || y >= PANEL_ROWS) {
            return null;
        }
        List<Aspect> aspects = listedAspects();
        int index = (scrollRow + y) * PANEL_COLUMNS + x;
        return index < aspects.size() ? aspects.get(index) : null;
    }

    private int hexX(Hex hex) {
        return leftPos + GRID_X + Math.round(panX + HEX_STEP_X * (hex.q() + hex.r() / 2.0F));
    }

    private int hexY(Hex hex) {
        return topPos + GRID_Y + Math.round(panY) + HEX_STEP_Y * hex.r();
    }

    private int viewLeft() {
        return leftPos + PARCHMENT_X + VIEW_INSET;
    }

    private int viewTop() {
        return topPos + PARCHMENT_Y + VIEW_INSET;
    }

    private int viewRight() {
        return leftPos + PARCHMENT_X + PARCHMENT_WIDTH - VIEW_INSET;
    }

    private int viewBottom() {
        return topPos + PARCHMENT_Y + PARCHMENT_HEIGHT - VIEW_INSET;
    }

    private boolean inView(double mouseX, double mouseY) {
        return mouseX >= viewLeft() && mouseX < viewRight() && mouseY >= viewTop() && mouseY < viewBottom();
    }

    private void clampPan(NotePuzzle puzzle) {
        float halfWidth = HEX_STEP_X * puzzle.radius() + HEX_WIDTH / 2.0F + VIEW_INSET;
        float halfHeight = HEX_STEP_Y * puzzle.radius() + HEX_HEIGHT / 2.0F + VIEW_INSET;
        float maxX = Math.max(0, halfWidth - (PARCHMENT_WIDTH / 2.0F - VIEW_INSET));
        float maxY = Math.max(0, halfHeight - (PARCHMENT_HEIGHT / 2.0F - VIEW_INSET));
        panX = Mth.clamp(panX, -maxX, maxX);
        panY = Mth.clamp(panY, -maxY, maxY);
    }

    private @Nullable Hex hexAt(NotePuzzle puzzle, double mouseX, double mouseY) {
        if (!inView(mouseX, mouseY)) {
            return null;
        }
        Hex nearest = null;
        double best = (HEX_WIDTH / 2.0) * (HEX_WIDTH / 2.0);
        for (Hex hex : Hex.grid(puzzle.radius())) {
            double dx = mouseX - hexX(hex), dy = mouseY - hexY(hex);
            double distance = dx * dx + dy * dy;
            if (distance <= best) {
                best = distance;
                nearest = hex;
            }
        }
        return nearest;
    }

    private boolean inInkBar(double mouseX, double mouseY) {
        return mouseX >= leftPos + INK_X && mouseX < leftPos + INK_X + INK_WIDTH && mouseY >= topPos + INK_Y &&
                mouseY < topPos + INK_Y + INK_HEIGHT;
    }

    // -----------------------------------------------------------------
    // Rendering
    // -----------------------------------------------------------------

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (draggingAspect && pressedAspect != null) {
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 300);
            graphics.blit(icon(pressedAspect), mouseX - 8, mouseY - 8, 0, 0, 16, 16, 16, 16);
            graphics.pose().popPose();
        }
        renderTooltip(graphics, mouseX, mouseY);
        renderOwnTooltips(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, WIDTH, HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
        renderPanel(graphics);
        renderWorkArea(graphics);
        renderBottomBar(graphics);
    }

    private void renderPanel(GuiGraphics graphics) {
        List<Aspect> aspects = listedAspects();
        scrollRow = Mth.clamp(scrollRow, 0, maxScroll());
        for (int i = 0; i < PANEL_COLUMNS * PANEL_ROWS; i++) {
            int index = scrollRow * PANEL_COLUMNS + i;
            if (index >= aspects.size()) {
                break;
            }
            Aspect aspect = aspects.get(index);
            int x = leftPos + PANEL_X + i % PANEL_COLUMNS * PANEL_STEP;
            int y = topPos + PANEL_Y + i / PANEL_COLUMNS * PANEL_STEP;
            if (aspect.equals(selected)) {
                graphics.fill(x, y, x + PANEL_STEP - 2, y + PANEL_STEP - 2, 0x60E0C0FF);
            }
            int points = points(aspect);
            float shade = points > 0 ? 1.0F : 0.35F;
            graphics.setColor(shade, shade, shade, 1.0F);
            graphics.blit(icon(aspect), x + 1, y + 1, 0, 0, 16, 16, 16, 16);
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            if (points > 0) {
                String count = String.valueOf(points);
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.drawString(font, count, x + 18 - font.width(count), y + 10, 0xFFFFFF, true);
                graphics.pose().popPose();
            }
        }
        if (selected != null) {
            graphics.drawCenteredString(font, selected.getDescription(), leftPos + SELECTED_X, topPos + SELECTED_Y,
                    TEXT_COLOR);
        }
    }

    private void renderWorkArea(GuiGraphics graphics) {
        ItemStack note = menu.note();
        int centreX = leftPos + AREA_X + AREA_WIDTH / 2;
        int centreY = topPos + AREA_Y + AREA_HEIGHT / 2;
        if (note.isEmpty()) {
            drawWrapped(graphics, ScribingText.TABLE_NO_NOTE.get(), centreX, centreY);
            return;
        }
        graphics.blit(PARCHMENT, leftPos + PARCHMENT_X, topPos + PARCHMENT_Y, 0, 0, PARCHMENT_WIDTH,
                PARCHMENT_HEIGHT, PARCHMENT_WIDTH, PARCHMENT_HEIGHT);
        NotePuzzle puzzle = puzzle();
        if (puzzle == null) {
            drawCentred(graphics, ScribingText.TABLE_COMPLETE.get(), centreX, centreY - 10);
            drawCentred(graphics, ScribingText.TABLE_COMPLETE_HINT.get(), centreX, centreY + 2);
            return;
        }
        clampPan(puzzle);
        Set<Hex> linked = puzzle.linkedToFixed();
        RenderSystem.enableBlend();
        graphics.enableScissor(viewLeft(), viewTop(), viewRight(), viewBottom());
        List<Hex> cells = new ArrayList<>();
        for (Hex hex : Hex.grid(puzzle.radius())) {
            int x = hexX(hex);
            int y = hexY(hex);
            if (x >= viewLeft() - HEX_WIDTH && x <= viewRight() + HEX_WIDTH && y >= viewTop() - HEX_HEIGHT &&
                    y <= viewBottom() + HEX_HEIGHT) {
                cells.add(hex);
            }
        }
        for (Hex hex : cells) {
            ResourceLocation cell = puzzle.blocked().contains(hex) ? BLOCKED : OUTLINE;
            graphics.blit(cell, hexX(hex) - HEX_WIDTH / 2, hexY(hex) - HEX_HEIGHT / 2, 0, 0, HEX_WIDTH, HEX_HEIGHT,
                    HEX_WIDTH, HEX_HEIGHT);
        }
        for (Hex hex : cells) {
            Aspect aspect = puzzle.at(hex);
            if (aspect == null) {
                continue;
            }
            for (Hex neighbour : hex.neighbours()) {
                Aspect other = puzzle.at(neighbour);
                if (other == null || compare(hex, neighbour) > 0 || !NotePuzzle.related(aspect, other)) {
                    continue;
                }
                boolean solid = (linked.contains(hex) || puzzle.fixed().containsKey(hex)) &&
                        (linked.contains(neighbour) || puzzle.fixed().containsKey(neighbour));
                drawLink(graphics, hexX(hex), hexY(hex), hexX(neighbour), hexY(neighbour), solid ? 1.0F : LOOSE_ALPHA);
            }
        }
        for (Hex hex : cells) {
            Aspect aspect = puzzle.at(hex);
            if (aspect == null) {
                continue;
            }
            int x = hexX(hex);
            int y = hexY(hex);
            boolean fixed = puzzle.fixed().containsKey(hex);
            if (!fixed && !linked.contains(hex)) {
                graphics.setColor(1.0F, 1.0F, 1.0F, LOOSE_ALPHA);
            }
            ResourceLocation icon = discovered(aspect) ? AspectDisplay.paperTexture(aspect) :
                    AspectDisplay.UNKNOWN_ICON;
            graphics.blit(icon, x - ICON_SIZE / 2, y - ICON_SIZE / 2, ICON_SIZE, ICON_SIZE, 0, 0, 16, 16, 16, 16);
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        graphics.disableScissor();
        if (!ResearchTableMenu.hasInk(minecraft.player, menu.tools())) {
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 100);
            graphics.blit(NO_INK, leftPos + AREA_X, topPos + AREA_Y + 1, 0, 0, NO_INK_WIDTH, NO_INK_HEIGHT,
                    NO_INK_WIDTH, NO_INK_HEIGHT);
            drawWrapped(graphics, ScribingText.TABLE_NO_INK.get(), centreX, centreY);
            graphics.pose().popPose();
        }
    }

    private static int compare(Hex a, Hex b) {
        return a.r() != b.r() ? Integer.compare(a.r(), b.r()) : Integer.compare(a.q(), b.q());
    }

    private static void drawLink(GuiGraphics graphics, int fromX, int fromY, int toX, int toY, float alpha) {
        float dx = toX - fromX, dy = toY - fromY;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        graphics.pose().pushPose();
        graphics.pose().translate(fromX, fromY, 0);
        graphics.pose().mulPose(Axis.ZP.rotation((float) Math.atan2(dy, dx)));
        graphics.pose().translate(0, -LINK_WIDTH / 2.0F, 0);
        int color = (Math.round(alpha * 255) << 24) | INK_COLOR;
        graphics.fill(0, 0, Math.round(length), LINK_WIDTH, color);
        graphics.pose().popPose();
    }

    /** Draws a message centred on a point, wrapped to fit inside the work area. */
    private void drawWrapped(GuiGraphics graphics, Component text, int centreX, int centreY) {
        List<FormattedCharSequence> lines = font.split(text, AREA_WIDTH - 2 * TEXT_MARGIN);
        int y = centreY - lines.size() * font.lineHeight / 2;
        for (FormattedCharSequence line : lines) {
            graphics.drawString(font, line, centreX - font.width(line) / 2, y, TEXT_COLOR, true);
            y += font.lineHeight;
        }
    }

    private void drawCentred(GuiGraphics graphics, Component text, int x, int y) {
        graphics.drawString(font, text, x - font.width(text) / 2, y, DARK_TEXT_COLOR, false);
    }

    private void renderBottomBar(GuiGraphics graphics) {
        ResourceLocation knowledge = ResearchNoteItem.knowledge(menu.note());
        if (knowledge != null) {
            Component name = ResearchNotes.entryName(knowledge, true);
            graphics.drawString(font, name != null ? name : Component.literal(knowledge.toString()),
                    leftPos + NAME_X, topPos + NAME_Y, TEXT_COLOR, false);
        }
        ItemStack tools = menu.tools();
        graphics.blit(TEXTURE, leftPos + INK_X, topPos + INK_Y, 0, INK_EMPTY_V, INK_WIDTH, INK_HEIGHT, TEXTURE_SIZE,
                TEXTURE_SIZE);
        if (!tools.isEmpty()) {
            int filled = Math.round((float) INK_WIDTH * ScribingToolsItem.ink(tools) / tools.getMaxDamage());
            graphics.blit(TEXTURE, leftPos + INK_X, topPos + INK_Y, 0, INK_FULL_V, filled, INK_HEIGHT, TEXTURE_SIZE,
                    TEXTURE_SIZE);
        }
    }

    private void renderOwnTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!menu.getCarried().isEmpty() || hoveredSlot != null && hoveredSlot.hasItem()) {
            return;
        }
        List<Component> lines = new ArrayList<>();
        Aspect aspect = aspectAt(mouseX, mouseY);
        NotePuzzle puzzle = puzzle();
        Hex hex = puzzle != null ? hexAt(puzzle, mouseX, mouseY) : null;
        if (draggingAspect) {
            CombinationAspect made = aspect != null && pressedAspect != null ? combination(pressedAspect, aspect) :
                    null;
            if (made != null && discovered(made)) {
                lines.add(ScribingText.ASPECT_MAKES.get(made.getDescription()));
            }
        } else if (aspect != null) {
            lines.add(aspect.getDescription());
            lines.add(ScribingText.ASPECT_POINTS.get(points(aspect)).withStyle(ChatFormatting.GRAY));
            if (aspect instanceof CombinationAspect combination) {
                lines.add(ScribingText.ASPECT_PARTS.get(name(combination.parts().left().get()),
                        name(combination.parts().right().get())).withStyle(ChatFormatting.GRAY));
            }
            lines.add(ScribingText.ASPECT_DRAG.get().withStyle(ChatFormatting.DARK_AQUA));
        } else if (hex != null && puzzle.blocked().contains(hex)) {
            lines.add(ScribingText.CELL_BLOCKED.get().withStyle(ChatFormatting.GRAY));
        } else if (hex != null && puzzle.at(hex) != null) {
            Aspect cell = puzzle.at(hex);
            lines.add(name(cell));
            if (!discovered(cell)) {
                lines.add(ScribingText.CELL_UNKNOWN.get().withStyle(ChatFormatting.GRAY));
            }
            lines.add((puzzle.fixed().containsKey(hex) ? ScribingText.CELL_FIXED : ScribingText.CELL_REMOVE).get()
                    .withStyle(ChatFormatting.GRAY));
        } else if (inInkBar(mouseX, mouseY) && !menu.tools().isEmpty()) {
            lines.add(ScribingText.INK.get(ScribingToolsItem.ink(menu.tools()), menu.tools().getMaxDamage()));
        }
        if (!lines.isEmpty()) {
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }

    private static ResourceLocation icon(Aspect aspect) {
        return AspectDisplay.texture(aspect);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {}

    // -----------------------------------------------------------------
    // Input
    // -----------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (menu.getCarried().isEmpty()) {
            Aspect aspect = aspectAt(mouseX, mouseY);
            if (aspect != null && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                pressedAspect = aspect;
                pressedX = mouseX;
                pressedY = mouseY;
                draggingAspect = false;
                return true;
            }
            NotePuzzle puzzle = puzzle();
            if (puzzle != null && inView(mouseX, mouseY)) {
                if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                    dragging = true;
                    dragDistance = 0;
                    return true;
                }
                Hex hex = hexAt(puzzle, mouseX, mouseY);
                if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && hex != null && puzzle.placed().containsKey(hex)) {
                    send(Action.CLEAR, hex, null, 1);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (pressedAspect != null && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (Math.abs(mouseX - pressedX) + Math.abs(mouseY - pressedY) >= CLICK_DRAG_TOLERANCE) {
                draggingAspect = true;
            }
            return true;
        }
        if (dragging && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            panX += (float) dragX;
            panY += (float) dragY;
            NotePuzzle puzzle = puzzle();
            if (puzzle != null) {
                clampPan(puzzle);
            }
            dragDistance += Math.abs(dragX) + Math.abs(dragY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (pressedAspect != null && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            Aspect pressed = pressedAspect;
            boolean dragged = draggingAspect;
            pressedAspect = null;
            draggingAspect = false;
            if (!dragged) {
                selected = pressed.equals(selected) ? null : pressed;
                playClick();
                return true;
            }
            Aspect target = aspectAt(mouseX, mouseY);
            NotePuzzle puzzle = puzzle();
            Hex hex = puzzle != null ? hexAt(puzzle, mouseX, mouseY) : null;
            if (target != null) {
                combine(pressed, target);
            } else if (hex != null && puzzle.canPlace(hex)) {
                send(Action.PLACE, hex, pressed, 1);
            }
            return true;
        }
        if (dragging && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            dragging = false;
            NotePuzzle puzzle = puzzle();
            if (dragDistance < CLICK_DRAG_TOLERANCE && puzzle != null && selected != null) {
                Hex hex = hexAt(puzzle, mouseX, mouseY);
                if (hex != null && puzzle.canPlace(hex)) {
                    send(Action.PLACE, hex, selected, 1);
                }
            }
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        double x = mouseX - leftPos, y = mouseY - topPos;
        if (x >= PANEL_X && x < PANEL_X + PANEL_COLUMNS * PANEL_STEP && y >= PANEL_Y &&
                y < PANEL_Y + PANEL_ROWS * PANEL_STEP) {
            scrollRow = Mth.clamp(scrollRow - (int) Math.signum(delta), 0, maxScroll());
            return true;
        }
        NotePuzzle puzzle = puzzle();
        if (puzzle != null && inView(mouseX, mouseY)) {
            if (hasShiftDown()) {
                panX += (float) delta * HEX_STEP_X;
            } else {
                panY += (float) delta * HEX_STEP_Y;
            }
            clampPan(puzzle);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (search.isFocused() && keyCode != InputConstants.KEY_ESCAPE) {
            search.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void combine(Aspect first, Aspect second) {
        CombinationAspect made = combination(first, second);
        int count = hasShiftDown() ? 10 : 1;
        if (made == null || points(first) < count || points(second) < count) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.FIRE_EXTINGUISH, 1.6F, 0.4F));
            return;
        }
        send(Action.COMBINE, Hex.CENTRE, made, count);
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BREWING_STAND_BREW, 1.4F, 0.6F));
    }

    private void send(Action action, Hex hex, @Nullable Aspect aspect, int count) {
        NetworkService.sendToServer(new ResearchTableActionPacket(menu.containerId, action, hex,
                aspect != null ? aspect.id() : null, count));
    }

    private void playClick() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }
}
