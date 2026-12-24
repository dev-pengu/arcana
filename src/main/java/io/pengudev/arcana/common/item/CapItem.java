package io.pengudev.arcana.common.item;

import io.pengudev.arcana.wand.Cap;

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

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class CapItem extends Item {

    @Getter
    private final Cap cap;

    public CapItem(Properties properties, Cap cap) {
        super(properties);
        this.cap = cap;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(WandText.TIER.get(cap.tier()).withStyle(ChatFormatting.GRAY));
        tooltip.add(WandText.VIS_STORAGE.get(cap.visStorage()).withStyle(ChatFormatting.GRAY));
        tooltip.add(WandText.COMPLEXITY.get(cap.complexity()).withStyle(ChatFormatting.GRAY));
        WandText.addEffects(tooltip, cap.effects());
    }
}
