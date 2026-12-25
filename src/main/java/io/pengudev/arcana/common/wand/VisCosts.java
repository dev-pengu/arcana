package io.pengudev.arcana.common.wand;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.wand.DeviceProperties;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class VisCosts {

    /**
     * Returns the cost the device pays.
     *
     * @param holder   whose knowledge adds research effects; null for the device's own parts only
     * @param crafting whether it is spent on arcane crafting
     */
    public static AspectList discounted(ItemStack device, @Nullable Player holder, AspectList cost,
                                        boolean crafting) {
        if (cost.isEmpty()) {
            return cost;
        }
        float general = DeviceEffects.get(device, holder, DeviceProperties.VIS_COST);
        if (crafting) {
            general *= DeviceEffects.get(device, holder, DeviceProperties.CRAFTING_VIS_COST);
        }
        List<AspectStack> stacks = new ArrayList<>();
        for (AspectStack stack : cost) {
            float scale = general;
            if (stack.getAspect() instanceof PrimalAspect primal) {
                scale *= DeviceEffects.get(device, holder, DeviceProperties.primalCost(primal));
            }
            stacks.add(new AspectStack(stack.getAspect(), stack.getAmount() * scale));
        }
        return AspectList.of(stacks);
    }
}
