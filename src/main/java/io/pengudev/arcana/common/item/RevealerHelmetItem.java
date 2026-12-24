package io.pengudev.arcana.common.item;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.node.NodeRevealer;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class RevealerHelmetItem extends ArmorItem implements NodeRevealer {

    private final String wornTexture;

    public RevealerHelmetItem(Properties properties, String wornTexture) {
        super(Material.REVEALER, Type.HELMET, properties);
        this.wornTexture = wornTexture;
    }

    @Override
    public @Nullable String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return wornTexture;
    }

    private enum Material implements ArmorMaterial {

        REVEALER;

        @Override
        public int getDurabilityForType(Type type) {
            return 350;
        }

        @Override
        public int getDefenseForType(Type type) {
            return 2;
        }

        @Override
        public int getEnchantmentValue() {
            return 15;
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_GOLD;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(Items.LEATHER);
        }

        @Override
        public String getName() {
            return Constants.MOD_ID + ":revealer";
        }

        @Override
        public float getToughness() {
            return 0;
        }

        @Override
        public float getKnockbackResistance() {
            return 0;
        }
    }
}
