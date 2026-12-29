package io.pengudev.arcana.common.item;

import io.pengudev.arcana.common.alchemy.AlchemyText;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EnchantedFilterItem extends Item {

    @Getter
    private final int efficiency;
    @Getter
    private final int speed;

    public EnchantedFilterItem(Properties properties, int efficiency, int speed) {
        super(properties);
        this.efficiency = efficiency;
        this.speed = speed;
    }

    public static int efficiencyOf(ItemStack stack) {
        return stack.getItem() instanceof EnchantedFilterItem filter ? filter.efficiency : 0;
    }

    public static int speedOf(ItemStack stack) {
        return stack.getItem() instanceof EnchantedFilterItem filter ? filter.speed : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        addLevel(tooltip, AlchemyText.FILTER_EFFICIENCY, efficiency);
        addLevel(tooltip, AlchemyText.FILTER_SPEED, speed);
    }

    private static void addLevel(List<Component> tooltip, AlchemyText text, int level) {
        if (level != 0) {
            tooltip.add(text.text((level > 0 ? "+" : "-").repeat(Math.abs(level)))
                    .withStyle(level > 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
    }
}
