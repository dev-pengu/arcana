package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.alchemy.Crucible;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.aspect.CombinationAspect;
import io.pengudev.arcana.common.block.CrucibleBlock;
import io.pengudev.arcana.common.recipe.alchemy.Alchemy;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.common.taint.TaintedGoo;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.AlchemyConfig;
import io.pengudev.arcana.recipe.AlchemyRecipe;
import io.pengudev.arcana.taint.GooForm;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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
    @Getter
    private int idleTicks;
    private int water;
    private final LazyOptional<IFluidHandler> fluidHandler = LazyOptional.of(PipeFilling::new);
    /**
     * Points of primal aspect decayed and not yet released, in each goo form: decay wastes a point at a time, and
     * goo is released a whole unit at a time, so the rest waits here.
     */
    private final float[] decayed = new float[GooForm.values().length];

    public CrucibleBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        water = state.getValue(CrucibleBlock.WATER) * CrucibleBlock.SEGMENT_MB;
    }

    public CrucibleBlockEntity(BlockPos pos, BlockState state) {
        this(ArcanaBlockEntities.CRUCIBLE.get(), pos, state);
    }

    public static int capacity() {
        return ConfigModules.get(AlchemyConfig.class).capacity;
    }

    @Override
    public int getCapacity() {
        return capacity();
    }

    public static int boilTicks() {
        return ConfigModules.get(AlchemyConfig.class).boilTicks;
    }

    @Override
    public int getBoilTicks() {
        return boilTicks();
    }

    @Override
    public int getWater() {
        matchBlockState();
        return water;
    }

    private void matchBlockState() {
        int segments = getBlockState().getValue(CrucibleBlock.WATER);
        if (CrucibleBlock.segments(water) != segments) {
            water = segments * CrucibleBlock.SEGMENT_MB;
        }
    }

    public void setWater(int millibuckets) {
        matchBlockState();
        int set = Mth.clamp(millibuckets, 0, WATER_CAPACITY);
        if (level == null || level.isClientSide || set == water) {
            return;
        }
        water = set;
        int segments = CrucibleBlock.segments(set);
        if (getBlockState().getValue(CrucibleBlock.WATER) != segments) {
            level.setBlock(worldPosition, getBlockState().setValue(CrucibleBlock.WATER, segments), Block.UPDATE_ALL);
        }
        changed();
    }

    @Override
    public boolean hasWater() {
        return getWater() > 0;
    }

    @Override
    public boolean fill(boolean simulate) {
        if (level == null || level.isClientSide || getWater() >= WATER_CAPACITY) {
            return false;
        }
        if (!simulate) {
            addWater(WATER_CAPACITY);
        }
        return true;
    }

    public int addWater(int millibuckets) {
        int before = getWater();
        if (level == null || level.isClientSide || millibuckets <= 0 || before >= WATER_CAPACITY) {
            return 0;
        }
        setWater(before + millibuckets);
        level.gameEvent(null, GameEvent.FLUID_PLACE, worldPosition);
        return water - before;
    }

    void boilAway(int millibuckets) {
        int before = getWater();
        if (level == null || level.isClientSide || before == 0) {
            return;
        }
        setWater(before - millibuckets);
        if (water == 0) {
            heatLevel = 0;
            boiling = false;
            level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F,
                    1.2F + level.random.nextFloat() * 0.4F);
            if (level instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.CLOUD, worldPosition.getX() + 0.5,
                        worldPosition.getY() + CrucibleBlock.waterHeight(0) + 0.1, worldPosition.getZ() + 0.5, 8,
                        0.2, 0.05, 0.2, 0.02);
            }
        }
        changed();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CrucibleBlockEntity crucible) {
        crucible.tick(state.getValue(CrucibleBlock.WATER) > 0, CrucibleBlock.isHeated(level, pos));
        if (crucible.boiling) {
            crucible.dissolveItems();
        }
        // Checked again to see if the previous action should halt decay from boiling over
        if (crucible.boiling) {
            crucible.decay();
        }
    }

    void dissolveItems() {
        if (level == null) {
            return;
        }
        AABB inside = CrucibleBlock.INSIDE.bounds().move(worldPosition);
        boolean dissolved = false;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, inside, Entity::isAlive)) {
            if (!boiling) {
                break;
            }
            if (item.getPersistentData().getBoolean(RESULT_TAG)) {
                continue;
            }
            if (item.getOwner() instanceof Player thrower && craftFrom(item, thrower)) {
                dissolved = true;
                if (!item.isAlive() || !boiling) {
                    continue;
                }
            }
            ItemStack stack = item.getItem();
            AspectList each = ArcanaAPI.get().aspect().getAspectsForStack(stack);
            if (each.isEmpty()) {
                continue;
            }
            overflow(fill(each.multiply(stack.getCount())));
            idleTicks = 0;
            item.discard();
            dissolved = true;
        }
        if (dissolved) {
            level.playSound(null, worldPosition, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 0.5F,
                    1.6F + level.random.nextFloat() * 0.4F);
            if (level instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.SPLASH, worldPosition.getX() + 0.5,
                        worldPosition.getY() + CrucibleBlock.waterHeight(getBlockState()) + 0.05,
                        worldPosition.getZ() + 0.5, 12,
                        0.2, 0.02, 0.2, 0.1);
            }
            changed();
        }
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
            idleTicks = 0;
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
        if (crafted) {
            boilAway(WATER_PER_CRAFT);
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
        wasteAll(worldPosition.above());
        if (hasWater()) {
            setWater(0);
            level.gameEvent(null, GameEvent.FLUID_PICKUP, worldPosition);
        }
        level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F,
                0.8F + level.random.nextFloat() * 0.4F);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.LARGE_SMOKE, worldPosition.getX() + 0.5,
                    worldPosition.getY() + CrucibleBlock.waterHeight(getBlockState()) + 0.1, worldPosition.getZ() + 0.5,
                    8, 0.2,
                    0.05, 0.2, 0.02);
        }
        changed();
        return true;
    }

    public void addAspects(AspectList added) {
        overflow(fill(added));
        idleTicks = 0;
        changed();
    }

    private AspectList fill(AspectList added) {
        float room = Math.max(0, capacity() - aspects.total());
        List<AspectStack> kept = new ArrayList<>();
        List<AspectStack> over = new ArrayList<>();
        for (AspectStack stack : added) {
            float taken = Math.min(stack.getAmount(), room);
            room -= taken;
            kept.add(new AspectStack(stack.getAspect(), taken));
            over.add(new AspectStack(stack.getAspect(), stack.getAmount() - taken));
        }
        aspects = aspects.add(AspectList.of(kept));
        return AspectList.of(over);
    }

    private void overflow(AspectList over) {
        if (!over.isEmpty()) {
            waste(over);
            boilAway(WATER_CAPACITY);
        }
    }

    private void waste(AspectList wasted) {
        if (level != null && !wasted.isEmpty()) {
            TaintedGoo.release(level, worldPosition.above(), wasted);
        }
    }

    public void wasteAll(BlockPos at) {
        if (level == null) {
            return;
        }
        TaintedGoo.release(level, at, aspects);
        for (GooForm form : GooForm.values()) {
            TaintedGoo.release(level, at, form, TaintedGoo.units(decayed[form.ordinal()]));
            decayed[form.ordinal()] = 0;
        }
        aspects = AspectList.EMPTY;
        idleTicks = 0;
    }

    void decay() {
        if (level == null || aspects.isEmpty()) {
            idleTicks = 0;
            return;
        }
        idleTicks++;
        AlchemyConfig config = ConfigModules.get(AlchemyConfig.class);
        if (idleTicks < config.decayDelayTicks || (idleTicks - config.decayDelayTicks) %
                config.decayIntervalTicks != 0) {
            setChanged();
            return;
        }
        List<AspectStack> stacks = aspects.stacks();
        AspectStack picked = stacks.get(level.random.nextInt(stacks.size()));
        Aspect aspect = picked.getAspect();
        float amount = Math.min(1, picked.getAmount());
        aspects = aspects.subtract(AspectList.of(new AspectStack(aspect, amount)));
        if (aspect instanceof CombinationAspect combination) {
            waste(fill(AspectList.of(new AspectStack(combination.parts().first().get(), amount),
                    new AspectStack(combination.parts().second().get(), amount))));
        } else {
            GooForm form = aspect.gooForm();
            float points = decayed[form.ordinal()] + amount;
            int units = (int) (points / TaintedGoo.POINTS_PER_UNIT);
            if (units > 0) {
                TaintedGoo.release(level, worldPosition.above(), form, units);
                points -= units * TaintedGoo.POINTS_PER_UNIT;
            }
            decayed[form.ordinal()] = points;
        }
        changed();
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, CrucibleBlockEntity crucible) {
        if (!crucible.boiling || state.getValue(CrucibleBlock.WATER) == 0) {
            return;
        }
        RandomSource random = level.random;
        for (int i = 0; i < 2; i++) {
            level.addParticle(ParticleTypes.BUBBLE_POP,
                    pos.getX() + 0.15 + random.nextDouble() * 0.7, pos.getY() + CrucibleBlock.waterHeight(state) + 0.01,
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
        tag.putInt("idle", idleTicks);
        tag.putInt("water", water);
        for (GooForm form : GooForm.values()) {
            if (decayed[form.ordinal()] > 0) {
                tag.putFloat("decayed_" + form.name().toLowerCase(Locale.ROOT), decayed[form.ordinal()]);
            }
        }
        if (!aspects.isEmpty()) {
            AspectList.CODEC.encodeStart(NbtOps.INSTANCE, aspects).result().ifPresent(nbt -> tag.put("aspects", nbt));
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        heatLevel = tag.getInt("heat");
        boiling = tag.getBoolean("boiling");
        idleTicks = tag.getInt("idle");
        water = tag.contains("water") ? tag.getInt("water") :
                getBlockState().getValue(CrucibleBlock.WATER) * CrucibleBlock.SEGMENT_MB;
        for (GooForm form : GooForm.values()) {
            decayed[form.ordinal()] = tag.getFloat("decayed_" + form.name().toLowerCase(Locale.ROOT));
        }
        aspects = tag.contains("aspects") ?
                AspectList.CODEC.parse(NbtOps.INSTANCE, tag.get("aspects")).result().orElse(AspectList.EMPTY) :
                AspectList.EMPTY;
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.FLUID_HANDLER) {
            return fluidHandler.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        fluidHandler.invalidate();
    }

    private final class PipeFilling implements IFluidHandler {

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            int held = getWater();
            return held > 0 ? new FluidStack(Fluids.WATER, held) : FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return WATER_CAPACITY;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return stack.getFluid().isSame(Fluids.WATER);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !isFluidValid(0, resource) || level == null || level.isClientSide) {
                return 0;
            }
            int room = Math.min(resource.getAmount(), WATER_CAPACITY - getWater());
            if (room <= 0) {
                return 0;
            }
            return action.execute() ? addWater(room) : room;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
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
