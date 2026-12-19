package io.pengudev.arcana.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ScribingToolsItem extends Item {

    public static final int CAPACITY = 100;

    public ScribingToolsItem(Properties properties) {
        super(properties.durability(CAPACITY));
    }

    public static int ink(ItemStack stack) {
        if (!(stack.getItem() instanceof ScribingToolsItem)) {
            return 0;
        }
        return stack.getMaxDamage() - stack.getDamageValue();
    }

    public static boolean useInk(ItemStack stack, int amount) {
        if (ink(stack) < amount) {
            return false;
        }
        stack.setDamageValue(stack.getDamageValue() + amount);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ScribingText.INK.get(ink(stack), stack.getMaxDamage()).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return false;
    }
}
