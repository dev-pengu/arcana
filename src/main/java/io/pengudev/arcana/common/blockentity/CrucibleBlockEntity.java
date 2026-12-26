package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.alchemy.Crucible;
import io.pengudev.arcana.common.block.CrucibleBlock;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.AlchemyConfig;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

import lombok.Getter;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class CrucibleBlockEntity extends BlockEntity implements Crucible {

    @Getter
    private int heatLevel;
    @Getter
    private boolean boiling;

    public CrucibleBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public CrucibleBlockEntity(BlockPos pos, BlockState state) {
        this(ArcanaBlockEntities.CRUCIBLE.get(), pos, state);
    }

    public static int boilTicks() {
        return ConfigModules.get(AlchemyConfig.class).boilTicks;
    }

    @Override
    public int getBoilTicks() {
        return boilTicks();
    }

    @Override
    public boolean hasWater() {
        return getBlockState().getValue(CrucibleBlock.FULL);
    }

    @Override
    public boolean fill(boolean simulate) {
        if (level == null || level.isClientSide || hasWater()) {
            return false;
        }
        if (!simulate) {
            level.setBlock(worldPosition, getBlockState().setValue(CrucibleBlock.FULL, true), Block.UPDATE_ALL);
            level.gameEvent(null, GameEvent.FLUID_PLACE, worldPosition);
        }
        return true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CrucibleBlockEntity crucible) {
        crucible.tick(state.getValue(CrucibleBlock.FULL), CrucibleBlock.isHeated(level, pos));
    }

    void tick(boolean full, boolean heated) {
        int boilTicks = boilTicks();
        int newHeat = !full ? 0 : heated ? Math.min(heatLevel + 1, boilTicks) : Math.max(Math.min(
            heatLevel, boilTicks) - 1, 0);
        boolean newBoiling = full && heated && newHeat >= boilTicks;
        if (newHeat == heatLevel && newBoiling == boiling) {
            return;
        }
        heatLevel = newHeat;
        if (newBoiling != boiling) {
            boiling = newBoiling;
            changed();
        } else {
            setChanged();
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, CrucibleBlockEntity crucible) {
        if (!crucible.boiling || !state.getValue(CrucibleBlock.FULL)) {
            return;
        }
        RandomSource random = level.random;
        for (int i = 0; i < 2; i++) {
            level.addParticle(ParticleTypes.BUBBLE_POP,
                    pos.getX() + 0.15 + random.nextDouble() * 0.7, pos.getY() + CrucibleBlock.WATER_HEIGHT + 0.01,
                    pos.getZ() + 0.15 + random.nextDouble() * 0.7, 0, 0.02, 0);
        }
        if (random.nextInt(40) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5,
                    SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.4F,
                    0.9F + random.nextFloat() * 0.2F, false);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("heat", heatLevel);
        tag.putBoolean("boiling", boiling);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        heatLevel = tag.getInt("heat");
        boiling = tag.getBoolean("boiling");
    }

    protected void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
