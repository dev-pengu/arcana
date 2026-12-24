package io.pengudev.arcana.common.wand;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.aspect.PrimalAspect;
import io.pengudev.arcana.vis.VisHandler;
import io.pengudev.arcana.wand.DeviceProperties;
import io.pengudev.arcana.wand.DeviceStats;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The vis a casting device holds, its {@link #CAPABILITY} capability. It is kept in the stack's
 * tag by aspect id, {@code {vis: {"arcana:fire": 12.5f, ...}}}, so it is saved and sent to the client with
 * the stack. Each primal has its own amount, up to the device's {@linkplain DeviceStats#visCapacity()
 * capacity}. Amounts are clamped to the capacity when read, so a device whose capacity drops loses the
 * excess. A device with {@linkplain DeviceProperties#INFINITE_VIS infinite vis} is always full, and one that
 * {@linkplain DeviceProperties#NO_VIS_DRAIN prevents vis drain} gives vis without losing it.
 */
public final class DeviceVisHandler implements VisHandler {

    private static final String VIS = "vis";
    private static final float EPSILON = 1.0E-4F;

    private final ItemStack device;

    public DeviceVisHandler(ItemStack device) {
        this.device = device;
    }

    public static List<PrimalAspect> primals() {
        List<PrimalAspect> primals = new ArrayList<>();
        for (Aspect aspect : ArcanaAPI.get().aspect().getWithoutEmpty()) {
            if (isPrimal(aspect)) {
                primals.add((PrimalAspect) aspect);
            }
        }
        return primals;
    }

    public static boolean isPrimal(Aspect aspect) {
        return aspect instanceof PrimalAspect primal && primal.visMeterTexture() != null;
    }

    public static ICapabilityProvider provider(ItemStack device) {
        LazyOptional<VisHandler> handler = LazyOptional.of(() -> new DeviceVisHandler(device));
        return new ICapabilityProvider() {

            @Override
            public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability,
                                                              @Nullable Direction side) {
                return VisHandler.CAPABILITY.orEmpty(capability, handler);
            }
        };
    }

    @Override
    public List<PrimalAspect> getAspects() {
        return primals();
    }

    @Override
    public int getCapacity(Aspect aspect) {
        if (!isPrimal(aspect)) {
            return 0;
        }
        DeviceStats stats = DeviceData.stats(device);
        return stats == null ? 0 : stats.visCapacity();
    }

    @Override
    public float getVis(Aspect aspect) {
        if (DeviceEffects.get(device, DeviceProperties.INFINITE_VIS)) {
            return getCapacity(aspect);
        }
        CompoundTag vis = tag(false);
        ResourceLocation id = aspect.id();
        if (vis == null || id == null) {
            return 0;
        }
        return Math.min(vis.getFloat(id.toString()), getCapacity(aspect));
    }

    @Override
    public AspectList getVis() {
        List<AspectStack> stacks = new ArrayList<>();
        for (PrimalAspect aspect : primals()) {
            float amount = getVis(aspect);
            if (amount > EPSILON) {
                stacks.add(new AspectStack(aspect, amount));
            }
        }
        return AspectList.of(stacks);
    }

    @Override
    public float insert(Aspect aspect, float amount, boolean simulate) {
        checkAmount(amount);
        int capacity = getCapacity(aspect);
        if (capacity <= 0) {
            return 0;
        }
        float held = getVis(aspect);
        float added = Math.max(0, Math.min(amount, capacity - held));
        if (!simulate && added > 0) {
            write(aspect, held + added);
        }
        return added;
    }

    @Override
    public float extract(Aspect aspect, float amount, boolean simulate) {
        checkAmount(amount);
        float held = getVis(aspect);
        float taken = held + EPSILON >= amount ? amount : held;
        if (!simulate && taken > 0 && !DeviceEffects.get(device, DeviceProperties.NO_VIS_DRAIN) &&
                !DeviceEffects.get(device, DeviceProperties.INFINITE_VIS)) {
            write(aspect, held - taken);
        }
        return taken;
    }

    private void write(Aspect aspect, float amount) {
        ResourceLocation id = aspect.id();
        if (id == null) {
            return;
        }
        if (amount <= EPSILON) {
            CompoundTag vis = tag(false);
            if (vis != null) {
                vis.remove(id.toString());
                if (vis.isEmpty()) {
                    device.removeTagKey(VIS);
                }
            }
            return;
        }
        CompoundTag vis = tag(true);
        if (vis != null) {
            vis.putFloat(id.toString(), amount);
        }
    }

    private @Nullable CompoundTag tag(boolean create) {
        CompoundTag tag = create ? device.getOrCreateTag() : device.getTag();
        if (tag == null) {
            return null;
        }
        if (!tag.contains(VIS, Tag.TAG_COMPOUND)) {
            if (!create) {
                return null;
            }
            tag.put(VIS, new CompoundTag());
        }
        return tag.getCompound(VIS);
    }

    private static void checkAmount(float amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Vis amounts can't be negative, got " + amount);
        }
    }
}
