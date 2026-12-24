package io.pengudev.arcana.common.node;

import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.VisConfig;
import io.pengudev.arcana.node.AuraNode;

import net.minecraft.world.item.ItemStack;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class NodeEssence {

    public static List<ItemStack> drops(AuraNode node) {
        int perEssence = Math.max(1, ConfigModules.get(VisConfig.class).nodeVisPerEssence);
        List<ItemStack> drops = new ArrayList<>();
        for (AspectStack aspect : node.getVis()) {
            int count = (int) Math.floor(aspect.getAmount() / perEssence);
            ItemStack essence = ArcanaItems.ESSENCE.get().of(aspect.getAspect());
            while (count > 0) {
                ItemStack stack = essence.copyWithCount(Math.min(count, essence.getMaxStackSize()));
                drops.add(stack);
                count -= stack.getCount();
            }
        }
        return drops;
    }
}
