package io.pengudev.arcana.common.item;

import io.pengudev.arcana.alchemy.EssentiaHandler;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.block.BaseEssentiaPipeBlock;
import io.pengudev.arcana.common.research.KnowledgeLocks;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class HeldEssentia {

    /** An item that holds essentia of one aspect. */
    public interface Container {

        /** Returns the aspect the stack holds, or {@code null} if it is empty. */
        @Nullable
        Aspect heldAspect(ItemStack stack);

        /** Returns how many units the stack holds. */
        int heldAmount(ItemStack stack);

        int heldCapacity(ItemStack stack);

        /** Returns whether the stack could hold the aspect, ignoring how full it is. */
        default boolean heldAccepts(ItemStack stack, Aspect aspect) {
            return true;
        }

        /** Returns whether the stack keeps taking essentia when full, destroying what doesn't fit. */
        default boolean heldVoidsExcess(ItemStack stack) {
            return false;
        }

        /** Returns one of the stack holding the given contents; none when {@code amount} is 0. */
        ItemStack withContents(ItemStack stack, @Nullable Aspect aspect, int amount);

        SoundEvent transferSound();
    }

    /**
     * Fills or pours the held container into the clicked block's essentia handler.
     *
     * @return {@link InteractionResult#PASS} when the block has no handler, is a pipe, or no essentia moved
     */
    public static InteractionResult useOn(UseOnContext context, Container container) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof BaseEssentiaPipeBlock) {
            return InteractionResult.PASS;
        }
        List<EssentiaHandler> handlers = handlers(level.getBlockEntity(pos), context.getClickedFace());
        if (handlers.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        Player player = context.getPlayer();
        if (player != null && !KnowledgeLocks.check(player, state.getBlock(), state.getBlock().getName())) {
            return InteractionResult.FAIL;
        }
        ItemStack held = context.getItemInHand();
        boolean full = container.heldAmount(held) >= container.heldCapacity(held);
        boolean pourFirst = full && !container.heldVoidsExcess(held) ||
                player != null && player.isSecondaryUseActive();
        ItemStack result = pourFirst ? pour(container, held, handlers) : fill(container, held, handlers);
        if (result == null && container.heldAspect(held) != null) {
            result = pourFirst ? fill(container, held, handlers) : pour(container, held, handlers);
        }
        if (result == null) {
            return InteractionResult.PASS;
        }
        hand(player, context.getHand(), held, result);
        level.playSound(null, pos, container.transferSound(), SoundSource.BLOCKS, 0.6F,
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

    private static @Nullable ItemStack fill(Container container, ItemStack held, List<EssentiaHandler> handlers) {
        Aspect holding = container.heldAspect(held);
        int amount = container.heldAmount(held);
        int capacity = container.heldCapacity(held);
        int room = capacity - amount;
        if (room <= 0 && container.heldVoidsExcess(held)) {
            room = capacity;
        }
        if (room <= 0) {
            return null;
        }
        for (EssentiaHandler handler : handlers) {
            List<Aspect> offered = holding != null ? List.of(holding) : List.copyOf(handler.getAspects());
            for (Aspect aspect : offered) {
                if (!container.heldAccepts(held, aspect)) {
                    continue;
                }
                int taken = handler.extract(aspect, room, true);
                if (taken > 0) {
                    taken = handler.extract(aspect, taken, false);
                    return container.withContents(held, aspect, Math.min(capacity, amount + taken));
                }
            }
        }
        return null;
    }

    private static @Nullable ItemStack pour(Container container, ItemStack held, List<EssentiaHandler> handlers) {
        Aspect aspect = container.heldAspect(held);
        int amount = container.heldAmount(held);
        if (aspect == null) {
            return null;
        }
        for (EssentiaHandler handler : handlers) {
            int put = handler.insert(aspect, amount, true);
            if (put > 0) {
                put = handler.insert(aspect, put, false);
                return container.withContents(held, aspect, amount - put);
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
}
