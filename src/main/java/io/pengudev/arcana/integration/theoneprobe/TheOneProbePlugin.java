package io.pengudev.arcana.integration.theoneprobe;

import io.pengudev.arcana.Constants;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import mcjty.theoneprobe.api.IProbeHitData;
import mcjty.theoneprobe.api.IProbeInfo;
import mcjty.theoneprobe.api.IProbeInfoProvider;
import mcjty.theoneprobe.api.ITheOneProbe;
import mcjty.theoneprobe.api.ProbeMode;

import java.util.function.Function;

public class TheOneProbePlugin implements Function<ITheOneProbe, Void> {

    public static final String IMC_METHOD = "getTheOneProbe";

    @Override
    public Void apply(ITheOneProbe probe) {
        probe.registerProvider(new Provider());
        return null;
    }

    private static final class Provider implements IProbeInfoProvider {

        private static final ResourceLocation ID = Constants.resource("block_info");

        @Override
        public ResourceLocation getID() {
            return ID;
        }

        @Override
        public void addProbeInfo(ProbeMode probeMode, IProbeInfo iProbeInfo, Player player, Level level,
                                 BlockState blockState, IProbeHitData iProbeHitData) {}
    }
}
