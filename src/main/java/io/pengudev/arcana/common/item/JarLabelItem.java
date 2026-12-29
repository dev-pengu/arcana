package io.pengudev.arcana.common.item;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.aspect.AspectKnowledge;
import io.pengudev.arcana.common.registry.ArcanaAspects;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class JarLabelItem extends Item implements CreativeTabVariants {

    public static final String ASPECT_TAG = "Aspect";
    public static final String NAMED_KEY = "item.arcana.jar_label.of";
    public static final String UNKNOWN_KEY = "item.arcana.jar_label.unknown";

    public JarLabelItem(Properties properties) {
        super(properties);
    }

    public ItemStack of(Aspect aspect) {
        ItemStack stack = new ItemStack(this);
        ResourceLocation id = aspect.id();
        if (id != null && aspect != Aspect.EMPTY && aspect != ArcanaAspects.EMPTY && aspect != ArcanaAspects.DUMMY) {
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
        Aspect aspect = id == null ? null : ArcanaAPI.get().aspect().get(id);
        return aspect == Aspect.EMPTY || aspect == ArcanaAspects.EMPTY || aspect == ArcanaAspects.DUMMY ? null :
                aspect;
    }

    @Override
    public Component getName(ItemStack stack) {
        Aspect aspect = getAspect(stack);
        if (aspect == null) {
            return super.getName(stack);
        }
        return AspectKnowledge.isKnownHere(aspect) ? Component.translatable(NAMED_KEY, aspect.getDescription()) :
                Component.translatable(UNKNOWN_KEY);
    }

    @Override
    public List<ItemStack> creativeTabStacks() {
        List<ItemStack> stacks = new ArrayList<>();
        stacks.add(new ItemStack(this));
        for (Aspect aspect : ArcanaAPI.get().aspect().getWithoutEmpty()) {
            stacks.add(of(aspect));
        }
        return stacks;
    }
}
