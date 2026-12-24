package io.pengudev.arcana.common.item;

import io.pengudev.arcana.wand.Core;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CoreItem extends Item {

    /** The sizes of core, by how many wand cores they're made from. */
    public enum Kind {

        WAND(1, "wand_core", "Wand Core"),
        STAFF(2, "staff_core", "Staff Core");

        @Getter
        private final int size;
        @Getter
        private final String suffix;
        @Getter
        private final String englishName;

        Kind(int size, String suffix, String englishName) {
            this.size = size;
            this.suffix = suffix;
            this.englishName = englishName;
        }
    }

    @Getter
    private final Core core;
    @Getter
    private final Kind kind;

    public CoreItem(Properties properties, Core core, Kind kind) {
        super(properties);
        this.core = core;
        this.kind = kind;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(WandText.TIER.get(core.tier()).withStyle(ChatFormatting.GRAY));
        tooltip.add(WandText.VIS_STORAGE.get(core.visStorage()).withStyle(ChatFormatting.GRAY));
        tooltip.add(WandText.DIFFICULTY.get(core.difficulty()).withStyle(ChatFormatting.GRAY));
        WandText.addEffects(tooltip, core.effects());
    }
}
