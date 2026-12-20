package io.pengudev.arcana.common.research;

import io.pengudev.arcana.ArcanaMod;
import io.pengudev.arcana.event.RegisterScanPartsEvent;
import io.pengudev.arcana.research.ScanPartProvider;
import io.pengudev.arcana.research.ScanTarget;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.fml.ModLoader;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * What scanning something scans: for an item stack, its item and then its parts, found by the
 * {@link ScanPartProvider}s. Arcana's own providers give the potion type a stack carries and its
 * enchantments, stored in a book or applied.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ScanTargets {

    public static final ScanPartProvider POTION = (stack, parts) -> {
        var potion = PotionUtils.getPotion(stack);
        if (potion != Potions.EMPTY) {
            parts.accept(ScanTarget.of(potion));
        }
    };

    public static final ScanPartProvider ENCHANTMENTS = (stack, parts) -> EnchantmentHelper.getEnchantments(stack)
            .keySet().forEach(enchantment -> parts.accept(ScanTarget.of(enchantment)));

    private static final List<ScanPartProvider> providers = new CopyOnWriteArrayList<>(List.of(POTION, ENCHANTMENTS));

    /** Lets other mods register their providers. Called once, during common setup. */
    public static void postRegisterEvent() {
        ModLoader.get().postEventWrapContainerInModOrder(new RegisterScanPartsEvent(providers::add));
    }

    public static List<ScanTarget> of(ItemStack stack) {
        if (stack.isEmpty()) {
            return List.of();
        }
        Set<ScanTarget> targets = new LinkedHashSet<>();
        targets.add(ScanTarget.of(stack));
        for (ScanPartProvider provider : providers) {
            try {
                provider.addParts(stack, targets::add);
            } catch (RuntimeException e) {
                ArcanaMod.log().debug("A scan part provider failed on {}", stack, e);
            }
        }
        return new ArrayList<>(targets);
    }

    public static List<ScanTarget> parts(ItemStack stack) {
        List<ScanTarget> targets = of(stack);
        return targets.isEmpty() ? targets : targets.subList(1, targets.size());
    }

    public static List<ScanTarget> of(Entity entity) {
        return entity instanceof ItemEntity item ? of(item.getItem()) : List.of(ScanTarget.of(entity));
    }
}
