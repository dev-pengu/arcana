package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.alchemy.AspectFilter;
import io.pengudev.arcana.alchemy.EssentiaHandler;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.common.block.EssentiaPumpBlock;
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
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EssentiaPumpBlockEntity extends EssentiaPipeBlockEntity implements MenuProvider {

    public static final int FILTER_SLOT = 0;
    public static final int FIRST_UPGRADE_SLOT = 1;
    public static final int SLOTS = 3;

    @Getter
    private final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isValidFor(slot, stack, this);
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

    public EssentiaPumpBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public EssentiaPumpBlockEntity(BlockPos pos, BlockState state) {
        this(ArcanaBlockEntities.ESSENTIA_PUMP.get(), pos, state);
    }

    public static boolean isValidFor(int slot, ItemStack stack, IItemHandler slots) {
        if (slot == FILTER_SLOT) {
            return stack.is(CustomTags.ASPECT_CRYSTALS);
        }
        UpgradeKind kind = UpgradeKind.of(stack);
        return kind != null && UpgradeKind.of(slots.getStackInSlot(otherUpgradeSlot(slot))) != kind;
    }

    private static int otherUpgradeSlot(int slot) {
        return slot == FIRST_UPGRADE_SLOT ? FIRST_UPGRADE_SLOT + 1 : FIRST_UPGRADE_SLOT;
    }

    public enum UpgradeKind {

        EFFICIENCY,
        SPEED;

        public static @Nullable UpgradeKind of(ItemStack stack) {
            if (stack.is(CustomTags.PUMP_EFFICIENCY_UPGRADES)) {
                return EFFICIENCY;
            }
            return stack.is(CustomTags.PUMP_SPEED_UPGRADES) ? SPEED : null;
        }

        private List<TagKey<Item>> levels() {
            return this == EFFICIENCY ? CustomTags.PUMP_EFFICIENCY_LEVELS : CustomTags.PUMP_SPEED_LEVELS;
        }

        public int levelOf(ItemStack stack) {
            List<TagKey<Item>> levels = levels();
            for (int level = levels.size(); level > 0; level--) {
                if (stack.is(levels.get(level - 1))) {
                    return level;
                }
            }
            return of(stack) == this ? 1 : 0;
        }

        public int maxLevel() {
            return levels().size();
        }
    }

    public int upgradeLevel(UpgradeKind kind) {
        for (int slot = FIRST_UPGRADE_SLOT; slot < SLOTS; slot++) {
            int level = kind.levelOf(inventory.getStackInSlot(slot));
            if (level > 0) {
                return level;
            }
        }
        return 0;
    }

    public @Nullable Aspect getFilter() {
        return AspectFilter.of(inventory.getStackInSlot(FILTER_SLOT));
    }

    public int drawAmount() {
        return drawAmount(upgradeLevel(UpgradeKind.EFFICIENCY));
    }

    public static int drawAmount(int efficiencyLevel) {
        return Math.min(CAPACITY, 1 + efficiencyLevel);
    }

    public int drawTicks() {
        return drawTicks(upgradeLevel(UpgradeKind.SPEED));
    }

    public static int drawTicks(int speedLevel) {
        AlchemyConfig config = ConfigModules.get(AlchemyConfig.class);
        return switch (speedLevel) {
            case 0 -> config.pumpTicks;
            case 1 -> config.pumpSpeedUpgradeTicks;
            default -> config.pumpSpeedUpgrade2Ticks;
        };
    }

    public Direction getFacing() {
        return getBlockState().getValue(EssentiaPumpBlock.FACING);
    }

    @Override
    public int receive(Aspect aspect, int amount, Direction travel, boolean simulate) {
        return travel == getFacing() ? super.receive(aspect, amount, travel, simulate) : 0;
    }

    @Override
    protected boolean canPass(Direction side, Aspect aspect) {
        return side == getFacing();
    }

    @Override
    protected List<Direction> route(Direction travel, RandomSource random) {
        return List.of(getFacing());
    }

    @Override
    protected void tick() {
        super.tick();
        if (isEmpty() && --pumpCooldown <= 0) {
            pumpCooldown = drawTicks();
            draw();
        }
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
