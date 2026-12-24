package io.pengudev.arcana.common.item;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectCarrier;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.aspect.ColorRange;
import io.pengudev.arcana.client.gui.AspectDisplay;
import io.pengudev.arcana.common.registry.ArcanaAspects;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.util.thread.EffectiveSide;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EssenceItem extends Item implements AspectCarrier, CreativeTabVariants {

    public static final String ASPECT_TAG = "Aspect";
    public static final int MAIN_POINTS = 2;
    public static final int AURA_POINTS = 2;
    public static final int TINT_SHADE_INDEX = 2;
    public static final String NAMED_KEY = "item.arcana.essence.of";
    public static final String UNKNOWN_KEY = "item.arcana.essence.unknown";

    public EssenceItem(Properties properties) {
        super(properties);
    }

    public ItemStack of(Aspect aspect) {
        ItemStack stack = new ItemStack(this);
        ResourceLocation id = aspect.id();
        if (id != null) {
            stack.getOrCreateTag().putString(ASPECT_TAG, id.toString());
        }
        return stack;
    }

    public static @Nullable Aspect getAspect(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(ASPECT_TAG)) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(ASPECT_TAG));
        return id == null ? null : ArcanaAPI.get().aspect().get(id);
    }

    @Override
    public AspectList getAspects(ItemStack stack) {
        Aspect aspect = getAspect(stack);
        if (aspect == null || aspect == Aspect.EMPTY) {
            return AspectList.EMPTY;
        }
        return AspectList.of(new AspectStack(aspect, MAIN_POINTS), new AspectStack(ArcanaAspects.AURA, AURA_POINTS));
    }

    @Override
    public boolean scannable() {
        return false;
    }

    public static int color(ItemStack stack) {
        Aspect aspect = getAspect(stack);
        ColorRange colors = aspect == null ? null : aspect.colors();
        return colors == null ? 0xFFFFFF : colors.get(TINT_SHADE_INDEX);
    }

    @Override
    public Component getName(ItemStack stack) {
        Aspect aspect = getAspect(stack);
        if (aspect == null || aspect == Aspect.EMPTY) {
            return super.getName(stack);
        }
        return isKnownHere(aspect) ? Component.translatable(NAMED_KEY, aspect.getDescription()) :
                Component.translatable(UNKNOWN_KEY);
    }

    private static boolean isKnownHere(Aspect aspect) {
        return !EffectiveSide.get().isClient() ||
                !Boolean.FALSE
                        .equals(DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () -> AspectDisplay.isKnown(aspect)));
    }

    @Override
    public List<ItemStack> creativeTabStacks() {
        List<ItemStack> stacks = new ArrayList<>();
        for (Aspect aspect : ArcanaAPI.get().aspect().getWithoutEmpty()) {
            stacks.add(of(aspect));
        }
        return stacks;
    }
}
