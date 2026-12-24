package io.pengudev.arcana.integration.curios;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.function.Predicate;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CuriosCompat {

    public static boolean isEquipped(LivingEntity entity, Predicate<ItemStack> predicate) {
        return CuriosApi.getCuriosInventory(entity).resolve().map(curios -> curios.isEquipped(predicate))
                .orElse(false);
    }
}
