package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.alchemy.Crucible;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.common.block.CrucibleBlock;
import io.pengudev.arcana.common.recipe.alchemy.Alchemy;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.AlchemyConfig;
import io.pengudev.arcana.recipe.AlchemyRecipe;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;

import lombok.Getter;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class CrucibleBlockEntity extends BlockEntity implements Crucible {

    // Prevents a result item from being dissolved accidentally
    public static final String RESULT_TAG = "arcana:alchemy_result";

    @Getter
    private int heatLevel;
    @Getter
    private boolean boiling;
    @Getter
    private AspectList aspects = AspectList.EMPTY;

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
        if (crucible.boiling) {
            crucible.dissolveItems();
        }
        // TODO: add aspect degrading from compound -> primal -> flux
    }

    void dissolveItems() {
        if (level == null) {
            return;
        }
        AABB inside = CrucibleBlock.INSIDE.bounds().move(worldPosition);
        boolean dissolved = false;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, inside, Entity::isAlive)) {
            if (item.getPersistentData().getBoolean(RESULT_TAG)) {
                continue;
            }
            if (item.getOwner() instanceof Player thrower && craftFrom(item, thrower)) {
                dissolved = true;
                if (!item.isAlive()) {
                    continue;
                }
            }
            ItemStack stack = item.getItem();
            AspectList each = ArcanaAPI.get().aspect().getAspectsForStack(stack);
            if (each.isEmpty()) {
                continue;
            }
            aspects = aspects.add(each.multiply(stack.getCount()));
            item.discard();
            dissolved = true;
        }
        if (dissolved) {
            level.playSound(null, worldPosition, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 0.5F,
                    1.6F + level.random.nextFloat() * 0.4F);
            if (level instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.SPLASH, worldPosition.getX() + 0.5,
                        worldPosition.getY() + CrucibleBlock.WATER_HEIGHT + 0.05, worldPosition.getZ() + 0.5, 12,
                        0.2, 0.02, 0.2, 0.1);
            }
            changed();
        }
    }

    void tick(boolean full, boolean heated) {
        if (!full && !aspects.isEmpty()) {
            aspects = AspectList.EMPTY;
            changed();
        }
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

    public boolean craftFrom(ItemEntity item, Player thrower) {
        if (level == null) {
            return false;
        }
        ItemStack stack = item.getItem();
        boolean crafted = false;
        while (!stack.isEmpty()) {
            AlchemyRecipe recipe = Alchemy.find(level, stack, aspects, thrower);
            int times = recipe == null ? 0 : Math.min(stack.getCount(), Alchemy.timesAffordable(recipe, aspects));
            if (times <= 0) {
                break;
            }
            ItemStack result = recipe.assemble(new SimpleContainer(stack.copyWithCount(1)), level.registryAccess());
            aspects = aspects.subtract(recipe.aspects().multiply(times));
            stack.shrink(times);
            result.onCraftedBy(level, thrower, result.getCount() * times);
            throwOut(result, result.getCount() * times, thrower);
            crafted = true;
        }
        if (stack.isEmpty()) {
            item.discard();
        } else if (crafted) {
            item.setItem(stack);
        }
        return crafted;
    }

    private void throwOut(ItemStack result, int count, Player towards) {
        double x = worldPosition.getX() + 0.5;
        double y = worldPosition.getY() + 1.05;
        double z = worldPosition.getZ() + 0.5;
        double dx = towards.getX() - x;
        double dz = towards.getZ() - z;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1.0E-3) {
            dx = 1;
            dz = 0;
            length = 1;
        }
        while (count > 0) {
            int size = Math.min(count, result.getMaxStackSize());
            count -= size;
            ItemEntity thrown = new ItemEntity(level, x, y, z, result.copyWithCount(size), dx / length * 0.2, 0.3,
                    dz / length * 0.2);
            thrown.setDefaultPickUpDelay();
            thrown.getPersistentData().putBoolean(RESULT_TAG, true);
            level.addFreshEntity(thrown);
        }
    }

    public boolean empty() {
        if (level == null || (!hasWater() && aspects.isEmpty())) {
            return false;
        }
        // TODO: release the emptied aspects as flux gas instead of letting them vanish
        aspects = AspectList.EMPTY;
        if (hasWater()) {
            level.setBlock(worldPosition, getBlockState().setValue(CrucibleBlock.FULL, false), Block.UPDATE_ALL);
            level.gameEvent(null, GameEvent.FLUID_PICKUP, worldPosition);
        }
        level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F,
                0.8F + level.random.nextFloat() * 0.4F);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.LARGE_SMOKE, worldPosition.getX() + 0.5,
                    worldPosition.getY() + CrucibleBlock.WATER_HEIGHT + 0.1, worldPosition.getZ() + 0.5, 8, 0.2,
                    0.05, 0.2, 0.02);
        }
        changed();
        return true;
    }

    public void addAspects(AspectList added) {
        aspects = aspects.add(added);
        changed();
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
        if (!aspects.isEmpty()) {
            AspectList.CODEC.encodeStart(NbtOps.INSTANCE, aspects).result().ifPresent(nbt -> tag.put("aspects", nbt));
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        heatLevel = tag.getInt("heat");
        boiling = tag.getBoolean("boiling");
        aspects = tag.contains("aspects") ?
                AspectList.CODEC.parse(NbtOps.INSTANCE, tag.get("aspects")).result().orElse(AspectList.EMPTY) :
                AspectList.EMPTY;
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
