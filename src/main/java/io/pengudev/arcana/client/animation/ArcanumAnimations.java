package io.pengudev.arcana.client.animation;

import io.pengudev.arcana.common.item.ArcanumItem;
import io.pengudev.arcana.common.registry.ArcanaItems;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * How far open each held arcanum is, so the held model can swing open and shut instead of jumping.
 *
 * <p>
 * The stack only says open or closed. Each tick, every player holding an arcanum gets its
 * progress moved {@code 1 / OPEN_TICKS} toward that, kept per player and hand: the stack itself
 * is replaced whenever the server syncs it, which happens right after each right-click.
 *
 * <p>
 * The item renderer is only given the stack, so to find a stack's progress again: first-person
 * views are always the local player, and the hand follows from the view. For anyone seen in third
 * person, the held stacks are indexed by identity at the start of each frame. A book not yet
 * tracked, such as one just picked up, is drawn fully open or closed.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ArcanumAnimations {

    public static final int TICKS_TO_OPEN = 8;

    private record Key(int entityId, InteractionHand hand) {}

    private static final class Progress {

        float previous;
        float current;
        boolean held;

        Progress(float value) {
            previous = value;
            current = value;
        }
    }

    private static final Map<Key, Progress> PROGRESS = new HashMap<>();
    private static final Map<ItemStack, Progress> BY_STACK = new IdentityHashMap<>();

    public static void tick(Minecraft mc) {
        if (mc.level == null) {
            PROGRESS.clear();
            BY_STACK.clear();
            return;
        }
        PROGRESS.values().forEach(progress -> progress.held = false);
        for (Player player : mc.level.players()) {
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack stack = player.getItemInHand(hand);
                if (!stack.is(ArcanaItems.ARCANUM.get())) {
                    continue;
                }
                float target = ArcanumItem.isOpen(stack) ? 1.0F : 0.0F;
                Progress progress = PROGRESS.computeIfAbsent(new Key(player.getId(), hand), k -> new Progress(target));
                progress.held = true;
                progress.previous = progress.current;
                progress.current = Mth.approach(progress.current, target, 1.0F / TICKS_TO_OPEN);
            }
        }
        PROGRESS.values().removeIf(progress -> !progress.held);
    }

    /** Indexes the stacks held this frame, for {@link #openAmount}. */
    public static void indexHeldStacks(Minecraft mc) {
        BY_STACK.clear();
        if (mc.level == null) {
            return;
        }
        for (Player player : mc.level.players()) {
            for (InteractionHand hand : InteractionHand.values()) {
                Progress progress = PROGRESS.get(new Key(player.getId(), hand));
                if (progress != null) {
                    BY_STACK.put(player.getItemInHand(hand), progress);
                }
            }
        }
    }

    /** How far open a book being drawn is, from 0 (closed) to 1 (open). */
    public static float openAmount(ItemStack stack, ItemDisplayContext context, float partialTick) {
        Progress progress = null;
        LocalPlayer player = Minecraft.getInstance().player;
        if (context.firstPerson() && player != null) {
            HumanoidArm arm = context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND ? HumanoidArm.RIGHT :
                    HumanoidArm.LEFT;
            InteractionHand hand = arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            progress = PROGRESS.get(new Key(player.getId(), hand));
        }
        if (progress == null) {
            progress = BY_STACK.get(stack);
        }
        if (progress == null) {
            return ArcanumItem.isOpen(stack) ? 1.0F : 0.0F;
        }
        return Mth.lerp(partialTick, progress.previous, progress.current);
    }
}
