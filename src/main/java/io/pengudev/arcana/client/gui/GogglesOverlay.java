package io.pengudev.arcana.client.gui;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.blockentity.AuraNodeBlockEntity;
import io.pengudev.arcana.common.blockentity.CrucibleBlockEntity;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;
import io.pengudev.arcana.common.item.ScanTargeting;
import io.pengudev.arcana.common.item.ScannerItem;
import io.pengudev.arcana.common.node.NodeSight;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.client.gui.overlay.ForgeGui;

public final class GogglesOverlay {

    public static final String ID = "goggles_node";

    private GogglesOverlay() {}

    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || !NodeSight.wearsRevealer(player) ||
                ScannerItem.isScanning(player.getUseItem(), player)) {
            return;
        }
        AuraNodeBlockEntity node = NodeSight.lookedAt(player, ScanTargeting.RANGE);
        if (node == null) {
            if (minecraft.hitResult instanceof BlockHitResult hit && minecraft.level != null &&
                    minecraft.level.getBlockEntity(hit.getBlockPos()) instanceof CrucibleBlockEntity crucible &&
                    !crucible.getAspects().isEmpty()) {
                ScannerOverlay.renderAspects(graphics, minecraft.font, crucible.getBlockState().getBlock().getName(),
                        crucible.getAspects(), width / 2, height / 2);
            } else if (minecraft.hitResult instanceof BlockHitResult hit && minecraft.level != null &&
                    minecraft.level.getBlockEntity(hit.getBlockPos()) instanceof JarBlockEntity jar &&
                    !jar.isEmpty()) {
                        ScannerOverlay.renderAspects(graphics, minecraft.font, jar.getBlockState().getBlock().getName(),
                                AspectList.of(new AspectStack(jar.getAspect(), jar.getAmount())), width / 2,
                                height / 2);
                    }
            return;
        }
        ScannerOverlay.renderNode(graphics, minecraft.font, node, ScanTargeting.nodeName(node), width / 2,
                height / 2);
    }
}
