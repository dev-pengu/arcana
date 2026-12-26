package io.pengudev.arcana.integration.jade;

import io.pengudev.arcana.common.block.ArcaneCraftingTableBlock;
import io.pengudev.arcana.common.block.ResearchTableBlock;
import io.pengudev.arcana.common.block.TaintedGooBlock;
import io.pengudev.arcana.common.blockentity.ArcaneCraftingTableBlockEntity;
import io.pengudev.arcana.common.blockentity.CrucibleBlockEntity;
import io.pengudev.arcana.common.blockentity.ResearchTableBlockEntity;

import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

@WailaPlugin
public class ArcanaJadePlugin implements IWailaPlugin {

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerFluidStorage(CrucibleWaterProvider.INSTANCE, CrucibleBlockEntity.class);
        registration.registerBlockDataProvider(TableContentsProvider.INSTANCE, ArcaneCraftingTableBlockEntity.class);
        registration.registerBlockDataProvider(TableContentsProvider.INSTANCE, ResearchTableBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerFluidStorageClient(CrucibleWaterProvider.INSTANCE);
        registration.registerBlockComponent(TaintedGooComponent.INSTANCE, TaintedGooBlock.class);
        registration.registerBlockComponent(TableContentsProvider.INSTANCE, ArcaneCraftingTableBlock.class);
        registration.registerBlockComponent(TableContentsProvider.INSTANCE, ResearchTableBlock.class);
        registration.addRayTraceCallback(
                (hit, accessor, original) -> TaintedGooComponent.rayTrace(registration, hit, accessor));
        registration.addRayTraceCallback(
                (hit, accessor, original) -> TableContentsProvider.towardsMainHalf(registration, accessor));
    }
}
