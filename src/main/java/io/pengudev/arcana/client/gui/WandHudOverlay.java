package io.pengudev.arcana.client.gui;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.common.item.WandText;
import io.pengudev.arcana.common.recipe.arcane.ArcaneCrafting;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.wand.DeviceData;
import io.pengudev.arcana.common.wand.VisCosts;
import io.pengudev.arcana.vis.VisHandler;
import io.pengudev.arcana.wand.Core;
import io.pengudev.arcana.wand.MagicDevice;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.gui.overlay.ForgeGui;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * While the player holds a casting device, shows how much vis it holds in the top left: the frame of its
 * core's {@linkplain Core#hud() vis meter}, with a bar for each of Arcana's six primals filled to how full
 * it is. Each bar fills from the end nearest the core: air, chaos and earth fill their
 * tubes under the frame's box downwards, fire, order and water fill theirs beside it rightwards. While sneaking, the
 * amounts are written out beside it too, and the player's vis discount with the device, from it and their worn
 * gear, under it.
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
    private static final int DISCOUNT_Y = Y + FRAME_SIZE + 2;
    private static final int DISCOUNT_COLOR = 0xFF55FFFF;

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
            renderDiscounts(graphics, font, player, device, y);
        }
    }

    /**
     * Writes the player's vis discount with the device under the frame: one line, and one for arcane crafting if it
     * gets more, when every primal has the same; otherwise a line for each primal.
     */
    private static void renderDiscounts(GuiGraphics graphics, Font font, LocalPlayer player, ItemStack device, int y) {
        List<PrimalAspect> primals = ArcaneCrafting.PRIMALS.get();
        AspectList one = AspectList.of(primals.stream().map(primal -> new AspectStack(primal, 1)).toList());
        AspectList spending = VisCosts.discounted(device, player, one, false);
        // Only devices that can craft get the arcane crafting discount.
        AspectList crafting = device.getItem() instanceof MagicDevice magic && magic.canCraft() ?
                VisCosts.discounted(device, player, one, true) : spending;
        List<Component> lines = new ArrayList<>();
        boolean same = primals.stream().allMatch(primal -> percent(spending, primal).equals(
                percent(spending, primals.get(0))) &&
                percent(crafting, primal).equals(
                        percent(crafting, primals.get(0))));
        if (same) {
            String general = percent(spending, primals.get(0));
            String craft = percent(crafting, primals.get(0));
            lines.add(WandText.HUD_VIS_DISCOUNT.get(general));
            if (!craft.equals(general)) {
                lines.add(WandText.HUD_CRAFTING_DISCOUNT.get(craft));
            }
        } else {
            lines.add(WandText.HUD_VIS_DISCOUNT_BY_PRIMAL.get());
            for (PrimalAspect primal : primals) {
                String general = percent(spending, primal);
                String craft = percent(crafting, primal);
                lines.add(craft.equals(general) ?
                        WandText.HUD_PRIMAL_DISCOUNT.get(primal.getDescription(), general) :
                        WandText.HUD_PRIMAL_CRAFTING_DISCOUNT.get(primal.getDescription(), general, craft));
            }
        }
        for (Component line : lines) {
            graphics.drawString(font, line, TEXT_X, y, DISCOUNT_COLOR, true);
            y += TEXT_LINE;
        }
    }

    /** How much of a cost of 1 the discount took off, as a percentage, e.g. "12.5". */
    private static String percent(AspectList discounted, PrimalAspect primal) {
        return format(Math.round((1 - discounted.get(primal)) * 1000) / 10F);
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
