package io.pengudev.arcana.common.recipe;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.research.Knowledge;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.List;

/** The knowledge check shared by Arcana's recipes that are locked behind knowledge. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RecipeKnowledge {

    public static boolean knowsAll(Player player, List<ResourceLocation> knowledge) {
        for (ResourceLocation id : knowledge) {
            Knowledge loaded = ArcanaAPI.get().knowledge().get(id);
            if (loaded == null || !ArcanaAPI.get().knowledge().hasUnlocked(player, loaded)) {
                return false;
            }
        }
        return true;
    }
}
