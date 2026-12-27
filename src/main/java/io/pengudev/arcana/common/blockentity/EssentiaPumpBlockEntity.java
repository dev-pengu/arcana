package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.alchemy.AspectFilter;
import io.pengudev.arcana.alchemy.EssentiaHandler;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.block.EssentiaPumpBlock;
import io.pengudev.arcana.common.item.EnchantedFilterItem;
import io.pengudev.arcana.common.menu.EssentiaPumpMenu;
import io.pengudev.arcana.common.recipe.CustomTags;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.AlchemyConfig;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EssentiaPumpBlockEntity extends EssentiaPipeBlockEntity implements MenuProvider {

    public static final int FILTER_SLOT = 0;
    public static final int UPGRADE_SLOT = 1;
    public static final int SLOTS = 2;
    public static final int FLOW_SECONDS = 5;
    public static final int BASE_DRAW = 2;

    @Getter
    private final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isValidFor(slot, stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private int pumpCooldown;
    /**
     * Units drawn in each of the last {@value #FLOW_SECONDS} whole seconds, plus the second under way at
     * {@link #flowSecond}, which the flow leaves out until it's over.
     */
    private final int[] flowBySecond = new int[FLOW_SECONDS + 1];
    private int flowSecond;
    private int flowTicks;

    public EssentiaPumpBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public EssentiaPumpBlockEntity(BlockPos pos, BlockState state) {
        this(ArcanaBlockEntities.ESSENTIA_PUMP.get(), pos, state);
    }

    public static boolean isValidFor(int slot, ItemStack stack) {
        return slot == FILTER_SLOT ? stack.is(CustomTags.ASPECT_CRYSTALS) :
                stack.getItem() instanceof EnchantedFilterItem;
    }

    public @Nullable Aspect getFilter() {
        return AspectFilter.of(inventory.getStackInSlot(FILTER_SLOT));
    }

    public int efficiency() {
        return EnchantedFilterItem.efficiencyOf(inventory.getStackInSlot(UPGRADE_SLOT));
    }

    public int speed() {
        return EnchantedFilterItem.speedOf(inventory.getStackInSlot(UPGRADE_SLOT));
    }

    public int drawAmount() {
        return drawAmount(efficiency());
    }

    public static int drawAmount(int efficiency) {
        return Mth.clamp(BASE_DRAW + efficiency, 1, CAPACITY);
    }

    public int drawTicks() {
        return drawTicks(speed());
    }

    public static int drawTicks(int speed) {
        int ticks = ConfigModules.get(AlchemyConfig.class).pumpTicks;
        return Math.max(1, Mth.ceil(ticks * Math.pow(2, -speed)));
    }

    public Direction getFacing() {
        return getBlockState().getValue(EssentiaPumpBlock.FACING);
    }

    @Override
    protected void tick() {
        super.tick();
        if (++flowTicks >= 20) {
            flowTicks = 0;
            flowSecond = (flowSecond + 1) % flowBySecond.length;
            flowBySecond[flowSecond] = 0;
        }
        if (isEmpty() && --pumpCooldown <= 0) {
            pumpCooldown = drawTicks();
            draw();
        }
    }

    public int flowTenths() {
        int total = 0;
        for (int second = 0; second < flowBySecond.length; second++) {
            if (second != flowSecond) {
                total += flowBySecond[second];
            }
        }
        return total * 10 / FLOW_SECONDS;
    }

    public int maxFlowTenths() {
        return Math.round(drawAmount() * 200F / (drawTicks() + stepTicks() - 1));
    }

    void draw() {
        if (level == null) {
            return;
        }
        Direction facing = getFacing();
        var behind = level.getBlockEntity(worldPosition.relative(facing.getOpposite()));
        if (behind == null || behind instanceof EssentiaPipeBlockEntity) {
            return;
        }
        behind.getCapability(EssentiaHandler.CAPABILITY, facing).ifPresent(source -> {
            Aspect filter = getFilter();
            int want = drawAmount();
            for (Aspect aspect : filter != null ? List.of(filter) : List.copyOf(source.getAspects())) {
                int room = super.receive(aspect, want, facing, true);
                int taken = room > 0 ? source.extract(aspect, room, false) : 0;
                if (taken > 0) {
                    super.receive(aspect, taken, facing, false);
                    flowBySecond[flowSecond] += taken;
                    return;
                }
            }
        });
    }

    public void dropContents() {
        if (level == null) {
            return;
        }
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                        worldPosition.getZ() + 0.5, stack.copy());
                inventory.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new EssentiaPumpMenu(id, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", inventory.serializeNBT());
        tag.putInt("PumpCooldown", pumpCooldown);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        inventory.deserializeNBT(tag.getCompound("Items"));
        pumpCooldown = tag.getInt("PumpCooldown");
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        tag.remove("Items");
        return tag;
    }
}
