package io.pengudev.arcana.integration.jade;

import io.pengudev.arcana.common.block.CrucibleBlock;
import io.pengudev.arcana.common.blockentity.CrucibleBlockEntity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.material.Fluids;

import snownee.jade.api.Accessor;
import snownee.jade.api.fluid.JadeFluidObject;
import snownee.jade.api.view.ClientViewGroup;
import snownee.jade.api.view.FluidView;
import snownee.jade.api.view.IClientExtensionProvider;
import snownee.jade.api.view.IServerExtensionProvider;
import snownee.jade.api.view.ViewGroup;

import java.util.List;

public enum CrucibleWaterProvider implements IServerExtensionProvider<CrucibleBlockEntity, CompoundTag>,
        IClientExtensionProvider<CompoundTag, FluidView> {

    INSTANCE;

    @Override
    public List<ViewGroup<CompoundTag>> getGroups(ServerPlayer player, ServerLevel level,
                                                  CrucibleBlockEntity crucible, boolean showDetails) {
        int water = CrucibleBlock.waterMillibuckets(crucible.getBlockState());
        JadeFluidObject fluid = water > 0 ?
                JadeFluidObject.of(Fluids.WATER, water * JadeFluidObject.bucketVolume() / CrucibleBlock.CAPACITY_MB) :
                JadeFluidObject.empty();
        return List.of(new ViewGroup<>(List.of(FluidView.writeDefault(fluid, JadeFluidObject.bucketVolume()))));
    }

    @Override
    public List<ClientViewGroup<FluidView>> getClientGroups(Accessor<?> accessor,
                                                            List<ViewGroup<CompoundTag>> groups) {
        return ClientViewGroup.map(groups, FluidView::readDefault, null);
    }

    @Override
    public ResourceLocation getUid() {
        return JadeConfig.CRUCIBLE_WATER;
    }
}
