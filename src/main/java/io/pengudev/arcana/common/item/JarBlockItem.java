package io.pengudev.arcana.common.item;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.alchemy.EssentiaJar;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.block.JarBlock;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;
import io.pengudev.arcana.common.registry.ArcanaSounds;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class JarBlockItem extends BlockItem implements HeldEssentia.Container {

    private static final String TAG_LABEL_ASPECT = "Aspect";

    private final JarBlock jar;

    public JarBlockItem(JarBlock jar, Properties properties) {
        super(jar, properties);
        this.jar = jar;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        InteractionResult moved = HeldEssentia.useOn(context, this);
        return moved != InteractionResult.PASS ? moved : super.useOn(context);
    }

    @Override
    public @Nullable Aspect heldAspect(ItemStack stack) {
        CompoundTag data = getBlockEntityData(stack);
        if (data == null || data.getInt(JarBlockEntity.TAG_AMOUNT) <= 0) {
            return null;
        }
        return readAspect(data, JarBlockEntity.TAG_ASPECT);
    }

    @Override
    public int heldAmount(ItemStack stack) {
        CompoundTag data = getBlockEntityData(stack);
        return data == null || heldAspect(stack) == null ? 0 :
                Mth.clamp(data.getInt(JarBlockEntity.TAG_AMOUNT), 0, EssentiaJar.CAPACITY);
    }

    @Override
    public int heldCapacity(ItemStack stack) {
        return EssentiaJar.CAPACITY;
    }

    @Override
    public boolean heldAccepts(ItemStack stack, Aspect aspect) {
        Aspect label = labelAspect(stack);
        return label == null || label == aspect;
    }

    @Override
    public boolean heldVoidsExcess(ItemStack stack) {
        return jar.getType().isVoidsExcess();
    }

    @Override
    public ItemStack withContents(ItemStack stack, @Nullable Aspect aspect, int amount) {
        ItemStack result = stack.copyWithCount(1);
        CompoundTag data = result.getOrCreateTagElement(BLOCK_ENTITY_TAG);
        data.remove(JarBlockEntity.TAG_ASPECT);
        data.remove(JarBlockEntity.TAG_AMOUNT);
        ResourceLocation id = aspect == null ? null : aspect.id();
        int held = Mth.clamp(amount, 0, EssentiaJar.CAPACITY);
        if (id != null && held > 0) {
            data.putString(JarBlockEntity.TAG_ASPECT, id.toString());
            data.putInt(JarBlockEntity.TAG_AMOUNT, held);
            if (data.contains(JarBlockEntity.TAG_LABEL, Tag.TAG_COMPOUND)) {
                CompoundTag label = data.getCompound(JarBlockEntity.TAG_LABEL);
                if (!label.contains(TAG_LABEL_ASPECT, Tag.TAG_STRING)) {
                    label.putString(TAG_LABEL_ASPECT, id.toString());
                }
            }
        }
        if (data.isEmpty()) {
            result.removeTagKey(BLOCK_ENTITY_TAG);
            if (result.getTag() != null && result.getTag().isEmpty()) {
                result.setTag(null);
            }
        }
        return result;
    }

    @Override
    public SoundEvent transferSound() {
        return ArcanaSounds.PHIAL_CORKPOP.get();
    }

    private static @Nullable Aspect labelAspect(ItemStack stack) {
        CompoundTag data = getBlockEntityData(stack);
        if (data == null || !data.contains(JarBlockEntity.TAG_LABEL, Tag.TAG_COMPOUND)) {
            return null;
        }
        return readAspect(data.getCompound(JarBlockEntity.TAG_LABEL), TAG_LABEL_ASPECT);
    }

    private static @Nullable Aspect readAspect(CompoundTag tag, String key) {
        if (!tag.contains(key, Tag.TAG_STRING)) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(key));
        Aspect aspect = id == null ? null : ArcanaAPI.get().aspect().get(id);
        return aspect == null || aspect == Aspect.EMPTY ? null : aspect;
    }
}
