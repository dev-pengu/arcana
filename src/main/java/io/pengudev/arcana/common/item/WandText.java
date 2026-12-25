package io.pengudev.arcana.common.item;

import io.pengudev.arcana.common.LocalizationText;
import io.pengudev.arcana.wand.DeviceEffect;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import lombok.Getter;

import java.util.List;
import java.util.Locale;

/** Text for casting devices and their parts, with English text for datagen. */
public enum WandText implements LocalizationText {

    /** A device's name. Arguments: its cap, its core, the kind of device. E.g. "Gold Capped Greatwood Wand". */
    DEVICE_NAME("%1$s Capped %2$s %3$s"),
    /** Argument: vis of each primal the device holds. */
    VIS_CAPACITY("Vis capacity: %s"),
    /** Argument: the device's or cap's complexity. */
    COMPLEXITY("Complexity: %s"),
    /** Argument: the device's or core's difficulty. */
    DIFFICULTY("Difficulty: %s"),
    /** Argument: vis a part adds to a device. */
    VIS_STORAGE("Vis storage: %s"),
    /** Argument: the part's tier. */
    TIER("Tier %s"),
    /** Argument: the focus's name. */
    FOCUS("Focus: %s"),
    /** A line of the vis meter while sneaking. Arguments: the aspect, how much the device holds, its capacity. */
    VIS_AMOUNT("%s: %s / %s"),
    /** On a device that can't be used in the arcane workbench. */
    CANT_CRAFT("Can't be used for arcane crafting"),
    /** On a device that can't cast spells. */
    CANT_CAST("Can't cast spells"),
    /** Shown when a device lacks the vis to assemble a multiblock. Argument: what the multiblock makes. */
    NOT_ENOUGH_VIS_TO_ASSEMBLE("Not enough vis to assemble %s"),
    /** A primal hex's tooltip at the arcane crafting table. Arguments: the primal, the vis the recipe costs. */
    ARCANE_COST("%1$s: %2$s vis"),
    /** Under {@link #ARCANE_COST}. Argument: how much of the primal the device holds. */
    ARCANE_DEVICE_HOLDS("The device holds %s"),
    /** Under {@link #ARCANE_COST} when the device slot is empty. */
    ARCANE_NO_DEVICE("Place a wand or scepter in the device slot"),
    /** Under the faded result of an arcane recipe the device can't pay for. */
    ARCANE_NOT_ENOUGH_VIS("Not enough vis"),
    /** Under {@link #ARCANE_COST} when the device's discounts lower it: the full cost. */
    ARCANE_DISCOUNTED("%s before discounts"),
    /** On a device whose core or cap is missing or no longer registered. */
    MISSING_PARTS("Missing its core or cap"),
    ;

    @Getter
    private final String englishText;

    WandText(String englishText) {
        this.englishText = englishText;
    }

    public String getTranslationKey() {
        return "arcana.wand." + name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent get(Object... args) {
        return Component.translatable(getTranslationKey(), args);
    }

    /** Adds a line for each bonus effect of a device or part to its tooltip. */
    public static void addEffects(List<Component> tooltip, List<DeviceEffect> effects) {
        for (DeviceEffect effect : effects) {
            tooltip.add(Component.literal(" ").append(Component.translatable(effect.translationKey()))
                    .withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
