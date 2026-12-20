package io.pengudev.arcana.client.gui;

import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.common.item.WandText;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.wand.DeviceData;
import io.pengudev.arcana.vis.VisHandler;
import io.pengudev.arcana.wand.Core;
import io.pengudev.arcana.wand.MagicDevice;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.gui.overlay.ForgeGui;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * While the player holds a casting device, shows how much vis it holds in the top left: the frame of its
 * core's {@linkplain Core#hud() vis meter}, with a bar for each of Arcana's six primals filled to how full
 * it is. Each bar fills from the end nearest the core: air, chaos and earth fill their
 * tubes under the frame's box downwards, fire, order and water fill theirs beside it rightwards. While sneaking, the
 * amounts are written out beside it too.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class WandHudOverlay {

    public static final String ID = "wand_vis";

    private static final int X = 4;
    private static final int Y = 4;
    private static final int FRAME_SIZE = 49;
    private static final int BAR_START = 24;
    private static final int BAR_OFFSET = 2;
    private static final int BAR_SPACING = 6;
    private static final int BAR_LENGTH = 16;
    private static final int BAR_WIDTH = 3;
    private static final int BAR_TEXTURE_SIZE = 16;
    private static final int TEXT_X = X + FRAME_SIZE + 4;
    private static final int TEXT_LINE = 10;
    private static final int TEXT_COLOR = 0xFFFFFFFF;

    private static final List<PrimalAspect> BELOW = List.of(ArcanaAspects.AIR, ArcanaAspects.CHAOS,
            ArcanaAspects.EARTH);
    private static final List<PrimalAspect> BESIDE = List.of(ArcanaAspects.FIRE, ArcanaAspects.ORDER,
            ArcanaAspects.WATER);

    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui) {
            return;
        }
        ItemStack device = heldDevice(player);
        Core core = device == null ? null : DeviceData.core(device);
        VisHandler vis = device == null ? null : device.getCapability(VisHandler.CAPABILITY).resolve().orElse(null);
        if (core == null || vis == null) {
            return;
        }
        graphics.blit(core.hud(), X, Y, 0, 0, FRAME_SIZE, FRAME_SIZE, FRAME_SIZE, FRAME_SIZE);
        for (int i = 0; i < BELOW.size(); i++) {
            int length = barLength(vis, BELOW.get(i));
            if (length > 0) {
                drawBarDown(graphics, BELOW.get(i), X + BAR_OFFSET + i * BAR_SPACING, Y + BAR_START, length);
            }
        }
        for (int i = 0; i < BESIDE.size(); i++) {
            int length = barLength(vis, BESIDE.get(i));
            if (length > 0) {
                drawBar(graphics, BESIDE.get(i), X + BAR_START, Y + BAR_OFFSET + i * BAR_SPACING, length);
            }
        }
        if (player.isShiftKeyDown()) {
            Font font = minecraft.font;
            int y = Y;
            for (PrimalAspect aspect : vis.getAspects()) {
                graphics.drawString(font, WandText.VIS_AMOUNT.get(aspect.getDescription(),
                        format(vis.getVis(aspect)), vis.getCapacity(aspect)), TEXT_X, y, TEXT_COLOR, true);
                y += TEXT_LINE;
            }
        }
    }

    private static @Nullable ItemStack heldDevice(LocalPlayer player) {
        if (player.getMainHandItem().getItem() instanceof MagicDevice) {
            return player.getMainHandItem();
        }
        if (player.getOffhandItem().getItem() instanceof MagicDevice) {
            return player.getOffhandItem();
        }
        return null;
    }

    private static int barLength(VisHandler vis, PrimalAspect aspect) {
        int capacity = vis.getCapacity(aspect);
        return capacity <= 0 ? 0 : Math.round(BAR_LENGTH * vis.getVis(aspect) / capacity);
    }

    private static void drawBar(GuiGraphics graphics, PrimalAspect aspect, int x, int y, int length) {
        ResourceLocation texture = aspect.visMeterTexture();
        if (texture != null) {
            graphics.blit(texture, x, y, 0, 0, length, BAR_WIDTH, BAR_TEXTURE_SIZE, BAR_TEXTURE_SIZE);
        }
    }

    private static void drawBarDown(GuiGraphics graphics, PrimalAspect aspect, int x, int y, int length) {
        ResourceLocation texture = aspect.visMeterTexture();
        if (texture != null) {
            graphics.blit(texture, x, y, 0, 0, BAR_WIDTH, length, BAR_TEXTURE_SIZE, BAR_TEXTURE_SIZE);
        }
    }

    private static String format(float amount) {
        return amount == Math.floor(amount) ? String.valueOf((int) amount) : String.format("%.1f", amount);
    }
}
