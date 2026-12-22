package io.pengudev.arcana.common.aspect;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.aspect.entity.EntityAspects;
import io.pengudev.arcana.common.aspect.item.ItemAspects;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.module.ScanAPI;
import io.pengudev.arcana.research.ScanTarget;

import net.minecraft.core.registries.BuiltInRegistries;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** The aspects of each kind of {@link ScanTarget}, from the tables that hold them. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class TargetAspects {

    /**
     * The aspects of a target: for an item, its item's own, without the parts of any stack. A player's
     * random aspects aren't included.
     */
    public static AspectList of(ScanTarget target) {
        return switch (target.type()) {
            case ITEM -> BuiltInRegistries.ITEM.getOptional(target.id()).map(ItemAspects::get)
                    .orElse(AspectList.EMPTY);
            case ENTITY -> BuiltInRegistries.ENTITY_TYPE.getOptional(target.id()).map(EntityAspects::get)
                    .orElse(AspectList.EMPTY);
            case PLAYER -> AspectList.of(new AspectStack(ArcanaAspects.HUMAN, ScanAPI.PLAYER_HUMAN_POINTS));
            case BLOCK -> lookup(AspectTables.BLOCKS, target);
            case POTION -> lookup(AspectTables.POTIONS, target);
            case ENCHANTMENT -> lookup(AspectTables.ENCHANTMENTS, target);
            // A node's aspects are the node's own, not data; scanning one gives points from the node itself.
            case NODE -> AspectList.EMPTY;
        };
    }

    private static <T> AspectList lookup(RegistryAspects<T> table, ScanTarget target) {
        return table.registry().getOptional(target.id()).map(table::get).orElse(AspectList.EMPTY);
    }
}
