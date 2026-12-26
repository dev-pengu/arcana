package io.pengudev.arcana.common.item;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.client.ArcanumClient;
import io.pengudev.arcana.client.render.ArcanumItemRenderer;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.multiblock.MultiblockMatch;
import io.pengudev.arcana.server.research.ResearchPointsManager;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.DistExecutor;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * The arcanum, the mod's research book. Right-clicking it opens it to read.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ArcanumItem extends Item {

    public static final String OPEN_TAG = "open";
    public static final ResourceLocation OPEN_PROPERTY = Constants.resource("open");

    public ArcanumItem(Properties properties) {
        super(properties);
    }

    /**
     * Turns a bookshelf clicked with a wand into an arcanum: the bookshelf goes, dropping nothing, and the arcanum
     * appears where it stood.
     */
    public static void formFromBookshelf(Level level, MultiblockMatch match, BlockPos clicked, Player player,
                                         ItemStack wand) {
        level.removeBlock(clicked, false);
        ItemEntity arcanum = new ItemEntity(level, clicked.getX() + 0.5, clicked.getY() + 0.25,
                clicked.getZ() + 0.5, new ItemStack(ArcanaItems.ARCANUM.get()), 0, 0, 0);
        arcanum.setDefaultPickUpDelay();
        level.addFreshEntity(arcanum);
        level.playSound(null, clicked, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.ENCHANT, clicked.getX() + 0.5, clicked.getY() + 0.5,
                    clicked.getZ() + 0.5, 30, 0.3, 0.3, 0.3, 0.5);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ScribingText.ARCANUM_HOW_TO_GET.get().withStyle(ChatFormatting.GRAY));
    }

    public static boolean isOpen(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getBoolean(OPEN_TAG);
    }

    public static void setOpen(ItemStack stack, boolean open) {
        if (open) {
            stack.getOrCreateTag().putBoolean(OPEN_TAG, true);
        } else if (stack.getTag() != null) {
            stack.getTag().remove(OPEN_TAG);
            if (stack.getTag().isEmpty()) {
                stack.setTag(null);
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isOpen(stack)) {
            setOpen(stack, true);
            if (!level.isClientSide()) {
                playSound(player, true);
            }
        }
        if (player instanceof ServerPlayer serverPlayer) {
            ResearchPointsManager.giveStartingPoints(serverPlayer);
        }
        if (level.isClientSide()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ArcanumClient::openScreen);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    public static boolean closeHeld(Player player) {
        boolean closed = false;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof ArcanumItem && isOpen(stack)) {
                setOpen(stack, false);
                closed = true;
            }
        }
        return closed;
    }

    public static void playSound(Player player, boolean open) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN,
                SoundSource.PLAYERS, 1.0F, open ? 1.0F : 0.8F);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return ArcanumItemRenderer.get();
            }
        });
    }
}
