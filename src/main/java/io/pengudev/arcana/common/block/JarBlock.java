package io.pengudev.arcana.common.block;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.client.gui.AspectDisplay;
import io.pengudev.arcana.common.alchemy.AlchemyText;
import io.pengudev.arcana.common.blockentity.JarBlockEntity;
import io.pengudev.arcana.common.item.JarLabelItem;
import io.pengudev.arcana.common.menu.CreativeJarMenu;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.common.registry.ArcanaItems;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkHooks;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class JarBlock extends BaseEntityBlock {

    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 14, 13);

    @Getter
    private final JarType type;

    public JarBlock(Properties properties, JarType type) {
        super(properties);
        this.type = type;
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof JarBlockEntity jar)) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (jar.isCreative()) {
            if (!held.isEmpty() || !player.getAbilities().instabuild) {
                return InteractionResult.PASS;
            }
            if (player instanceof ServerPlayer serverPlayer) {
                NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
                        (id, inventory, opener) -> new CreativeJarMenu(id, inventory, jar), getName()), pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (held.is(ArcanaItems.JAR_LABEL.get())) {
            if (jar.hasLabel()) {
                return InteractionResult.PASS;
            }
            Aspect filter = JarLabelItem.getAspect(held);
            if (filter != null && !jar.isEmpty()) {
                if (!level.isClientSide) {
                    player.displayClientMessage(AlchemyText.FILTERED_LABEL_NEEDS_EMPTY_JAR.text(), true);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (!level.isClientSide) {
                jar.applyLabel(labelSide(hit.getDirection(), player), filter);
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!player.isShiftKeyDown() || !held.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (jar.hasLabel() && hit.getDirection() == jar.getLabelSide()) {
            if (!level.isClientSide) {
                jar.removeLabel();
                if (!player.getAbilities().instabuild) {
                    player.getInventory().placeItemBackInInventory(new ItemStack(ArcanaItems.JAR_LABEL.get()));
                }
                level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0F, 0.8F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (jar.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            jar.dump();
            level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (level instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.WITCH, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 8,
                        0.15, 0.05, 0.15, 0.02);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip,
                                TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        CompoundTag data = BlockItem.getBlockEntityData(stack);
        ResourceLocation id = data == null ? null :
                ResourceLocation.tryParse(data.getString(JarBlockEntity.TAG_ASPECT));
        Aspect aspect = id == null ? null : ArcanaAPI.get().aspect().get(id);
        if (aspect == null || aspect == Aspect.EMPTY || data.getInt(JarBlockEntity.TAG_AMOUNT) <= 0) {
            return;
        }
        Component name = FMLEnvironment.dist.isClient() ? AspectDisplay.name(aspect) : aspect.getDescription();
        tooltip.add(name.copy().withStyle(ChatFormatting.GRAY));
    }

    public static Direction labelSide(Direction clicked, LivingEntity by) {
        return clicked.getAxis().isHorizontal() ? clicked : by.getDirection().getOpposite();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
                            ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer != null && level.getBlockEntity(pos) instanceof JarBlockEntity jar) {
            jar.turnLabel(placer.getDirection().getOpposite());
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour, BlockPos from,
                                boolean moving) {
        super.neighborChanged(state, level, pos, neighbour, from, moving);
        if (from.equals(pos.above()) && level.getBlockEntity(pos) instanceof JarBlockEntity jar) {
            jar.forgetAbove();
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof JarBlockEntity jar ? jar.comparatorSignal() : 0;
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        if (level.isClientSide) {
            return createTickerHelper(type, ArcanaBlockEntities.JAR.get(), JarBlockEntity::clientTick);
        }
        return this.type.ticks() ? createTickerHelper(type, ArcanaBlockEntities.JAR.get(),
                JarBlockEntity::serverTick) : null;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new JarBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
