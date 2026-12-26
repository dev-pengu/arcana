package io.pengudev.arcana.integration.theoneprobe;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.alchemy.Crucible;
import io.pengudev.arcana.common.blockentity.CrucibleBlockEntity;
import io.pengudev.arcana.integration.probe.BlockProbe;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.ModList;

import mcjty.theoneprobe.api.CompoundText;
import mcjty.theoneprobe.api.ElementAlignment;
import mcjty.theoneprobe.api.IProbeHitData;
import mcjty.theoneprobe.api.IProbeInfo;
import mcjty.theoneprobe.api.IProbeInfoProvider;
import mcjty.theoneprobe.api.ITheOneProbe;
import mcjty.theoneprobe.api.ProbeMode;
import mcjty.theoneprobe.api.TextStyleClass;

import java.util.function.Function;

public class TheOneProbePlugin implements Function<ITheOneProbe, Void> {

    public static final String IMC_METHOD = "getTheOneProbe";

    @Override
    public Void apply(ITheOneProbe probe) {
        probe.registerProvider(new Provider());
        probe.registerBlockDisplayOverride(TheOneProbePlugin::showGoo);
        return null;
    }

    private static boolean showGoo(ProbeMode mode, IProbeInfo info, Player player, Level level, BlockState state,
                                   IProbeHitData data) {
        BlockHitResult goo = BlockProbe.gooAlong(level, player.getEyePosition(), data.getHitVec());
        if (goo == null) {
            return false;
        }
        BlockState gooState = level.getBlockState(goo.getBlockPos());
        info.text(gooState.getBlock().getName());
        for (BlockProbe.Line line : BlockProbe.stateLines(gooState)) {
            info.text(line.text());
        }
        String modName = ModList.get().getModContainerById(Constants.MOD_ID)
                .map(container -> container.getModInfo().getDisplayName()).orElse(Constants.MOD_ID);
        info.text(CompoundText.create().style(TextStyleClass.MODNAME).text(modName));
        return true;
    }

    private static final class Provider implements IProbeInfoProvider {

        private static final ResourceLocation ID = Constants.resource("block_info");

        @Override
        public ResourceLocation getID() {
            return ID;
        }

        @Override
        public void addProbeInfo(ProbeMode probeMode, IProbeInfo iProbeInfo, Player player, Level level,
                                 BlockState blockState, IProbeHitData iProbeHitData) {
            if (level.getBlockEntity(iProbeHitData.getPos()) instanceof CrucibleBlockEntity crucible) {
                int water = crucible.getWater();
                iProbeInfo.tankSimple(Crucible.WATER_CAPACITY,
                        water > 0 ? new FluidStack(Fluids.WATER, water) : FluidStack.EMPTY);
            }
            for (BlockProbe.Line line : BlockProbe.lines(level, iProbeHitData.getPos(), iProbeHitData.getSideHit(),
                    iProbeHitData.getHitVec())) {
                if (line.hasItem()) {
                    iProbeInfo.horizontal(iProbeInfo.defaultLayoutStyle().alignment(ElementAlignment.ALIGN_CENTER))
                            .item(line.item()).text(line.text());
                } else {
                    iProbeInfo.text(line.text());
                }
            }
        }
    }
}
