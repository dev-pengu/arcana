package io.pengudev.arcana.common.corruption;

import io.pengudev.arcana.client.corruption.ClientCorruption;
import io.pengudev.arcana.corruption.CorruptionType;
import io.pengudev.arcana.module.CorruptionAPI;
import io.pengudev.arcana.server.corruption.CorruptionManager;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** Implementation of the corruption API module. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CorruptionApiImpl implements CorruptionAPI {

    public static final CorruptionApiImpl INSTANCE = new CorruptionApiImpl();

    private static PlayerCorruption of(Player player) {
        if (player.level().isClientSide && player.isLocalPlayer()) {
            return ClientCorruption.get();
        }
        return new PlayerCorruption();
    }

    @Override
    public int get(Player player, CorruptionType type) {
        return player instanceof ServerPlayer serverPlayer ? CorruptionManager.get(serverPlayer, type) :
                of(player).get(type);
    }

    @Override
    public int total(Player player) {
        return player instanceof ServerPlayer serverPlayer ? CorruptionManager.total(serverPlayer) :
                of(player).total();
    }

    @Override
    public int add(ServerPlayer player, CorruptionType type, int amount) {
        return CorruptionManager.add(player, type, amount);
    }

    @Override
    public int remove(ServerPlayer player, CorruptionType type, int amount) {
        return CorruptionManager.remove(player, type, amount);
    }

    @Override
    public void set(ServerPlayer player, CorruptionType type, int amount) {
        CorruptionManager.set(player, type, amount);
    }
}
