package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.alchemy.EssentiaHandler;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.alchemy.PipeNetworks;
import io.pengudev.arcana.common.alchemy.VacuumRequests;
import io.pengudev.arcana.common.block.BaseEssentiaPipeBlock;
import io.pengudev.arcana.common.block.JarType;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.common.taint.TaintedGoo;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * An essentia pipe's contents: one packet of up to {@link #CAPACITY} units of one aspect, travelling one way.
 *
 * <p>
 * Every {@link #stepTicks()} ticks the packet tries to move one block. It goes, in order of preference: forward;
 * at a wall, down, a random horizontal, then up; and last, back the way it came. A connected pipe takes what fits
 * and the rest stays; anything else with an {@link EssentiaHandler} takes what it can and the rest bounces back. A
 * pipe of another aspect, or a handler that takes none, is a wall. With nowhere to go the pipe is <em>clogged</em>:
 * it keeps trying, and frees itself once somewhere opens up, or the player releases the essentia.
 */
@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EssentiaPipeBlockEntity extends BlockEntity implements CuttablePipe {

    public static final int CAPACITY = 5;
    public static final int STEP_TICKS = 5;

    private static final Direction[] HORIZONTALS = { Direction.NORTH, Direction.EAST, Direction.SOUTH,
            Direction.WEST };

    @Getter
    private Aspect aspect = Aspect.EMPTY;
    @Getter
    private int amount;
    @Getter
    private Direction travel = Direction.NORTH;
    @Getter
    private boolean clogged;
    private int cooldown;

    /**
     * The vacuum jar this pipe leads to, the way toward it and how many pipes away, as marked by
     * {@link VacuumRequests}, and the pipe layout version the mark is good for. Not saved: marked again after a
     * restart.
     */
    private @Nullable BlockPos requester;
    private Direction towardRequester = Direction.DOWN;
    private int requestDistance = Integer.MAX_VALUE;
    private long requestVersion = -1;

    @SuppressWarnings("unchecked")
    private final LazyOptional<EssentiaHandler>[] sides = Util.make(new LazyOptional[6], array -> {
        for (Direction side : Direction.values()) {
            array[side.get3DDataValue()] = LazyOptional.of(() -> new Side(side));
        }
    });

    public EssentiaPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public EssentiaPipeBlockEntity(BlockPos pos, BlockState state) {
        this(ArcanaBlockEntities.ESSENTIA_PIPE.get(), pos, state);
    }

    public boolean isEmpty() {
        return amount <= 0;
    }

    protected int stepTicks() {
        return STEP_TICKS;
    }

    protected boolean syncsContents() {
        return false;
    }

    protected List<Direction> route(Direction travel, RandomSource random) {
        List<Direction> order = usualRoute(travel, random);
        Direction requested = requestedSide(aspect);
        if (requested != null) {
            order.remove(requested);
            order.add(0, requested);
        }
        BlockState state = level == null ? getBlockState() : level.getBlockState(worldPosition);
        Direction preferred = level != null && state.getBlock() instanceof BaseEssentiaPipeBlock pipe ?
                pipe.preferredSide(state, level, worldPosition, aspect) : null;
        if (preferred != null) {
            order.remove(preferred);
            order.add(0, preferred);
        }
        return order;
    }

    protected List<Direction> usualRoute(Direction travel, RandomSource random) {
        List<Direction> order = new ArrayList<>(6);
        order.add(travel);
        Direction back = travel.getOpposite();
        if (travel != Direction.DOWN && back != Direction.DOWN) {
            order.add(Direction.DOWN);
        }
        int start = random.nextInt(HORIZONTALS.length);
        for (int i = 0; i < HORIZONTALS.length; i++) {
            Direction side = HORIZONTALS[(start + i) % HORIZONTALS.length];
            if (side != travel && side != back) {
                order.add(side);
            }
        }
        if (travel != Direction.UP && back != Direction.UP) {
            order.add(Direction.UP);
        }
        order.add(back);
        return order;
    }

    /**
     * Marks this pipe as leading to a vacuum jar, unless it already leads to a nearer one at the same layout
     * version.
     *
     * @return whether the mark was taken
     */
    public boolean offerRequest(BlockPos jar, Direction toward, int distance, long version) {
        if (requestVersion == version && requestDistance <= distance) {
            return false;
        }
        requester = jar.immutable();
        towardRequester = toward;
        requestDistance = distance;
        requestVersion = version;
        return true;
    }

    public int requestDistance() {
        return requester == null ? Integer.MAX_VALUE : requestDistance;
    }

    public @Nullable Direction requestedSide(Aspect aspect) {
        if (requester == null || level == null || aspect == Aspect.EMPTY ||
                requestVersion != PipeNetworks.version(level)) {
            return null;
        }
        return level.getBlockEntity(requester) instanceof JarBlockEntity jar &&
                jar.getJarType().getTransfer() == JarType.Transfer.PULL &&
                jar.insert(aspect, 1, Direction.UP, true) > 0 ? towardRequester : null;
    }

    public int receive(Aspect aspect, int amount, Direction travel, boolean simulate) {
        if (amount <= 0 || aspect == Aspect.EMPTY || level == null || level.isClientSide ||
                !isEmpty() && this.aspect != aspect) {
            return 0;
        }
        BlockState state = level.getBlockState(worldPosition);
        if (!(state.getBlock() instanceof BaseEssentiaPipeBlock pipe) ||
                !pipe.canEnter(state, level, worldPosition, travel, aspect)) {
            return 0;
        }
        int taken = Math.min(amount, CAPACITY - this.amount);
        if (taken > 0 && !simulate) {
            if (isEmpty()) {
                this.travel = travel;
                cooldown = stepTicks();
            } else if (this.travel == travel.getOpposite()) {
                // Head on: it turns and goes the way the incoming essentia was going. Kept heading back where that
                // came from, two pipes could hand the same essentia back and forth forever, neither emptying to
                // pick a new way
                this.travel = travel;
            }
            this.aspect = aspect;
            this.amount += taken;
            changed(syncsContents());
        }
        return taken;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, EssentiaPipeBlockEntity pipe) {
        pipe.tick();
    }

    protected void tick() {
        if (isEmpty() || --cooldown > 0) {
            return;
        }
        cooldown = stepTicks();
        step();
    }

    void step() {
        if (level == null || isEmpty()) {
            return;
        }
        BlockState state = level.getBlockState(worldPosition);
        if (!(state.getBlock() instanceof BaseEssentiaPipeBlock pipeBlock)) {
            return;
        }
        for (Direction side : route(travel, level.random)) {
            if (!pipeBlock.canLeave(state, level, worldPosition, side, aspect)) {
                continue;
            }
            BlockEntity next = level.getBlockEntity(worldPosition.relative(side));
            if (next == null) {
                continue;
            }
            int moved;
            boolean intoPipe = next instanceof EssentiaPipeBlockEntity;
            if (next instanceof EssentiaPipeBlockEntity pipe) {
                moved = pipe.receive(aspect, amount, side, false);
            } else {
                moved = next.getCapability(EssentiaHandler.CAPABILITY, side.getOpposite())
                        .map(handler -> handler.insert(aspect, amount, false)).orElse(0);
            }
            if (moved <= 0) {
                continue;
            }
            amount -= moved;
            if (amount <= 0) {
                aspect = Aspect.EMPTY;
                amount = 0;
            } else if (!intoPipe) {
                travel = side.getOpposite();
            } else {
                // The rest follows the part that left. Kept heading its old way, essentia that never empties out never
                // picks a new way, and two pipes can swap part of it forever while the way on waits as a last resort
                travel = side;
            }
            boolean wasClogged = clogged;
            clogged = false;
            changed(wasClogged || syncsContents());
            return;
        }
        if (!clogged) {
            clogged = true;
            changed(true);
        }
    }

    public boolean release(BlockPos at) {
        if (level == null || isEmpty()) {
            return false;
        }
        if (!level.isClientSide) {
            TaintedGoo.release(level, at, AspectList.of(new AspectStack(aspect, amount)));
        }
        aspect = Aspect.EMPTY;
        amount = 0;
        clogged = false;
        changed(true);
        return true;
    }

    /** Its cut sides, a bit per side, see {@link CuttablePipe}. */
    private int cut;

    @Override
    public boolean isCut(Direction side) {
        return CuttablePipe.has(cut, side);
    }

    @Override
    public void setCut(Direction side, boolean cut) {
        this.cut = CuttablePipe.with(this.cut, side, cut);
        changed(true);
    }

    /** Takes its contents and cut sides out, for the pipe that replaces it. */
    public CompoundTag takeContents() {
        CompoundTag tag = new CompoundTag();
        saveContents(tag);
        tag.putByte(TAG, (byte) cut);
        aspect = Aspect.EMPTY;
        amount = 0;
        clogged = false;
        setChanged();
        return tag;
    }

    public void adoptContents(CompoundTag tag) {
        loadContents(tag);
        cut = tag.getByte(TAG);
        changed(true);
    }

    public void setContents(Aspect aspect, int amount, Direction travel) {
        int set = Mth.clamp(amount, 0, CAPACITY);
        this.aspect = set == 0 ? Aspect.EMPTY : aspect;
        this.amount = this.aspect == Aspect.EMPTY ? 0 : set;
        this.travel = travel;
        cooldown = stepTicks();
        clogged = false;
        changed(true);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == EssentiaHandler.CAPABILITY && side != null) {
            return sides[side.get3DDataValue()].cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<EssentiaHandler> side : sides) {
            side.invalidate();
        }
    }

    private final class Side implements EssentiaHandler {

        private final Direction side;

        Side(Direction side) {
            this.side = side;
        }

        @Override
        public Set<Aspect> getAspects() {
            return Set.of();
        }

        @Override
        public int insert(Aspect aspect, int amount, boolean simulate) {
            return isCut(side) ? 0 : receive(aspect, amount, side.getOpposite(), simulate);
        }

        @Override
        public int extract(Aspect aspect, int amount, boolean simulate) {
            return 0;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        saveContents(tag);
        if (cut != 0) {
            tag.putByte(TAG, (byte) cut);
        }
    }

    private void saveContents(CompoundTag tag) {
        ResourceLocation id = aspect.id();
        if (!isEmpty() && id != null) {
            tag.putString("Aspect", id.toString());
            tag.putInt("Amount", amount);
            tag.putString("Travel", travel.getSerializedName());
            tag.putInt("Cooldown", cooldown);
            tag.putBoolean("Clogged", clogged);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        loadContents(tag);
        cut = tag.getByte(TAG);
    }

    protected void loadContents(CompoundTag tag) {
        ResourceLocation id = tag.contains("Aspect", Tag.TAG_STRING) ? ResourceLocation.tryParse(
                tag.getString("Aspect")) : null;
        Aspect read = id == null ? null : ArcanaAPI.get().aspect().get(id);
        int readAmount = Mth.clamp(tag.getInt("Amount"), 0, CAPACITY);
        aspect = read == null || readAmount == 0 ? Aspect.EMPTY : read;
        amount = aspect == Aspect.EMPTY ? 0 : readAmount;
        Direction readTravel = Direction.byName(tag.getString("Travel"));
        travel = readTravel == null ? Direction.NORTH : readTravel;
        cooldown = tag.getInt("Cooldown");
        clogged = tag.getBoolean("Clogged");
    }

    protected void changed(boolean sync) {
        setChanged();
        if (sync && level != null && !level.isClientSide) {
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
