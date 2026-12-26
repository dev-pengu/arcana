package io.pengudev.arcana.integration.jade;

import io.pengudev.arcana.integration.probe.BlockProbe;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;
import snownee.jade.api.Accessor;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.config.IWailaConfig;

public enum TaintedGooComponent implements IBlockComponentProvider {

    INSTANCE;

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        for (BlockProbe.Line line : BlockProbe.stateLines(accessor.getBlockState())) {
            tooltip.add(line.text());
        }
    }

    @Override
    public ResourceLocation getUid() {
        return JadeConfig.TAINTED_GOO;
    }

    static @Nullable Accessor<?> rayTrace(IWailaClientRegistration registration, @Nullable HitResult hit,
                                          @Nullable Accessor<?> accessor) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null ||
                !IWailaConfig.get().getPlugin().get(JadeConfig.TAINTED_GOO)) {
            return accessor;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 end = hit != null && hit.getType() != HitResult.Type.MISS ? hit.getLocation() :
                eye.add(player.getViewVector(1.0F).scale(player.getBlockReach()));
        BlockHitResult goo = BlockProbe.gooAlong(minecraft.level, eye, end);
        if (goo == null) {
            return accessor;
        }
        return registration.blockAccessor()
                .level(minecraft.level)
                .player(player)
                .blockState(minecraft.level.getBlockState(goo.getBlockPos()))
                .hit(goo)
                .serverConnected(accessor != null && accessor.isServerConnected())
                .showDetails(accessor != null ? accessor.showDetails() : player.isShiftKeyDown())
                .build();
    }
}
