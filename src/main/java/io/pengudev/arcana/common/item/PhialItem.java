package io.pengudev.arcana.common.item;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.ColorRange;
import io.pengudev.arcana.common.alchemy.AlchemyText;
import io.pengudev.arcana.common.aspect.AspectKnowledge;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaSounds;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class PhialItem extends Item implements CreativeTabVariants, HeldEssentia.Container {

    public static final int CAPACITY = 8;
    public static final String ASPECT_TAG = "Aspect";
    public static final String AMOUNT_TAG = "Amount";
    public static final String NAMED_KEY = "item.arcana.phial.of";
    public static final String UNKNOWN_KEY = "item.arcana.phial.unknown";
    public static final int TINT_SHADE_INDEX = 2;

    public static final ResourceLocation AMOUNT_PROPERTY = Constants.resource("phial_amount");

    public PhialItem(Properties properties) {
        super(properties);
    }

    public ItemStack of(Aspect aspect, int amount) {
        ItemStack stack = new ItemStack(this);
        ResourceLocation id = aspect.id();
        int held = Mth.clamp(amount, 0, CAPACITY);
        if (id != null && !isNothing(aspect) && held > 0) {
            CompoundTag tag = stack.getOrCreateTag();
            tag.putString(ASPECT_TAG, id.toString());
            tag.putInt(AMOUNT_TAG, held);
        }
        return stack;
    }

    public static @Nullable Aspect getAspect(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(ASPECT_TAG) || getAmount(stack) <= 0) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(ASPECT_TAG));
        Aspect aspect = id == null ? null : ArcanaAPI.get().aspect().get(id);
        return aspect == null || isNothing(aspect) ? null : aspect;
    }

    private static boolean isNothing(Aspect aspect) {
        return aspect == Aspect.EMPTY || aspect == ArcanaAspects.EMPTY || aspect == ArcanaAspects.DUMMY;
    }

    public static int getAmount(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : Mth.clamp(tag.getInt(AMOUNT_TAG), 0, CAPACITY);
    }

    public static boolean isEmpty(ItemStack stack) {
        return getAspect(stack) == null;
    }

    public static int shownAmount(ItemStack stack) {
        return isEmpty(stack) ? 0 : getAmount(stack);
    }

    public static int color(ItemStack stack, int layer) {
        Aspect aspect = getAspect(stack);
        ColorRange colors = aspect == null ? null : aspect.colors();
        return layer != 1 || colors == null ? -1 : colors.get(TINT_SHADE_INDEX);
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
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (!isEmpty(stack)) {
            tooltip.add(AlchemyText.PHIAL_AMOUNT.text(getAmount(stack), CAPACITY).withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        return HeldEssentia.useOn(context, this);
    }

    @Override
    public @Nullable Aspect heldAspect(ItemStack stack) {
        return getAspect(stack);
    }

    @Override
    public int heldAmount(ItemStack stack) {
        return getAmount(stack);
    }

    @Override
    public int heldCapacity(ItemStack stack) {
        return CAPACITY;
    }

    @Override
    public ItemStack withContents(ItemStack stack, @Nullable Aspect aspect, int amount) {
        return aspect == null ? new ItemStack(this) : of(aspect, amount);
    }

    @Override
    public SoundEvent transferSound() {
        return ArcanaSounds.PHIAL_CORKPOP.get();
    }

    @Override
    public List<ItemStack> creativeTabStacks() {
        List<ItemStack> stacks = new ArrayList<>();
        stacks.add(new ItemStack(this));
        for (Aspect aspect : ArcanaAPI.get().aspect().getWithoutEmpty()) {
            stacks.add(of(aspect, CAPACITY));
        }
        return stacks;
    }
}
