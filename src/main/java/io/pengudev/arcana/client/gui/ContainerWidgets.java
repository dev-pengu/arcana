package io.pengudev.arcana.client.gui;

import io.pengudev.arcana.Constants;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import com.mojang.blaze3d.systems.RenderSystem;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * The shared pieces of Arcana's container screens.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ContainerWidgets {

    private static final String FOLDER = "textures/gui/container/widgets/";
    private static final ResourceLocation FRAME = Constants.resource(FOLDER + "frame.png");
    private static final ResourceLocation PLAYER_INVENTORY = Constants.resource(FOLDER + "inventory.png");
    private static final ResourceLocation ITEM_SLOT = Constants.resource(FOLDER + "item_slot.png");
    private static final ResourceLocation FUEL_GAUGE = Constants.resource(FOLDER + "fuel_gauge.png");
    private static final ResourceLocation FUEL_FILL = Constants.resource(FOLDER + "fuel_fill.png");
    private static final ResourceLocation PROGRESS = Constants.resource(FOLDER + "progress.png");
    private static final ResourceLocation PROGRESS_FILL = Constants.resource(FOLDER + "progress_fill.png");
    private static final ResourceLocation TANK_FILL = Constants.resource(FOLDER + "tank_fill.png");
    public static final int TANK_VARIANTS = 5;
    private static final ResourceLocation[] TANKS = new ResourceLocation[TANK_VARIANTS];

    static {
        for (int i = 0; i < TANK_VARIANTS; i++) {
            TANKS[i] = Constants.resource(FOLDER + "tank_" + i + ".png");
        }
    }

    private static final int FRAME_CORNER = 12;
    private static final int FRAME_MIDDLE = 8;
    private static final int FRAME_SIZE = 2 * FRAME_CORNER + FRAME_MIDDLE;
    public static final int FRAME_BORDER = 5;

    public static final int INVENTORY_WIDTH = 176;
    public static final int INVENTORY_HEIGHT = 91;
    public static final int INVENTORY_SLOTS_Y = 9;
    public static final int INVENTORY_HOTBAR_Y = 67;
    public static final int INVENTORY_SLOTS_X = 8;

    public static final int ITEM_SLOT_WIDTH = 28;
    public static final int ITEM_SLOT_HEIGHT = 32;
    public static final int ITEM_SLOT_ITEM = 6;

    public static final int FUEL_GAUGE_WIDTH = 28;
    public static final int FUEL_GAUGE_HEIGHT = 86;
    public static final int FUEL_GAUGE_ITEM_X = 6;
    public static final int FUEL_GAUGE_ITEM_Y = 61;
    private static final int FUEL_FILL_X = 4;
    private static final int FUEL_FILL_Y = 4;
    private static final int FUEL_FILL_WIDTH = 20;
    private static final int FUEL_FILL_HEIGHT = 52;

    public static final int PROGRESS_WIDTH = 28;
    public static final int PROGRESS_HEIGHT = 32;
    private static final int PROGRESS_FILL_START = 4;
    private static final int PROGRESS_FILL_END = 18;

    public static final int TANK_WIDTH = 22;
    public static final int TANK_HEIGHT = 117;
    public static final int TANK_BOX_SIZE = 22;
    public static final int TANK_ICON = 3;
    private static final int TANK_FILL_X = 4;
    private static final int TANK_FILL_Y = 51;
    private static final int TANK_FILL_WIDTH = 14;
    private static final int TANK_FILL_HEIGHT = 58;
    public static final int TANK_COLUMN_Y = 47;
    public static final int TANK_COLUMN_HEIGHT = 66;

    /** Draws the frame at any size of at least two corners each way: its middles are plain, so they stretch. */
    public static void frame(GuiGraphics graphics, int x, int y, int width, int height) {
        int[] sourceStarts = { 0, FRAME_CORNER, FRAME_CORNER + FRAME_MIDDLE };
        int[] sourceSizes = { FRAME_CORNER, FRAME_MIDDLE, FRAME_CORNER };
        int[] columns = { 0, FRAME_CORNER, width - FRAME_CORNER };
        int[] widths = { FRAME_CORNER, width - 2 * FRAME_CORNER, FRAME_CORNER };
        int[] rows = { 0, FRAME_CORNER, height - FRAME_CORNER };
        int[] heights = { FRAME_CORNER, height - 2 * FRAME_CORNER, FRAME_CORNER };
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                if (widths[column] > 0 && heights[row] > 0) {
                    graphics.blit(FRAME, x + columns[column], y + rows[row], widths[column], heights[row],
                            sourceStarts[column], sourceStarts[row], sourceSizes[column], sourceSizes[row],
                            FRAME_SIZE, FRAME_SIZE);
                }
            }
        }
    }

    /** Draws the player inventory panel, {@value INVENTORY_WIDTH} wide, with its top left at x, y. */
    public static void inventory(GuiGraphics graphics, int x, int y) {
        graphics.blit(PLAYER_INVENTORY, x, y, 0, 0, INVENTORY_WIDTH, INVENTORY_HEIGHT, INVENTORY_WIDTH,
                INVENTORY_HEIGHT);
    }

    /** Draws an item slot with its top left at x, y: its item goes at {@value ITEM_SLOT_ITEM} in from both. */
    public static void itemSlot(GuiGraphics graphics, int x, int y) {
        graphics.blit(ITEM_SLOT, x, y, 0, 0, ITEM_SLOT_WIDTH, ITEM_SLOT_HEIGHT, ITEM_SLOT_WIDTH,
                ITEM_SLOT_HEIGHT);
    }

    /**
     * Draws a fuel gauge with its top left at x, y, its bar filled from the bottom to {@code burnLeft} (0 to 1); its
     * fuel item goes at {@value FUEL_GAUGE_ITEM_X}, {@value FUEL_GAUGE_ITEM_Y} in from its corner.
     */
    public static void fuelGauge(GuiGraphics graphics, int x, int y, float burnLeft) {
        graphics.blit(FUEL_GAUGE, x, y, 0, 0, FUEL_GAUGE_WIDTH, FUEL_GAUGE_HEIGHT, FUEL_GAUGE_WIDTH,
                FUEL_GAUGE_HEIGHT);
        int height = Math.round(FUEL_FILL_HEIGHT * Math.min(1, Math.max(0, burnLeft)));
        if (height > 0) {
            int top = FUEL_FILL_HEIGHT - height;
            graphics.blit(FUEL_FILL, x + FUEL_FILL_X, y + FUEL_FILL_Y + top, 0, top, FUEL_FILL_WIDTH, height,
                    FUEL_FILL_WIDTH, FUEL_FILL_HEIGHT);
        }
    }

    /**
     * Draws the progress arrow with its top left at x, y, its well filled from the left to {@code progress} (0 to 1).
     */
    public static void progress(GuiGraphics graphics, int x, int y, float progress) {
        graphics.blit(PROGRESS, x, y, 0, 0, PROGRESS_WIDTH, PROGRESS_HEIGHT, PROGRESS_WIDTH, PROGRESS_HEIGHT);
        int filled = Math.round((PROGRESS_FILL_END - PROGRESS_FILL_START + 1) * Math.min(1, Math.max(0, progress)));
        if (filled > 0) {
            graphics.blit(PROGRESS_FILL, x, y, 0, 0, PROGRESS_FILL_START + filled, PROGRESS_HEIGHT, PROGRESS_WIDTH,
                    PROGRESS_HEIGHT);
        }
    }

    /**
     * Draws a tank with its top left at x, y: one of the {@value #TANK_VARIANTS} sprites, its column filled from the
     * bottom to {@code fill} (0 to 1) in a colour (0xRRGGBB). Its icon, if any, goes at {@value #TANK_ICON} in.
     */
    public static void tank(GuiGraphics graphics, int x, int y, int variant, float fill, int rgb) {
        graphics.blit(TANKS[Math.floorMod(variant, TANK_VARIANTS)], x, y, 0, 0, TANK_WIDTH, TANK_HEIGHT, TANK_WIDTH,
                TANK_HEIGHT);
        int height = Math.round(TANK_FILL_HEIGHT * Math.min(1, Math.max(0, fill)));
        if (height > 0) {
            int top = TANK_FILL_HEIGHT - height;
            graphics.setColor((rgb >> 16 & 0xFF) / 255F, (rgb >> 8 & 0xFF) / 255F, (rgb & 0xFF) / 255F, 1);
            graphics.blit(TANK_FILL, x + TANK_FILL_X, y + TANK_FILL_Y + top, 0, top, TANK_FILL_WIDTH, height,
                    TANK_FILL_WIDTH, TANK_FILL_HEIGHT);
            graphics.setColor(1, 1, 1, 1);
        }
    }

    /** Draws a tank's icon: a 16x16 texture in its top box, faded to {@code alpha}. */
    public static void tankIcon(GuiGraphics graphics, int tankX, int tankY, ResourceLocation icon, float alpha) {
        ghostSprite(graphics, icon, tankX + TANK_ICON, tankY + TANK_ICON, alpha);
    }

    /** Whether the mouse is over a tank's top box. */
    public static boolean overTankBox(int tankX, int tankY, double mouseX, double mouseY) {
        return mouseX >= tankX && mouseX < tankX + TANK_BOX_SIZE && mouseY >= tankY &&
                mouseY < tankY + TANK_BOX_SIZE;
    }

    /** Whether the mouse is over a tank's box or column. */
    public static boolean overTank(int tankX, int tankY, double mouseX, double mouseY) {
        return overTankBox(tankX, tankY, mouseX, mouseY) || mouseX >= tankX && mouseX < tankX + TANK_WIDTH &&
                mouseY >= tankY + TANK_COLUMN_Y && mouseY < tankY + TANK_COLUMN_Y + TANK_COLUMN_HEIGHT;
    }

    /** Draws a 16x16 texture faded to {@code alpha}, as a ghost of an item that has no item yet. */
    public static void ghostSprite(GuiGraphics graphics, ResourceLocation texture, int x, int y, float alpha) {
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, alpha);
        graphics.blit(texture, x, y, 0, 0, 16, 16, 16, 16);
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }
}
