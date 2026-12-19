package io.pengudev.arcana.common.research;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.client.research.ClientScans;
import io.pengudev.arcana.module.ScanAPI;
import io.pengudev.arcana.research.ScanTarget;
import io.pengudev.arcana.server.research.ScanManager;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Set;

/** Implementation of the scanning API module. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ScanApiImpl implements ScanAPI {

    public static final ScanApiImpl INSTANCE = new ScanApiImpl();

    @Override
    public boolean hasScanned(Player player, ScanTarget target) {
        return getScans(player).contains(target);
    }

    @Override
    public Set<ScanTarget> getScans(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return ScanManager.scans(serverPlayer);
        }
        if (player.level().isClientSide && player.isLocalPlayer()) {
            return ClientScans.scans();
        }
        return Set.of();
    }

    @Override
    public AspectList getPoints(ScanTarget target) {
        return ScanManager.pointsFor(target);
    }

    @Override
    public ScanResult scan(ServerPlayer player, ScanTarget target) {
        return ScanManager.scan(player, target);
    }

    @Override
    public boolean forget(ServerPlayer player, ScanTarget target) {
        return ScanManager.forget(player, target);
    }

    @Override
    public int forgetAll(ServerPlayer player) {
        return ScanManager.forgetAll(player);
    }
}
