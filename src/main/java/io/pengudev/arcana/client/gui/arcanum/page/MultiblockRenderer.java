package io.pengudev.arcana.client.gui.arcanum.page;

import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.client.arcanum.PageElement;
import io.pengudev.arcana.client.arcanum.PageLayout;
import io.pengudev.arcana.client.arcanum.RecipeDisplay.AspectSlot;
import io.pengudev.arcana.client.gui.arcanum.ArcanumGuiText;
import io.pengudev.arcana.client.gui.arcanum.ArcanumTextures;
import io.pengudev.arcana.multiblock.Multiblock;
import io.pengudev.arcana.multiblock.MultiblockKey;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Draws a multiblock page's picture: the item to click the structure with, in the spiked circle,
 * above the structure standing on the isometric grid. The grid is three blocks square; a structure
 * wider than that is drawn smaller to fit, and one too tall for the page is drawn smaller still.
 * A key that is a tag shows each of its blocks in turn. A multiblock that costs vis to assemble shows the cost
 * in a row under the grid.
 */
public final class MultiblockRenderer implements PageElement.Renderer {

    private static final int CIRCLE_U = 1;
    private static final int CIRCLE_V = 167;
    private static final int CIRCLE_WIDTH = 58;
    private static final int CIRCLE_HEIGHT = 20;
    private static final int CIRCLE_CENTRE_X = 29;
    private static final int CIRCLE_CENTRE_Y = 10;
    private static final float ITEM_SCALE = 0.75F;
    private static final int ITEM_SIZE = Math.round(16 * ITEM_SCALE);

    private static final int GRID_U = 159;
    private static final int GRID_V = 111;
    private static final int GRID_WIDTH = 84;
    private static final int GRID_HEIGHT = 42;
    private static final int GRID_CELLS = 3;

    private static final int GAP = 2;
    private static final int ASPECT_SIZE = 12;
    private static final int TITLE_ROOM = 19;
    private static final int MAX_HEIGHT = PageLayout.PAGE_HEIGHT - TITLE_ROOM;
    private static final float ELEVATION = 30;
    private static final float TURN = 225;
    private static final int CYCLE_MILLIS = 1000;

    private final Multiblock multiblock;
    private final ItemStack activator;
    private final int cells;
    private final float zoom;
    private final float blockSize;
    private final float rise;
    private final List<AspectSlot> cost;

    public MultiblockRenderer(Multiblock multiblock) {
        this.multiblock = multiblock;
        this.activator = new ItemStack(multiblock.activator());
        this.cells = Math.max(GRID_CELLS, Math.max(multiblock.width(), multiblock.depth()));
        float fullBlock = (float) (GRID_WIDTH / GRID_CELLS / Math.sqrt(2)) * GRID_CELLS / cells;
        float fullRise = multiblock.height() * fullBlock * (float) Math.cos(Math.toRadians(ELEVATION));
        List<AspectStack> vis = new ArrayList<>();
        multiblock.visCost().forEach(vis::add);
        this.cost = AspectSlot.row(vis, PageLayout.PAGE_WIDTH, 0, ASPECT_SIZE);
        float room = MAX_HEIGHT - CIRCLE_HEIGHT - GAP - costHeight();
        this.zoom = Math.min(1, room / (fullRise + GRID_HEIGHT));
        this.blockSize = fullBlock * zoom;
        this.rise = fullRise * zoom;
    }

    public int height() {
        return structureBottom() + costHeight();
    }

    private int structureBottom() {
        return CIRCLE_HEIGHT + GAP + (int) Math.ceil(rise + GRID_HEIGHT * zoom);
    }

    private int costHeight() {
        return cost.isEmpty() ? 0 : GAP + ASPECT_SIZE + AspectSlot.AMOUNT_HEIGHT;
    }

    private int costTop(int y) {
        return y + structureBottom() + GAP;
    }

    private int gridTop(int y) {
        return y + CIRCLE_HEIGHT + GAP + (int) Math.ceil(rise);
    }

    private static int circleLeft(int x) {
        return x + (PageLayout.PAGE_WIDTH - CIRCLE_WIDTH) / 2;
    }

    @Override
    public void render(GuiGraphics graphics, int x, int y, int mouseX, int mouseY, float partialTick) {
        int circleLeft = circleLeft(x);
        graphics.blit(ArcanumTextures.BACKDROPS, circleLeft, y, CIRCLE_U, CIRCLE_V, CIRCLE_WIDTH, CIRCLE_HEIGHT);
        graphics.pose().pushPose();
        graphics.pose().translate(circleLeft + CIRCLE_CENTRE_X - ITEM_SIZE / 2.0F,
                y + CIRCLE_CENTRE_Y - ITEM_SIZE / 2.0F, 0);
        graphics.pose().scale(ITEM_SCALE, ITEM_SCALE, 1);
        graphics.renderItem(activator, 0, 0);
        graphics.pose().popPose();

        float centreX = x + PageLayout.PAGE_WIDTH / 2.0F;
        int gridTop = gridTop(y);
        graphics.pose().pushPose();
        graphics.pose().translate(centreX - GRID_WIDTH * zoom / 2, gridTop, 0);
        graphics.pose().scale(zoom, zoom, 1);
        graphics.blit(ArcanumTextures.BACKDROPS, 0, 0, GRID_U, GRID_V, GRID_WIDTH, GRID_HEIGHT);
        graphics.pose().popPose();

        renderStructure(graphics, centreX, gridTop + GRID_HEIGHT * zoom / 2);

        Font font = Minecraft.getInstance().font;
        for (AspectSlot aspect : cost) {
            RecipeDisplayRenderer.renderAspect(graphics, font, aspect, x + aspect.x(), costTop(y) + aspect.y());
        }
    }

    private void renderStructure(GuiGraphics graphics, float centreX, float centreY) {
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        long tick = Util.getMillis() / CYCLE_MILLIS;
        graphics.pose().pushPose();
        graphics.pose().translate(centreX, centreY, 100);
        graphics.pose().mulPoseMatrix(new Matrix4f().scaling(1, -1, 1));
        graphics.pose().scale(blockSize, blockSize, blockSize);
        graphics.pose().mulPose(Axis.XP.rotationDegrees(ELEVATION));
        graphics.pose().mulPose(Axis.YP.rotationDegrees(TURN));
        graphics.pose().translate(-cells / 2.0F + (cells - multiblock.width()) / 2,
                0, -cells / 2.0F + (cells - multiblock.depth()) / 2);
        Lighting.setupFor3DItems();
        for (Multiblock.Cell cell : multiblock.cells()) {
            List<BlockState> states = cell.key().displayStates();
            if (states.isEmpty()) {
                continue;
            }
            BlockState state = states.get((int) (tick % states.size()));
            BlockPos offset = cell.offset();
            graphics.pose().pushPose();
            graphics.pose().translate(offset.getX(), offset.getY(), offset.getZ());
            blocks.renderSingleBlock(state, graphics.pose(), graphics.bufferSource(), LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
            graphics.pose().popPose();
        }
        graphics.flush();
        graphics.pose().popPose();
    }

    @Override
    public void renderTooltip(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
        int itemLeft = circleLeft(x) + CIRCLE_CENTRE_X - ITEM_SIZE / 2;
        int itemTop = y + CIRCLE_CENTRE_Y - ITEM_SIZE / 2;
        if (mouseX >= itemLeft && mouseX < itemLeft + ITEM_SIZE && mouseY >= itemTop && mouseY < itemTop + ITEM_SIZE) {
            graphics.renderTooltip(Minecraft.getInstance().font, activator, mouseX, mouseY);
            return;
        }
        for (AspectSlot aspect : cost) {
            if (RecipeDisplayRenderer.over(aspect, x + aspect.x(), costTop(y) + aspect.y(), mouseX, mouseY)) {
                RecipeDisplayRenderer.renderAspectTooltip(graphics, Minecraft.getInstance().font, aspect, mouseX,
                        mouseY);
                return;
            }
        }
        if (mouseY >= y + CIRCLE_HEIGHT && mouseY < y + structureBottom()) {
            graphics.renderComponentTooltip(Minecraft.getInstance().font, needs(), mouseX, mouseY);
        }
    }

    private List<Component> needs() {
        List<Component> lines = new ArrayList<>();
        lines.add(multiblock.name());
        for (Map.Entry<MultiblockKey, Integer> entry : multiblock.counts().entrySet()) {
            lines.add(ArcanumGuiText.MULTIBLOCK_NEEDS.text(entry.getValue(), entry.getKey().name())
                    .withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }
}
