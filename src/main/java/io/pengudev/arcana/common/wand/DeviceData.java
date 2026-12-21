package io.pengudev.arcana.common.wand;

import io.pengudev.arcana.common.registry.ArcanaWandParts;
import io.pengudev.arcana.wand.Cap;
import io.pengudev.arcana.wand.Core;
import io.pengudev.arcana.wand.DeviceStats;
import io.pengudev.arcana.wand.Focus;
import io.pengudev.arcana.wand.MagicDevice;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

/**
 * Reads and writes the parts a casting device is made from, kept in its stack's tag as part ids:
 * {@code {core: "arcana:greatwood", cap: "arcana:gold", focus: "arcana:wand_focus"}}.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DeviceData {

    private static final String CORE = "core";
    private static final String CAP = "cap";
    private static final String FOCUS = "focus";

    public static @Nullable ResourceLocation coreId(ItemStack device) {
        return id(device, CORE);
    }

    public static @Nullable ResourceLocation capId(ItemStack device) {
        return id(device, CAP);
    }

    public static @Nullable ResourceLocation focusId(ItemStack device) {
        return id(device, FOCUS);
    }

    public static @Nullable Core core(ItemStack device) {
        ResourceLocation id = coreId(device);
        return id == null ? null : ArcanaWandParts.core(id);
    }

    public static @Nullable Cap cap(ItemStack device) {
        ResourceLocation id = capId(device);
        return id == null ? null : ArcanaWandParts.cap(id);
    }

    public static @Nullable Focus focus(ItemStack device) {
        ResourceLocation id = focusId(device);
        return id == null ? null : ArcanaWandParts.focus(id);
    }

    public static @Nullable DeviceStats stats(ItemStack device) {
        Core core = core(device);
        Cap cap = cap(device);
        if (!(device.getItem() instanceof MagicDevice item) || core == null || cap == null) {
            return null;
        }
        return item.deviceType().stats(core, cap);
    }

    public static ItemStack create(MagicDevice device, Core core, Cap cap) {
        if (!(device instanceof net.minecraft.world.item.Item item)) {
            throw new IllegalArgumentException("Device " + device + " isn't an item");
        }
        if (!core.accepts(cap)) {
            throw new IllegalArgumentException("Core " + core.id() + " (tier " + core.tier() + ") can't take cap " +
                    cap.id() + " (tier " + cap.tier() + ")");
        }
        ItemStack stack = new ItemStack(item);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(CORE, core.id().toString());
        tag.putString(CAP, cap.id().toString());
        return stack;
    }

    public static void setFocus(ItemStack device, @Nullable Focus focus) {
        if (!(device.getItem() instanceof MagicDevice item)) {
            throw new IllegalArgumentException(device + " isn't a casting device");
        }
        if (focus == null) {
            CompoundTag tag = device.getTag();
            if (tag != null) {
                tag.remove(FOCUS);
            }
            return;
        }
        if (!item.canHoldFocus()) {
            throw new IllegalArgumentException("A " + item.deviceType().name() + " can't hold a focus");
        }
        device.getOrCreateTag().putString(FOCUS, focus.id().toString());
    }

    private static @Nullable ResourceLocation id(ItemStack device, String key) {
        CompoundTag tag = device.getTag();
        if (!(device.getItem() instanceof MagicDevice) || tag == null || !tag.contains(key, Tag.TAG_STRING)) {
            return null;
        }
        return ResourceLocation.tryParse(tag.getString(key));
    }
}
