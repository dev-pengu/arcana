package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.alchemy.EssentiaHandler;
import io.pengudev.arcana.alchemy.EssentiaJar;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.aspect.TickingAspect;
import io.pengudev.arcana.common.alchemy.PipeNetworks;
import io.pengudev.arcana.common.alchemy.VacuumRequests;
import io.pengudev.arcana.common.block.JarBlock;
import io.pengudev.arcana.common.block.JarType;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.common.taint.TaintedGoo;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.AlchemyConfig;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class JarBlockEntity extends BlockEntity implements EssentiaJar {

    public static final String TAG_ASPECT = "Aspect";
    public static final String TAG_AMOUNT = "Amount";
    public static final String TAG_LABEL = "Label";
    private static final String TAG_LABEL_SIDE = "Side";
    private static final String TAG_LABEL_ASPECT = "Aspect";

    @Getter
    private Aspect aspect = Aspect.EMPTY;
    @Getter
    private int amount;
    @Getter
    private @Nullable Direction labelSide;
    private @Nullable Aspect labelAspect;
    @Getter
    private final JarType jarType;

    private final LazyOptional<EssentiaHandler> top = LazyOptional.of(Top::new);
    /**
     * What Jars transfer to/from
     */
    private @Nullable LazyOptional<EssentiaHandler> above;
    /** Vacuum jars: the pipe layout version the pipes were last marked toward this jar at. */
    private long markedVersion = -1;

    private float shownAmount;
    private float lastShownAmount;
    private boolean loaded;

    public JarBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        jarType = state.getBlock() instanceof JarBlock jar ? jar.getType() : JarType.NORMAL;
    }

    public JarBlockEntity(BlockPos pos, BlockState state) {
        this(ArcanaBlockEntities.JAR.get(), pos, state);
    }

    @Override
    public boolean voidsExcess() {
        return jarType.isVoidsExcess();
    }

    @Override
    public boolean isSecure() {
        return jarType.isSecure();
    }

    @Override
    public boolean hasLabel() {
        return labelSide != null;
    }

    @Override
    public @Nullable Aspect getLabelAspect() {
        return labelAspect;
    }

    public boolean isEmpty() {
        return amount <= 0;
    }

    public boolean isCreative() {
        return jarType.isCreative();
    }

    @Override
    public boolean accepts(Aspect aspect, Direction side) {
        if (side != Direction.UP || aspect == Aspect.EMPTY) {
            return false;
        }
        if (isCreative()) {
            return aspect == this.aspect;
        }
        if (labelAspect != null && labelAspect != aspect) {
            return false;
        }
        return isEmpty() || this.aspect == aspect;
    }

    @Override
    public int insert(Aspect aspect, int amount, Direction side, boolean simulate) {
        if (amount <= 0 || level == null || level.isClientSide || !accepts(aspect, side)) {
            return 0;
        }
        if (isCreative()) {
            return amount;
        }
        int added = Math.min(amount, CAPACITY - this.amount);
        if (added > 0 && !simulate) {
            this.aspect = aspect;
            this.amount += added;
            if (hasLabel() && labelAspect == null) {
                labelAspect = aspect;
            }
            changed();
        }
        return voidsExcess() ? amount : added;
    }

    @Override
    public int extract(Aspect aspect, int amount, Direction side, boolean simulate) {
        if (amount <= 0 || side != Direction.UP || level == null || level.isClientSide || isEmpty() ||
                this.aspect != aspect) {
            return 0;
        }
        int taken = Math.min(amount, this.amount);
        if (!simulate && !isCreative()) {
            this.amount -= taken;
            if (this.amount == 0) {
                this.aspect = Aspect.EMPTY;
            }
            changed();
        }
        return taken;
    }

    public boolean applyLabel(Direction side) {
        return applyLabel(side, null);
    }

    public boolean applyLabel(Direction side, @Nullable Aspect filter) {
        if (isCreative() || hasLabel() || !side.getAxis().isHorizontal() || filter != null && !isEmpty()) {
            return false;
        }
        labelSide = side;
        labelAspect = filter != null ? filter : isEmpty() ? null : aspect;
        changed();
        return true;
    }

    public void turnLabel(Direction side) {
        if (hasLabel() && side.getAxis().isHorizontal()) {
            labelSide = side;
            changed();
        }
    }

    public boolean removeLabel() {
        if (!hasLabel()) {
            return false;
        }
        labelSide = null;
        labelAspect = null;
        changed();
        return true;
    }

    public boolean dump() {
        if (level == null || isEmpty() || isCreative()) {
            return false;
        }
        if (!level.isClientSide) {
            TaintedGoo.release(level, worldPosition.above(), AspectList.of(new AspectStack(aspect, amount)));
        }
        aspect = Aspect.EMPTY;
        amount = 0;
        changed();
        return true;
    }

    public void setContents(Aspect aspect, int amount) {
        int set = Mth.clamp(amount, 0, CAPACITY);
        this.aspect = set == 0 ? Aspect.EMPTY : aspect;
        this.amount = this.aspect == Aspect.EMPTY ? 0 : set;
        changed();
    }

    public void setCreativeAspect(Aspect aspect) {
        if (isCreative()) {
            setContents(aspect, CAPACITY);
        }
    }

    public int comparatorSignal() {
        return isEmpty() ? 0 : Mth.ceil(amount * 15F / CAPACITY);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, JarBlockEntity jar) {
        if (!jar.jarType.isSecure() && jar.aspect instanceof TickingAspect ticking) {
            ticking.aspectTick(jar);
        }
        if (jar.jarType.getTransfer() == JarType.Transfer.PULL) {
            long version = PipeNetworks.version(level);
            if (jar.markedVersion != version) {
                jar.markedVersion = version;
                VacuumRequests.mark(level, pos, ConfigModules.get(AlchemyConfig.class).vacuumRange, version);
            }
        }
        if (jar.jarType.getTransfer() != JarType.Transfer.NONE) {
            AlchemyConfig config = ConfigModules.get(AlchemyConfig.class);
            if (Math.floorMod(level.getGameTime() + pos.hashCode(), config.jarTransferTicks) == 0) {
                jar.transfer(config.jarTransferAmount);
            }
        }
    }

    void transfer(int max) {
        above().ifPresent(handler -> transfer(handler, max));
    }

    public void transfer(EssentiaHandler handler, int max) {
        if (jarType.getTransfer() == JarType.Transfer.NONE || max <= 0) {
            return;
        }
        if (jarType.getTransfer() == JarType.Transfer.PUSH) {
            if (!isEmpty()) {
                Aspect pushed = aspect;
                int given = handler.insert(pushed, Math.min(max, amount), false);
                extract(pushed, given, Direction.UP, false);
            }
            return;
        }
        Aspect wanted = pullable(handler);
        if (wanted == null) {
            return;
        }
        int room = insert(wanted, max, Direction.UP, true);
        if (room > 0) {
            insert(wanted, handler.extract(wanted, room, false), Direction.UP, false);
        }
    }

    private @Nullable Aspect pullable(EssentiaHandler handler) {
        if (!isEmpty()) {
            return aspect;
        }
        if (labelAspect != null) {
            return labelAspect;
        }
        Set<Aspect> offered = handler.getAspects();
        return offered.isEmpty() ? null : offered.iterator().next();
    }

    private LazyOptional<EssentiaHandler> above() {
        LazyOptional<EssentiaHandler> found = above;
        if (found == null) {
            BlockEntity blockEntity = level == null ? null : level.getBlockEntity(worldPosition.above());
            found = blockEntity == null ? LazyOptional.empty() :
                    blockEntity.getCapability(EssentiaHandler.CAPABILITY, Direction.DOWN);
            LazyOptional<EssentiaHandler> cached = found;
            found.addListener(gone -> {
                if (above == cached) {
                    above = null;
                }
            });
            above = found;
        }
        return found;
    }

    public void forgetAbove() {
        above = null;
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == EssentiaHandler.CAPABILITY && side == Direction.UP) {
            return top.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        top.invalidate();
    }

    private final class Top implements EssentiaHandler {

        @Override
        public Set<Aspect> getAspects() {
            return isEmpty() ? Set.of() : Set.of(aspect);
        }

        @Override
        public int insert(Aspect aspect, int amount, boolean simulate) {
            return JarBlockEntity.this.insert(aspect, amount, Direction.UP, simulate);
        }

        @Override
        public int extract(Aspect aspect, int amount, boolean simulate) {
            return JarBlockEntity.this.extract(aspect, amount, Direction.UP, simulate);
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, JarBlockEntity jar) {
        jar.lastShownAmount = jar.shownAmount;
        float gap = jar.amount - jar.shownAmount;
        jar.shownAmount = Math.abs(gap) < 0.05F ? jar.amount : jar.shownAmount + gap * 0.25F;
    }

    public float shownFill(float partialTick) {
        return Mth.lerp(partialTick, lastShownAmount, shownAmount) / CAPACITY;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ResourceLocation id = aspect.id();
        if (!isEmpty() && id != null) {
            tag.putString(TAG_ASPECT, id.toString());
            tag.putInt(TAG_AMOUNT, amount);
        }
        if (labelSide != null) {
            CompoundTag label = new CompoundTag();
            label.putString(TAG_LABEL_SIDE, labelSide.getSerializedName());
            ResourceLocation labelId = labelAspect == null ? null : labelAspect.id();
            if (labelId != null) {
                label.putString(TAG_LABEL_ASPECT, labelId.toString());
            }
            tag.put(TAG_LABEL, label);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        Aspect read = readAspect(tag, TAG_ASPECT);
        int loadedAmount = Mth.clamp(tag.getInt(TAG_AMOUNT), 0, CAPACITY);
        aspect = read == null || loadedAmount == 0 ? Aspect.EMPTY : read;
        amount = aspect == Aspect.EMPTY ? 0 : loadedAmount;
        if (!loaded) {
            shownAmount = lastShownAmount = amount;
            loaded = true;
        }
        labelSide = null;
        labelAspect = null;
        if (tag.contains(TAG_LABEL, Tag.TAG_COMPOUND)) {
            CompoundTag label = tag.getCompound(TAG_LABEL);
            Direction side = Direction.byName(label.getString(TAG_LABEL_SIDE));
            labelSide = side != null && side.getAxis().isHorizontal() ? side : Direction.NORTH;
            labelAspect = readAspect(label, TAG_LABEL_ASPECT);
        }
    }

    private static @Nullable Aspect readAspect(CompoundTag tag, String key) {
        if (!tag.contains(key, Tag.TAG_STRING)) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(key));
        return id == null ? null : ArcanaAPI.get().aspect().get(id);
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
