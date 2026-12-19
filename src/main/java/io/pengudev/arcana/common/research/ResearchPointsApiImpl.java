package io.pengudev.arcana.common.research;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.client.research.ClientResearchPoints;
import io.pengudev.arcana.module.ResearchPointsAPI;
import io.pengudev.arcana.server.research.ResearchPointsManager;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Implementation of the research points API module. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ResearchPointsApiImpl implements ResearchPointsAPI {

    public static final ResearchPointsApiImpl INSTANCE = new ResearchPointsApiImpl();

    static Map<ResourceLocation, Integer> pointsOf(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return ResearchPointsManager.points(serverPlayer);
        }
        if (player.level().isClientSide && player.isLocalPlayer()) {
            return ClientResearchPoints.points();
        }
        return Map.of();
    }

    @Override
    public int getPoints(Player player, Aspect aspect) {
        ResourceLocation id = aspect.id();
        return id == null ? 0 : pointsOf(player).getOrDefault(id, 0);
    }

    @Override
    public Map<Aspect, Integer> getAllPoints(Player player) {
        Map<ResourceLocation, Integer> points = pointsOf(player);
        Map<Aspect, Integer> all = new LinkedHashMap<>();
        for (Aspect aspect : ArcanaAPI.get().aspect().getWithoutEmpty()) {
            int amount = points.getOrDefault(aspect.id(), 0);
            if (amount > 0) {
                all.put(aspect, amount);
            }
        }
        return all;
    }

    @Override
    public boolean canAfford(Player player, AspectList cost) {
        return ResearchPointsManager.canAfford(pointsOf(player), cost);
    }

    @Override
    public boolean isDiscovered(Player player, Aspect aspect) {
        if (aspect instanceof PrimalAspect) {
            return true;
        }
        ResourceLocation id = aspect.id();
        if (id == null) {
            return false;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            return ResearchPointsManager.isDiscovered(serverPlayer, aspect);
        }
        return player.level().isClientSide && player.isLocalPlayer() && ClientResearchPoints.discovered().contains(id);
    }

    @Override
    public boolean canDiscover(ServerPlayer player, Aspect aspect) {
        return ResearchPointsManager.canDiscover(player, aspect);
    }

    @Override
    public List<Aspect> getDiscovered(Player player) {
        List<Aspect> all = new ArrayList<>();
        for (Aspect aspect : ArcanaAPI.get().aspect().getWithoutEmpty()) {
            if (isDiscovered(player, aspect)) {
                all.add(aspect);
            }
        }
        return all;
    }

    @Override
    public boolean discover(ServerPlayer player, Aspect aspect) {
        return ResearchPointsManager.discover(player, aspect);
    }

    @Override
    public boolean forgetDiscovery(ServerPlayer player, Aspect aspect) {
        return ResearchPointsManager.forget(player, aspect);
    }

    @Override
    public int forgetAllDiscoveries(ServerPlayer player) {
        return ResearchPointsManager.forgetAll(player);
    }

    @Override
    public int addPoints(ServerPlayer player, Aspect aspect, int amount) {
        return ResearchPointsManager.add(player, aspect, amount);
    }

    @Override
    public void addPoints(ServerPlayer player, AspectList points) {
        ResearchPointsManager.add(player, points);
    }

    @Override
    public int removePoints(ServerPlayer player, Aspect aspect, int amount) {
        return ResearchPointsManager.remove(player, aspect, amount);
    }

    @Override
    public void setPoints(ServerPlayer player, Aspect aspect, int amount) {
        ResearchPointsManager.set(player, aspect, amount);
    }

    @Override
    public boolean spend(ServerPlayer player, AspectList cost) {
        return ResearchPointsManager.spend(player, cost);
    }

    @Override
    public CombineResult combine(ServerPlayer player, Aspect first, Aspect second, int count) {
        return ResearchPointsManager.combine(player, first, second, count);
    }

    @Override
    public boolean giveStartingPoints(ServerPlayer player) {
        return ResearchPointsManager.giveStartingPoints(player);
    }

    @Override
    public int resetPoints(ServerPlayer player) {
        return ResearchPointsManager.reset(player);
    }
}
