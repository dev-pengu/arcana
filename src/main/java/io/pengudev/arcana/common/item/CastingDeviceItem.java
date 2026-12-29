package io.pengudev.arcana.common.item;

import io.pengudev.arcana.client.render.CastingDeviceClientExtensions;
import io.pengudev.arcana.common.blockentity.AuraNodeBlockEntity;
import io.pengudev.arcana.common.node.NodeDrawing;
import io.pengudev.arcana.common.node.NodeSight;
import io.pengudev.arcana.common.registry.ArcanaWandParts;
import io.pengudev.arcana.common.wand.DeviceData;
import io.pengudev.arcana.common.wand.DeviceEffects;
import io.pengudev.arcana.common.wand.DeviceVisHandler;
import io.pengudev.arcana.common.wand.WandUsable;
import io.pengudev.arcana.common.wand.Wrench;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.VisConfig;
import io.pengudev.arcana.node.AuraNode;
import io.pengudev.arcana.vis.VisHandler;
import io.pengudev.arcana.wand.Cap;
import io.pengudev.arcana.wand.Core;
import io.pengudev.arcana.wand.DeviceEffect;
import io.pengudev.arcana.wand.DeviceProperties;
import io.pengudev.arcana.wand.DeviceStats;
import io.pengudev.arcana.wand.DeviceType;
import io.pengudev.arcana.wand.Focus;
import io.pengudev.arcana.wand.MagicDevice;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.capabilities.ICapabilityProvider;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class CastingDeviceItem extends Item implements MagicDevice, CreativeTabVariants {

    public static final double NODE_DRAW_RANGE = 6;
    private static final int NODE_TICK_DRAW_INTERVAL = 4;
    private static final int USE_DURATION = 72000;

    private final DeviceType type;

    public CastingDeviceItem(Properties properties, DeviceType type) {
        super(properties.stacksTo(1));
        this.type = type;
    }

    @Override
    public DeviceType deviceType() {
        return type;
    }

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag tag) {
        return DeviceVisHandler.provider(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        AuraNode node = NodeSight.lookedAt(player, NODE_DRAW_RANGE);
        VisHandler vis = stack.getCapability(VisHandler.CAPABILITY).resolve().orElse(null);
        if (node == null || vis == null ||
                !NodeDrawing.canDraw(node, vis, DeviceEffects.get(stack, player, DeviceProperties.NODE_RESERVE))) {
            return InteractionResultHolder.pass(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
        if (!(entity instanceof Player player)) {
            return;
        }
        AuraNodeBlockEntity node = NodeSight.lookedAt(player, NODE_DRAW_RANGE);
        VisHandler vis = stack.getCapability(VisHandler.CAPABILITY).resolve().orElse(null);
        float reserve = DeviceEffects.get(stack, player, DeviceProperties.NODE_RESERVE);
        if (node == null || vis == null || !NodeDrawing.canDraw(node, vis, reserve)) {
            player.releaseUsingItem();
            return;
        }
        if (level.isClientSide) {
            drawParticles(level, player, node);
            return;
        }
        if ((USE_DURATION - remainingUseDuration) % NODE_TICK_DRAW_INTERVAL == 0) {
            float amount = (float) (ConfigModules.get(VisConfig.class).drawPerSecond * NODE_TICK_DRAW_INTERVAL / 20) *
                    DeviceEffects.get(stack, player, DeviceProperties.DRAW_SPEED);
            NodeDrawing.draw(node, vis, amount, reserve,
                    DeviceEffects.get(stack, player, DeviceProperties.NODE_DAMAGE));
        }
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        BlockState state = context.getLevel().getBlockState(context.getClickedPos());
        if (player == null || !(state.getBlock() instanceof WandUsable usable)) {
            return InteractionResult.PASS;
        }
        return usable.useWand(state, context.getLevel(), context.getClickedPos(), player, stack,
                new BlockHitResult(context.getClickLocation(), context.getClickedFace(), context.getClickedPos(),
                        context.isInside()));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isSecondaryUseActive() ||
                !DeviceEffects.get(context.getItemInHand(), player, DeviceProperties.WRENCH)) {
            return InteractionResult.PASS;
        }
        if (!Wrench.rotate(context.getLevel(), context.getClickedPos(), context.getClickedFace(), player)) {
            return InteractionResult.PASS;
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player player)) {
            return;
        }
        List<DeviceEffect> effects = DeviceEffects.of(stack, player);
        if (effects.isEmpty()) {
            return;
        }
        stack.getCapability(VisHandler.CAPABILITY).ifPresent(vis -> {
            for (DeviceEffect effect : effects) {
                effect.inventoryTick(stack, vis, player);
            }
        });
    }

    // TODO vis stream particles in each drawn aspect's color, and a drawing sound.
    private static void drawParticles(Level level, Player player, AuraNodeBlockEntity node) {
        Vec3 hand = player.getEyePosition().add(player.getViewVector(1.0F).scale(0.6)).subtract(0, 0.35, 0);
        Vec3 toNode = Vec3.atCenterOf(node.getBlockPos()).subtract(hand);
        for (int i = 0; i < 2; i++) {
            // Enchant particles are a placeholder here until a more permanent particle is designed.
            level.addParticle(ParticleTypes.ENCHANT, hand.x, hand.y, hand.z,
                    toNode.x + (level.random.nextDouble() - 0.5) * 0.4,
                    toNode.y + (level.random.nextDouble() - 0.5) * 0.4,
                    toNode.z + (level.random.nextDouble() - 0.5) * 0.4);
        }
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return USE_DURATION;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(CastingDeviceClientExtensions.INSTANCE);
    }

    @Override
    public Component getName(ItemStack stack) {
        Core core = DeviceData.core(stack);
        Cap cap = DeviceData.cap(stack);
        if (core == null || cap == null) {
            return super.getName(stack);
        }
        return WandText.DEVICE_NAME.get(Component.translatable(cap.translationKey()),
                Component.translatable(core.translationKey()), Component.translatable(type.translationKey()));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        DeviceStats stats = DeviceData.stats(stack);
        if (stats == null) {
            tooltip.add(WandText.MISSING_PARTS.get().withStyle(ChatFormatting.RED));
            return;
        }
        tooltip.add(WandText.VIS_CAPACITY.get(stats.visCapacity()).withStyle(ChatFormatting.GRAY));
        if (canCastSpells()) {
            tooltip.add(WandText.COMPLEXITY.get(stats.complexity()).withStyle(ChatFormatting.GRAY));
            tooltip.add(WandText.DIFFICULTY.get(stats.difficulty()).withStyle(ChatFormatting.GRAY));
        }
        WandText.addEffects(tooltip, DeviceEffects.of(stack));
        Focus focus = DeviceData.focus(stack);
        if (focus != null) {
            tooltip.add(WandText.FOCUS.get(Component.translatable(focus.translationKey()))
                    .withStyle(ChatFormatting.GRAY));
        }
        if (!canCraft()) {
            tooltip.add(WandText.CANT_CRAFT.get().withStyle(ChatFormatting.DARK_GRAY));
        }
        if (!canCastSpells()) {
            tooltip.add(WandText.CANT_CAST.get().withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    @Override
    public List<ItemStack> creativeTabStacks() {
        List<ItemStack> stacks = new ArrayList<>();
        for (Core core : ArcanaWandParts.cores()) {
            ArcanaWandParts.caps().stream()
                    .filter(cap -> cap.tier() == core.tier())
                    .findFirst()
                    .ifPresent(cap -> stacks.add(DeviceData.create(this, core, cap)));
        }
        return stacks;
    }
}
