package io.pengudev.arcana.common.wand;

import static io.pengudev.arcana.common.recipe.CustomTags.UNWRENCHABLE;

import io.pengudev.arcana.Constants;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Wrench {

    public static boolean rotate(Level level, BlockPos pos, Direction face, Player player) {
        BlockState state = level.getBlockState(pos);
        if (!canRotate(level, pos, state, player)) {
            return false;
        }
        BlockState rotated = rotated(level, pos, state, face);
        if (rotated == null || rotated == state || !rotated.canSurvive(level, pos)) {
            return false;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, rotated, Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 0.8F, 1.2F);
        }
        return true;
    }

    private static boolean canRotate(Level level, BlockPos pos, BlockState state, Player player) {
        if (state.isAir() || state.is(UNWRENCHABLE) || state.getDestroySpeed(level, pos) < 0 ||
                !level.mayInteract(player, pos)) {
            return false;
        }
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) ||
                state.hasProperty(BlockStateProperties.BED_PART)) {
            return false;
        }
        return !state.hasProperty(BlockStateProperties.CHEST_TYPE) ||
                state.getValue(BlockStateProperties.CHEST_TYPE) == ChestType.SINGLE;
    }

    private static @Nullable BlockState rotated(Level level, BlockPos pos, BlockState state, Direction face) {
        DirectionProperty facing = facingProperty(state);
        if (facing != null && facing.getPossibleValues().contains(face) &&
                facing.getPossibleValues().contains(face.getOpposite())) {
            Direction target = state.getValue(facing) == face ? face.getOpposite() : face;
            return state.setValue(facing, target);
        }
        return state.rotate(level, pos, Rotation.CLOCKWISE_90);
    }

    private static @Nullable DirectionProperty facingProperty(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property instanceof DirectionProperty direction) {
                return direction;
            }
        }
        return null;
    }
}
