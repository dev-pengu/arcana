package io.pengudev.arcana.common.wand;

import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.common.registry.ArcanaMobEffects;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.TaintConfig;
import io.pengudev.arcana.config.module.VisConfig;
import io.pengudev.arcana.vis.VisDiscount;
import io.pengudev.arcana.wand.DeviceProperties;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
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
     * @param holder   whose knowledge adds research effects, and whose worn gear adds its discounts; null for the
     *                 device's own parts only
     * @param crafting whether it is spent on arcane crafting; anything else is casting, which costs more with flux
     *                 flu
     */
    public static AspectList discounted(ItemStack device, @Nullable Player holder, AspectList cost,
                                        boolean crafting) {
        if (cost.isEmpty()) {
            return cost;
        }
        VisDiscount general = DeviceEffects.get(device, holder, DeviceProperties.VIS_DISCOUNT);
        if (crafting) {
            general = general.and(DeviceEffects.get(device, holder, DeviceProperties.CRAFTING_VIS_DISCOUNT));
        }
        float floor = (float) ConfigModules.get(VisConfig.class).minimumVisCost;
        float illness = crafting ? 1 : fluxFluScale(holder);
        List<AspectStack> stacks = new ArrayList<>();
        for (AspectStack stack : cost) {
            VisDiscount discount = general;
            if (stack.getAspect() instanceof PrimalAspect primal) {
                discount = discount.and(DeviceEffects.get(device, holder, DeviceProperties.primalDiscount(primal)));
                if (holder != null) {
                    discount = discount.and(WornDiscounts.get(holder, primal));
                }
            }
            stacks.add(new AspectStack(stack.getAspect(), stack.getAmount() * discount.scale(floor) * illness));
        }
        return AspectList.of(stacks);
    }

    public static float fluxFluScale(@Nullable LivingEntity caster) {
        MobEffectInstance fluxFlu = caster == null ? null : caster.getEffect(ArcanaMobEffects.FLUX_FLU.get());
        if (fluxFlu == null) {
            return 1;
        }
        return 1 + (float) ConfigModules.get(TaintConfig.class).fluxFluCostPerLevel * (fluxFlu.getAmplifier() + 1);
    }
}
