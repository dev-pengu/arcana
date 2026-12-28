package io.pengudev.arcana.common.item;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.alchemy.EssentiaHandler;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.ColorRange;
import io.pengudev.arcana.common.alchemy.AlchemyText;
import io.pengudev.arcana.common.aspect.AspectKnowledge;
import io.pengudev.arcana.common.block.BaseEssentiaPipeBlock;
import io.pengudev.arcana.common.registry.ArcanaAspects;
import io.pengudev.arcana.common.registry.ArcanaSounds;
import io.pengudev.arcana.common.research.KnowledgeLocks;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class PhialItem extends Item implements CreativeTabVariants {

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
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (level.getBlockState(pos).getBlock() instanceof BaseEssentiaPipeBlock) {
            return InteractionResult.PASS;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        List<EssentiaHandler> handlers = handlers(blockEntity, context.getClickedFace());
        if (handlers.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        Player player = context.getPlayer();
        BlockState state = level.getBlockState(pos);
        if (player != null && !KnowledgeLocks.check(player, state.getBlock(), state.getBlock().getName())) {
            return InteractionResult.FAIL;
        }
        ItemStack held = context.getItemInHand();
        boolean pourFirst = PhialItem.getAmount(held) >= CAPACITY || player != null && player.isSecondaryUseActive();
        ItemStack result = pourFirst ? pour(held, handlers) : fill(held, handlers);
        if (result == null && !isEmpty(held)) {
            result = pourFirst ? fill(held, handlers) : pour(held, handlers);
        }
        if (result == null) {
            return InteractionResult.PASS;
        }
        hand(player, context.getHand(), held, result);
        level.playSound(null, pos, ArcanaSounds.PHIAL_CORKPOP.get(), SoundSource.BLOCKS, 0.6F,
                0.9F + level.random.nextFloat() * 0.2F);
        return InteractionResult.CONSUME;
    }

    private static List<EssentiaHandler> handlers(@Nullable BlockEntity blockEntity, Direction clicked) {
        List<EssentiaHandler> found = new ArrayList<>();
        if (blockEntity == null) {
            return found;
        }
        List<@Nullable Direction> sides = new ArrayList<>();
        sides.add(clicked);
        sides.add(null);
        sides.addAll(List.of(Direction.values()));
        for (Direction side : sides) {
            blockEntity.getCapability(EssentiaHandler.CAPABILITY, side).ifPresent(handler -> {
                if (!found.contains(handler)) {
                    found.add(handler);
                }
            });
        }
        return found;
    }

    private @Nullable ItemStack fill(ItemStack held, List<EssentiaHandler> handlers) {
        Aspect holding = getAspect(held);
        int room = CAPACITY - getAmount(held);
        if (room <= 0) {
            return null;
        }
        for (EssentiaHandler handler : handlers) {
            List<Aspect> offered = holding != null ? List.of(holding) : List.copyOf(handler.getAspects());
            for (Aspect aspect : offered) {
                int taken = handler.extract(aspect, room, true);
                if (taken > 0) {
                    taken = handler.extract(aspect, taken, false);
                    return of(aspect, getAmount(held) + taken);
                }
            }
        }
        return null;
    }

    private @Nullable ItemStack pour(ItemStack held, List<EssentiaHandler> handlers) {
        Aspect aspect = getAspect(held);
        int amount = getAmount(held);
        if (aspect == null) {
            return null;
        }
        for (EssentiaHandler handler : handlers) {
            int put = handler.insert(aspect, amount, true);
            if (put > 0) {
                put = handler.insert(aspect, put, false);
                return of(aspect, amount - put);
            }
        }
        return null;
    }

    private static void hand(@Nullable Player player, InteractionHand hand, ItemStack held, ItemStack result) {
        if (player == null) {
            held.setCount(0);
            return;
        }
        if (held.getCount() == 1) {
            player.setItemInHand(hand, result);
            return;
        }
        held.shrink(1);
        if (!player.getInventory().add(result)) {
            player.drop(result, false);
        }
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
