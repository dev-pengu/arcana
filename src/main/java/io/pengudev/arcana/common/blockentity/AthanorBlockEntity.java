package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.block.AlembicBlock;
import io.pengudev.arcana.common.block.AthanorBlock;
import io.pengudev.arcana.common.block.JarBlock;
import io.pengudev.arcana.common.block.JarType;
import io.pengudev.arcana.common.item.EnchantedFilterItem;
import io.pengudev.arcana.common.menu.AthanorMenu;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.common.taint.TaintedGoo;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.AlchemyConfig;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class AthanorBlockEntity extends BlockEntity implements MenuProvider {

    public static final int INPUT_SLOT = 0;
    public static final int FUEL_SLOT = 1;
    public static final int FILTER_SLOT = 2;
    /** Holds an empty jar, which makes the pool bigger; a void jar also voids what an item gives over that. */
    public static final int JAR_SLOT = 3;
    public static final int SLOTS = 4;

    public static final int WATER_CAPACITY = 4000;
    public static final int MAX_ALEMBICS = 5;
    public static final float SPEED_PER_LEVEL = 0.25F;

    @Getter
    private final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return accepts(slot, stack, getStackInSlot(FILTER_SLOT), getStackInSlot(JAR_SLOT));
        }

        @Override
        public int getSlotLimit(int slot) {
            return slotLimit(slot);
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (slot == INPUT_SLOT && !ItemStack.isSameItemSameTags(getStackInSlot(INPUT_SLOT), digesting)) {
                progress = 0;
                digesting = getStackInSlot(INPUT_SLOT).copyWithCount(1);
            }
            setChanged();
        }
    };
    private final LazyOptional<IItemHandler> automation = LazyOptional.of(Automation::new);
    private final LazyOptional<IFluidHandler> waterHandler = LazyOptional.of(WaterFilling::new);
    /** The essentia it holds, by aspect, oldest aspect first. */
    private final LinkedHashMap<Aspect, Integer> pool = new LinkedHashMap<>();
    /** The aspect it's pushing into its alembics, or would be: shown over its pool. */
    @Getter
    private Aspect pushing = Aspect.EMPTY;
    /** The part of a unit of each aspect left over from items so far, added to the next item's. */
    private final Map<Aspect, Float> leftovers = new LinkedHashMap<>();
    /** The kind of item being digested, so changing it starts over. */
    private ItemStack digesting = ItemStack.EMPTY;
    @Getter
    private int burnTicks;
    @Getter
    private int maxBurnTicks;
    @Getter
    private int progress;
    @Getter
    private int water;
    private int transferCooldown;
    @Getter
    private boolean venting;

    public AthanorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public AthanorBlockEntity(BlockPos pos, BlockState state) {
        this(ArcanaBlockEntities.ATHANOR.get(), pos, state);
    }

    // Slots

    public static boolean accepts(int slot, ItemStack stack, ItemStack filter, ItemStack jar) {
        return switch (slot) {
            case INPUT_SLOT -> hasAspects(stack) && canHold(stack, filter, jar);
            case FUEL_SLOT -> isFuel(stack);
            case FILTER_SLOT -> stack.getItem() instanceof EnchantedFilterItem;
            case JAR_SLOT -> isSizeJar(stack);
            default -> false;
        };
    }

    public static int slotLimit(int slot) {
        return slot == FILTER_SLOT || slot == JAR_SLOT ? 1 : 64;
    }

    public static boolean isFuel(ItemStack stack) {
        return burnTime(stack) > 0;
    }

    public static boolean hasAspects(ItemStack stack) {
        return !stack.isEmpty() && !ArcanaAPI.get().aspect().getAspectsForStack(stack).isEmpty();
    }

    public static boolean isSizeJar(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof JarBlock jar) ||
                jar.getType().isCreative()) {
            return false;
        }
        CompoundTag data = BlockItem.getBlockEntityData(stack);
        return data == null || data.getInt(JarBlockEntity.TAG_AMOUNT) <= 0;
    }

    private static JarType jarType(ItemStack jar) {
        return isSizeJar(jar) && jar.getItem() instanceof BlockItem item && item.getBlock() instanceof JarBlock block ?
                block.getType() : null;
    }

    public static int capacity(ItemStack jar) {
        AlchemyConfig config = config();
        return config.athanorCapacity + (jarType(jar) != null ? config.athanorJarCapacity : 0);
    }

    public static boolean voids(ItemStack jar) {
        JarType type = jarType(jar);
        return type != null && type.isVoidsExcess();
    }

    public static boolean canHold(ItemStack stack, ItemStack filter, ItemStack jar) {
        if (voids(jar)) {
            return true;
        }
        float efficiency = efficiency(EnchantedFilterItem.efficiencyOf(filter));
        int most = 0;
        for (AspectStack aspect : ArcanaAPI.get().aspect().getAspectsForStack(stack)) {
            most += (int) Math.ceil(aspect.getAmount() * efficiency - 1.0E-4F);
        }
        return most <= capacity(jar);
    }

    private static int burnTime(ItemStack stack) {
        return ForgeHooks.getBurnTime(stack, null);
    }

    private static AlchemyConfig config() {
        return ConfigModules.get(AlchemyConfig.class);
    }

    public boolean isBurning() {
        return burnTicks > 0;
    }

    // The pool

    public int capacity() {
        return capacity(inventory.getStackInSlot(JAR_SLOT));
    }

    public boolean voids() {
        return voids(inventory.getStackInSlot(JAR_SLOT));
    }

    public Map<Aspect, Integer> getPool() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(pool));
    }

    public int poolTotal() {
        int total = 0;
        for (int amount : pool.values()) {
            total += amount;
        }
        return total;
    }

    public int poolAmount(Aspect aspect) {
        return pool.getOrDefault(aspect, 0);
    }

    public void setPool(Aspect aspect, int amount) {
        if (amount <= 0) {
            pool.remove(aspect);
        } else {
            pool.put(aspect, amount);
        }
        poolChanged();
    }

    private void take(Aspect aspect, int amount) {
        int left = poolAmount(aspect) - amount;
        if (left <= 0) {
            pool.remove(aspect);
        } else {
            pool.put(aspect, left);
        }
    }

    // Enchanted filter

    public int filterEfficiency() {
        return EnchantedFilterItem.efficiencyOf(inventory.getStackInSlot(FILTER_SLOT));
    }

    public int filterSpeed() {
        return EnchantedFilterItem.speedOf(inventory.getStackInSlot(FILTER_SLOT));
    }

    public float efficiency() {
        return efficiency(filterEfficiency());
    }

    public static float efficiency(int level) {
        AlchemyConfig config = config();
        return Mth.clamp((float) (config.athanorEfficiency + level * config.athanorEfficiencyPerLevel), 0, 1);
    }

    public int operationTicks() {
        return operationTicks(filterSpeed(), fuelSpeedMultiplier());
    }

    public static int operationTicks(int speed, float fuelSpeed) {
        float factor = Math.max(SPEED_PER_LEVEL, 1 - speed * SPEED_PER_LEVEL);
        return Math.max(1, Math.round(config().athanorTicks * factor / fuelSpeed));
    }

    // TODO: alumentum doubles the speed once it exists
    protected float fuelSpeedMultiplier() {
        return 1;
    }

    // Alembics

    public List<AlembicBlockEntity> alembics() {
        List<AlembicBlockEntity> alembics = new ArrayList<>();
        if (level == null) {
            return alembics;
        }
        for (int i = 1; i <= MAX_ALEMBICS; i++) {
            if (!(level.getBlockEntity(worldPosition.above(i)) instanceof AlembicBlockEntity alembic)) {
                break;
            }
            alembics.add(alembic);
        }
        return alembics;
    }

    void pushToAlembics(int amount) {
        List<AlembicBlockEntity> alembics = alembics();
        if (alembics.isEmpty()) {
            return;
        }
        if (venting) {
            ventUnwanted(alembics);
        }
        Aspect chosen = null;
        for (Aspect aspect : pool.keySet()) {
            if (hasRoomFor(alembics, aspect)) {
                chosen = aspect;
                break;
            }
        }
        Aspect shown = chosen != null ? chosen : pool.isEmpty() ? Aspect.EMPTY : pool.keySet().iterator().next();
        boolean changed = shown != pushing;
        pushing = shown;
        if (chosen != null) {
            int left = Math.min(amount, poolAmount(chosen));
            for (int pass = 0; pass < 3 && left > 0; pass++) {
                for (AlembicBlockEntity alembic : alembics) {
                    if (left <= 0) {
                        break;
                    }
                    boolean matches = switch (pass) {
                        case 0 -> !alembic.isEmpty() && alembic.getAspect() == chosen;
                        case 1 -> alembic.isEmpty() && alembic.getFilter() == chosen;
                        default -> alembic.isEmpty() && !alembic.isLocked();
                    };
                    if (matches) {
                        int put = alembic.fill(chosen, left);
                        take(chosen, put);
                        left -= put;
                        changed |= put > 0;
                    }
                }
            }
        }
        if (changed) {
            poolChanged();
        }
    }

    private static boolean hasRoomFor(List<AlembicBlockEntity> alembics, Aspect aspect) {
        for (AlembicBlockEntity alembic : alembics) {
            if (alembic.room(aspect) > 0) {
                return true;
            }
        }
        return false;
    }

    public void setVenting(boolean venting) {
        this.venting = venting;
        setChanged();
    }

    private static boolean hasPlaceFor(List<AlembicBlockEntity> alembics, Aspect aspect) {
        for (AlembicBlockEntity alembic : alembics) {
            if ((!alembic.isEmpty() && alembic.getAspect() == aspect) || alembic.getFilter() == aspect ||
                    (alembic.isEmpty() && !alembic.isLocked())) {
                return true;
            }
        }
        return false;
    }

    private void ventUnwanted(List<AlembicBlockEntity> alembics) {
        List<AspectStack> vented = new ArrayList<>();
        for (Aspect aspect : List.copyOf(pool.keySet())) {
            if (!hasPlaceFor(alembics, aspect)) {
                vented.add(new AspectStack(aspect, pool.remove(aspect)));
            }
        }
        if (!vented.isEmpty()) {
            poolChanged();
        }
        vent(alembics, vented);
    }

    private void vent(List<AlembicBlockEntity> alembics, List<AspectStack> essentia) {
        if (level == null || essentia.isEmpty() || alembics.isEmpty()) {
            return;
        }
        TaintedGoo.release(level, alembics.get(alembics.size() - 1).aboveStack(), AspectList.of(essentia));
        setChanged();
    }

    public int alembicCount() {
        if (level == null) {
            return 0;
        }
        int count = 0;
        while (count < MAX_ALEMBICS &&
                level.getBlockState(worldPosition.above(count + 1)).getBlock() instanceof AlembicBlock) {
            count++;
        }
        return count;
    }

    // Water

    public int addWater(int amount) {
        int added = Math.min(Math.max(0, amount), WATER_CAPACITY - water);
        if (added > 0) {
            water += added;
            setChanged();
        }
        return added;
    }

    // Working

    public boolean canWork() {
        ItemStack input = inventory.getStackInSlot(INPUT_SLOT);
        if (input.isEmpty() || water < config().athanorWaterPerItem || alembicCount() <= 0) {
            return false;
        }
        int gives = total(extract(ArcanaAPI.get().aspect().getAspectsForStack(input)).whole);
        return gives <= capacity() && (venting || poolTotal() + gives <= capacity());
    }

    private static int total(Map<Aspect, Integer> essentia) {
        int total = 0;
        for (int amount : essentia.values()) {
            total += amount;
        }
        return total;
    }

    private Extraction extract(AspectList aspects) {
        float efficiency = efficiency();
        Map<Aspect, Integer> whole = new LinkedHashMap<>();
        Map<Aspect, Float> left = new LinkedHashMap<>(leftovers);
        for (AspectStack stack : aspects) {
            float total = left.getOrDefault(stack.getAspect(), 0F) + stack.getAmount() * efficiency;
            int units = (int) Math.floor(total + 1.0E-4F);
            if (units > 0) {
                whole.put(stack.getAspect(), units);
            }
            float rest = Math.max(0, total - units);
            if (rest > 1.0E-4F) {
                left.put(stack.getAspect(), rest);
            } else {
                left.remove(stack.getAspect());
            }
        }
        if (voids()) {
            whole = trimmed(whole, capacity());
        }
        return new Extraction(whole, left);
    }

    public static Map<Aspect, Integer> trimmed(Map<Aspect, Integer> essentia, int limit) {
        int total = total(essentia);
        if (total <= limit) {
            return essentia;
        }
        Map<Aspect, Integer> kept = new LinkedHashMap<>();
        Map<Aspect, Double> lost = new LinkedHashMap<>();
        int sum = 0;
        for (Map.Entry<Aspect, Integer> entry : essentia.entrySet()) {
            double exact = (double) entry.getValue() * limit / total;
            int units = (int) Math.floor(exact);
            kept.put(entry.getKey(), units);
            lost.put(entry.getKey(), exact - units);
            sum += units;
        }
        List<Aspect> byLoss = new ArrayList<>(lost.keySet());
        byLoss.sort(Comparator.comparingDouble((Aspect aspect) -> lost.get(aspect)).reversed());
        for (int i = 0; sum < limit && i < byLoss.size(); i++, sum++) {
            kept.merge(byLoss.get(i), 1, Integer::sum);
        }
        kept.values().removeIf(units -> units <= 0);
        return kept;
    }

    private record Extraction(Map<Aspect, Integer> whole, Map<Aspect, Float> leftovers) {}

    private List<AspectStack> store(Map<Aspect, Integer> essentia) {
        List<AspectStack> overflow = new ArrayList<>();
        int room = capacity() - poolTotal();
        for (Map.Entry<Aspect, Integer> entry : essentia.entrySet()) {
            int put = Math.max(0, Math.min(room, entry.getValue()));
            if (put > 0) {
                pool.merge(entry.getKey(), put, Integer::sum);
                room -= put;
            }
            if (entry.getValue() > put) {
                overflow.add(new AspectStack(entry.getKey(), entry.getValue() - put));
            }
        }
        return overflow;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AthanorBlockEntity athanor) {
        athanor.tick(state);
    }

    void tick(BlockState state) {
        if (--transferCooldown <= 0) {
            transferCooldown = config().athanorTransferTicks;
            pushToAlembics(config().athanorTransferAmount);
        }
        boolean wasBurning = isBurning();
        if (burnTicks > 0) {
            burnTicks--;
        }
        boolean canWork = canWork();
        if (burnTicks == 0 && canWork) {
            lightNext();
        }
        if (canWork && isBurning()) {
            if (++progress >= operationTicks()) {
                finishItem();
            }
            setChanged();
        } else if (!canWork && progress > 0) {
            progress = 0;
            setChanged();
        }
        if (wasBurning != isBurning()) {
            setChanged();
        }
        if (level != null && state.getValue(AthanorBlock.LIT) != isBurning()) {
            level.setBlock(worldPosition, state.setValue(AthanorBlock.LIT, isBurning()), Block.UPDATE_ALL);
        }
    }

    private void finishItem() {
        ItemStack input = inventory.getStackInSlot(INPUT_SLOT);
        Extraction extraction = extract(ArcanaAPI.get().aspect().getAspectsForStack(input));
        vent(alembics(), store(extraction.whole));
        poolChanged();
        leftovers.clear();
        leftovers.putAll(extraction.leftovers);
        water -= config().athanorWaterPerItem;
        progress = 0;
        input.shrink(1);
        if (input.isEmpty()) {
            inventory.setStackInSlot(INPUT_SLOT, ItemStack.EMPTY);
        }
    }

    private void lightNext() {
        ItemStack fuel = inventory.getStackInSlot(FUEL_SLOT);
        int time = burnTime(fuel);
        if (time <= 0) {
            return;
        }
        burnTicks = time;
        maxBurnTicks = time;
        if (fuel.hasCraftingRemainingItem() && fuel.getCount() == 1) {
            inventory.setStackInSlot(FUEL_SLOT, fuel.getCraftingRemainingItem());
        } else {
            inventory.extractItem(FUEL_SLOT, 1, false);
        }
    }

    public void releasePool(BlockPos at) {
        if (level == null || pool.isEmpty()) {
            return;
        }
        List<AspectStack> held = new ArrayList<>();
        pool.forEach((aspect, amount) -> held.add(new AspectStack(aspect, amount)));
        pool.clear();
        TaintedGoo.release(level, at, AspectList.of(held));
        poolChanged();
    }

    private void poolChanged() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public void dropContents() {
        if (level == null) {
            return;
        }
        for (int slot = 0; slot < SLOTS; slot++) {
            Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                    worldPosition.getZ() + 0.5, inventory.getStackInSlot(slot).copy());
            inventory.setStackInSlot(slot, ItemStack.EMPTY);
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AthanorMenu(id, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", inventory.serializeNBT());
        tag.putInt("BurnTicks", burnTicks);
        tag.putInt("MaxBurnTicks", maxBurnTicks);
        tag.putInt("Progress", progress);
        tag.putInt("Water", water);
        tag.putBoolean("Venting", venting);
        savePool(tag);
        AspectList.CODEC.encodeStart(NbtOps.INSTANCE, AspectList.of(leftovers.entrySet().stream()
                .map(entry -> new AspectStack(entry.getKey(), entry.getValue())).toList())).result()
                .ifPresent(nbt -> tag.put("Leftovers", nbt));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        inventory.deserializeNBT(tag.getCompound("Items"));
        digesting = inventory.getStackInSlot(INPUT_SLOT).copyWithCount(1);
        burnTicks = Math.max(0, tag.getInt("BurnTicks"));
        maxBurnTicks = Math.max(burnTicks, tag.getInt("MaxBurnTicks"));
        progress = Math.max(0, tag.getInt("Progress"));
        water = Mth.clamp(tag.getInt("Water"), 0, WATER_CAPACITY);
        venting = tag.getBoolean("Venting");
        loadPool(tag);
        leftovers.clear();
        if (tag.contains("Leftovers")) {
            AspectList.CODEC.parse(NbtOps.INSTANCE, tag.get("Leftovers")).result()
                    .ifPresent(list -> list.forEach(stack -> leftovers.put(stack.getAspect(), stack.getAmount())));
        }
    }

    private void savePool(CompoundTag tag) {
        ListTag saved = new ListTag();
        pool.forEach((aspect, amount) -> {
            ResourceLocation id = aspect.id();
            if (id != null) {
                CompoundTag entry = new CompoundTag();
                entry.putString("Aspect", id.toString());
                entry.putInt("Amount", amount);
                saved.add(entry);
            }
        });
        tag.put("Pool", saved);
        ResourceLocation pushingId = pushing.id();
        if (pushing != Aspect.EMPTY && pushingId != null) {
            tag.putString("Pushing", pushingId.toString());
        }
    }

    private void loadPool(CompoundTag tag) {
        pool.clear();
        ListTag saved = tag.getList("Pool", Tag.TAG_COMPOUND);
        for (int i = 0; i < saved.size(); i++) {
            CompoundTag entry = saved.getCompound(i);
            Aspect aspect = aspectNamed(entry.getString("Aspect"));
            int amount = entry.getInt("Amount");
            if (aspect != Aspect.EMPTY && amount > 0) {
                pool.merge(aspect, amount, Integer::sum);
            }
        }
        pushing = aspectNamed(tag.getString("Pushing"));
    }

    private static Aspect aspectNamed(String name) {
        ResourceLocation id = ResourceLocation.tryParse(name);
        Aspect aspect = id == null || name.isEmpty() ? null : ArcanaAPI.get().aspect().get(id);
        return aspect == null ? Aspect.EMPTY : aspect;
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        savePool(tag);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        loadPool(tag);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        CompoundTag tag = packet.getTag();
        if (tag != null) {
            loadPool(tag);
        }
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.ITEM_HANDLER) {
            return automation.cast();
        }
        if (capability == ForgeCapabilities.FLUID_HANDLER) {
            return waterHandler.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        automation.invalidate();
        waterHandler.invalidate();
    }

    private class Automation implements IItemHandler {

        private static final int[] SLOT_ORDER = { FUEL_SLOT, INPUT_SLOT };

        @Override
        public int getSlots() {
            return SLOT_ORDER.length;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inventory.getStackInSlot(SLOT_ORDER[slot]);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return inventory.insertItem(SLOT_ORDER[slot], stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            int real = SLOT_ORDER[slot];
            return real != FUEL_SLOT || isFuel(inventory.getStackInSlot(real)) ? ItemStack.EMPTY :
                    inventory.extractItem(real, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return inventory.getSlotLimit(SLOT_ORDER[slot]);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return inventory.isItemValid(SLOT_ORDER[slot], stack);
        }
    }

    private final class WaterFilling implements IFluidHandler {

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return water > 0 ? new FluidStack(Fluids.WATER, water) : FluidStack.EMPTY;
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
            int room = Math.min(resource.getAmount(), WATER_CAPACITY - water);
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
}
