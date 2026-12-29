package io.pengudev.arcana.common.item;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.alchemy.AspectFilter;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.ColorRange;
import io.pengudev.arcana.common.aspect.AspectKnowledge;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaRegistries;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class CrystalItem extends Item implements AspectFilter, CreativeTabVariants {

    public static final String ASPECT_TAG = "Aspect";
    public static final String NAMED_KEY = "item.arcana.aspect_crystal.of";
    public static final String UNKNOWN_KEY = "item.arcana.aspect_crystal.unknown";
    public static final int PALETTE_LAYERS = 5;

    public static final ResourceLocation TEXTURE_PROPERTY = Constants.resource("crystal_texture");

    private static @Nullable List<Aspect> ownTextures;

    public CrystalItem(Properties properties) {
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
    public @Nullable Aspect getFilterAspect(ItemStack stack) {
        Aspect aspect = getAspect(stack);
        return aspect == Aspect.EMPTY ? null : aspect;
    }

    public static List<Aspect> aspectsWithOwnTexture() {
        List<Aspect> aspects = ownTextures;
        if (aspects == null) {
            ArcanaAspects.init();
            List<Aspect> found = new ArrayList<>();
            for (Map.Entry<ResourceLocation, Aspect> entry : ArcanaRegistries.ASPECTS.entries()) {
                ResourceLocation id = entry.getKey();
                if (id.getNamespace().equals(Constants.MOD_ID) &&
                        CrystalItem.class.getResource("/assets/" + Constants.MOD_ID + "/textures/" +
                                ownTexture(id) + ".png") != null) {
                    found.add(entry.getValue());
                }
            }
            aspects = ownTextures = List.copyOf(found);
        }
        return aspects;
    }

    public static String ownTexture(ResourceLocation aspectId) {
        return "item/crystals/" + aspectId.getPath() + "_crystal";
    }

    public static int textureNumber(ItemStack stack) {
        Aspect aspect = getAspect(stack);
        return aspect == null ? 0 : aspectsWithOwnTexture().indexOf(aspect) + 1;
    }

    public static int color(ItemStack stack, int layer) {
        Aspect aspect = getAspect(stack);
        ColorRange colors = aspect == null ? null : aspect.colors();
        if (colors == null || layer < 0 || layer >= PALETTE_LAYERS || textureNumber(stack) > 0) {
            return -1;
        }
        return colors.get(layer);
    }

    @Override
    public Component getName(ItemStack stack) {
        Aspect aspect = getAspect(stack);
        if (aspect == null || aspect == Aspect.EMPTY) {
            return super.getName(stack);
        }
        return AspectKnowledge.isKnownHere(aspect) ? Component.translatable(NAMED_KEY, aspect.getDescription()) :
                Component.translatable(UNKNOWN_KEY);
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
