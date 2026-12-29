package io.pengudev.arcana.client.gui;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.alchemy.AlchemyText;
import io.pengudev.arcana.common.blockentity.AlembicBlockEntity;
import io.pengudev.arcana.common.blockentity.AspectCrystallizerBlockEntity;
import io.pengudev.arcana.common.blockentity.AuraNodeBlockEntity;
import io.pengudev.arcana.common.blockentity.CrucibleBlockEntity;
import io.pengudev.arcana.common.blockentity.EssentiaPipeBlockEntity;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;
import io.pengudev.arcana.common.item.ScanTargeting;
import io.pengudev.arcana.common.item.ScannerItem;
import io.pengudev.arcana.common.item.ScannerText;
import io.pengudev.arcana.common.node.NodeSight;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.AlchemyConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.client.gui.overlay.ForgeGui;

import org.jetbrains.annotations.Nullable;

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
            if (minecraft.hitResult instanceof BlockHitResult hit && minecraft.level != null) {
                renderContents(graphics, minecraft, minecraft.level.getBlockEntity(hit.getBlockPos()), width / 2,
                        height / 2);
            }
            return;
        }
        ScannerOverlay.renderNode(graphics, minecraft.font, node, ScanTargeting.nodeName(node), width / 2,
                height / 2);
    }

    private static void renderContents(GuiGraphics graphics, Minecraft minecraft, @Nullable BlockEntity looked,
                                       int centreX, int centreY) {
        Component name;
        AspectList contents;
        if (looked instanceof CrucibleBlockEntity crucible && !crucible.getAspects().isEmpty()) {
            name = crucible.getBlockState().getBlock().getName();
            contents = crucible.getAspects();
        } else if (looked instanceof JarBlockEntity jar && !jar.isEmpty()) {
            name = jar.getBlockState().getBlock().getName();
            contents = AspectList.of(new AspectStack(jar.getAspect(), jar.getAmount()));
        } else if (looked instanceof AlembicBlockEntity alembic && !alembic.isEmpty()) {
            name = alembic.getBlockState().getBlock().getName();
            contents = AspectList.of(new AspectStack(alembic.getAspect(), alembic.getAmount()));
        } else if (looked instanceof AspectCrystallizerBlockEntity crystallizer &&
                (!crystallizer.isEmpty() || AspectCrystallizerBlockEntity.isCatalyst(crystallizer.getItem()))) {
                    renderCrystallizer(graphics, minecraft, crystallizer, centreX, centreY);
                    return;
                } else
            if (looked instanceof EssentiaPipeBlockEntity pipe && pipe.isClogged() && !pipe.isEmpty()) {
                name = ScannerText.PIPE_CLOGGED.get();
                contents = AspectList.of(new AspectStack(pipe.getAspect(), pipe.getAmount()));
            } else {
                return;
            }
        ScannerOverlay.renderAspects(graphics, minecraft.font, name, contents, centreX, centreY);
    }

    private static void renderCrystallizer(GuiGraphics graphics, Minecraft minecraft,
                                           AspectCrystallizerBlockEntity crystallizer, int centreX, int centreY) {
        AspectList contents = crystallizer.isEmpty() ? AspectList.EMPTY :
                AspectList.of(new AspectStack(crystallizer.getAspect(), crystallizer.getAmount()));
        int under = ScannerOverlay.renderAspects(graphics, minecraft.font,
                crystallizer.getBlockState().getBlock().getName(), contents, centreX, centreY);
        if (!AspectCrystallizerBlockEntity.isCatalyst(crystallizer.getItem())) {
            return;
        }
        Component line = crystallizer.isWaiting() ?
                AlchemyText.CRYSTALLIZER_WAITING.text(ConfigModules.get(AlchemyConfig.class).crystallizerEssentia) :
                AlchemyText.CRYSTALLIZER_PROGRESS.text(Math.round(crystallizer.progressFraction() * 100));
        ScannerOverlay.renderLineUnder(graphics, minecraft.font, line, centreX, under);
    }
}
