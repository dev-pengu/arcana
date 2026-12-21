package io.pengudev.arcana.common.item;

import io.pengudev.arcana.common.registry.ArcanaWandParts;
import io.pengudev.arcana.common.wand.DeviceData;
import io.pengudev.arcana.common.wand.DeviceVisHandler;
import io.pengudev.arcana.wand.Cap;
import io.pengudev.arcana.wand.Core;
import io.pengudev.arcana.wand.DeviceStats;
import io.pengudev.arcana.wand.DeviceType;
import io.pengudev.arcana.wand.Focus;
import io.pengudev.arcana.wand.MagicDevice;

import javax.annotation.ParametersAreNonnullByDefault;
import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ICapabilityProvider;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class CastingDeviceItem extends Item implements MagicDevice, CreativeTabVariants {

    private final DeviceType type;

    public CastingDeviceItem(Properties properties, DeviceType type) {
        super(properties.stacksTo(1));
        this.type = type;
    }

    @Override
    public DeviceType deviceType() {
        return type;
    }

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag tag) {
        return DeviceVisHandler.provider(stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        Core core = DeviceData.core(stack);
        Cap cap = DeviceData.cap(stack);
        if (core == null || cap == null) {
            return super.getName(stack);
        }
        return WandText.DEVICE_NAME.get(Component.translatable(cap.translationKey()),
                Component.translatable(core.translationKey()), Component.translatable(type.translationKey()));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        DeviceStats stats = DeviceData.stats(stack);
        if (stats == null) {
            tooltip.add(WandText.MISSING_PARTS.get().withStyle(ChatFormatting.RED));
            return;
        }
        tooltip.add(WandText.VIS_CAPACITY.get(stats.visCapacity()).withStyle(ChatFormatting.GRAY));
        if (canCastSpells()) {
            tooltip.add(WandText.COMPLEXITY.get(stats.complexity()).withStyle(ChatFormatting.GRAY));
            tooltip.add(WandText.DIFFICULTY.get(stats.difficulty()).withStyle(ChatFormatting.GRAY));
        }
        Focus focus = DeviceData.focus(stack);
        if (focus != null) {
            tooltip.add(WandText.FOCUS.get(Component.translatable(focus.translationKey()))
                    .withStyle(ChatFormatting.GRAY));
        }
        if (!canCraft()) {
            tooltip.add(WandText.CANT_CRAFT.get().withStyle(ChatFormatting.DARK_GRAY));
        }
        if (!canCastSpells()) {
            tooltip.add(WandText.CANT_CAST.get().withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    @Override
    public List<ItemStack> creativeTabStacks() {
        List<ItemStack> stacks = new ArrayList<>();
        for (Core core : ArcanaWandParts.cores()) {
            ArcanaWandParts.caps().stream()
                    .filter(cap -> cap.tier() == core.tier())
                    .findFirst()
                    .ifPresent(cap -> stacks.add(DeviceData.create(this, core, cap)));
        }
        return stacks;
    }
}
