package io.pengudev.arcana.common.blockentity;

import io.pengudev.arcana.common.block.ResearchTableBlock;
import io.pengudev.arcana.common.item.ResearchNoteItem;
import io.pengudev.arcana.common.item.ScribingToolsItem;
import io.pengudev.arcana.common.menu.ResearchTableMenu;
import io.pengudev.arcana.common.registry.ArcanaBlockEntities;
import io.pengudev.arcana.common.registry.ArcanaItems;
import io.pengudev.arcana.common.research.ResearchData;
import io.pengudev.arcana.common.research.ResearchNotes;
import io.pengudev.arcana.common.research.puzzle.NotePuzzle;
import io.pengudev.arcana.research.Knowledge;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class ResearchTableBlockEntity extends BlockEntity implements MenuProvider {

    public static final int TOOLS_SLOT = 0;
    public static final int NOTE_SLOT = 1;
    public static final int SLOTS = 2;

    @Getter
    private final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return ResearchTableBlockEntity.isItemValid(slot, stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            updateBlockStates();
            if (slot == NOTE_SLOT) {
                givePuzzle();
            }
        }
    };

    public ResearchTableBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public ResearchTableBlockEntity(BlockPos pos, BlockState state) {
        this(ArcanaBlockEntities.RESEARCH_TABLE.get(), pos, state);
    }

    public static boolean isItemValid(int slot, ItemStack stack) {
        return switch (slot) {
            case TOOLS_SLOT -> stack.getItem() instanceof ScribingToolsItem;
            case NOTE_SLOT -> stack.getItem() instanceof ResearchNoteItem;
            default -> false;
        };
    }

    /** The table's slots: {@link #TOOLS_SLOT} and {@link #NOTE_SLOT}. */
    public ItemStackHandler getInventory() {
        return inventory;
    }

    public void dropContents() {
        if (level == null) {
            return;
        }
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                        stack);
                inventory.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
    }

    private void givePuzzle() {
        ItemStack note = inventory.getStackInSlot(NOTE_SLOT);
        if (level == null || level.isClientSide || !note.is(ArcanaItems.RESEARCH_NOTE.get()) ||
                ResearchNoteItem.puzzle(note) != null) {
            return;
        }
        ResourceLocation id = ResearchNoteItem.knowledge(note);
        Knowledge knowledge = id != null ? ResearchData.server().knowledge().get(id) : null;
        if (knowledge == null) {
            return;
        }
        NotePuzzle puzzle = NotePuzzle.generate(knowledge, level.getRandom());
        ItemStack updated;
        if (puzzle == null) {
            updated = ResearchNotes.completed(id);
        } else {
            updated = note.copy();
            ResearchNoteItem.setPuzzle(updated, puzzle);
        }
        inventory.setStackInSlot(NOTE_SLOT, updated);
    }

    private void updateBlockStates() {
        Level level = this.level;
        if (level == null || level.isClientSide) {
            return;
        }
        BlockState state = level.getBlockState(worldPosition);
        if (!(state.getBlock() instanceof ResearchTableBlock)) {
            return;
        }
        boolean ink = !inventory.getStackInSlot(TOOLS_SLOT).isEmpty();
        if (state.getValue(ResearchTableBlock.INK) != ink) {
            level.setBlock(worldPosition, state.setValue(ResearchTableBlock.INK, ink), Block.UPDATE_CLIENTS);
        }
        BlockPos sidePos = ResearchTableBlock.otherHalf(worldPosition, state);
        BlockState side = level.getBlockState(sidePos);
        boolean paper = !inventory.getStackInSlot(NOTE_SLOT).isEmpty();
        if (side.getBlock() instanceof ResearchTableBlock && side.getValue(ResearchTableBlock.PAPER) != paper) {
            level.setBlock(sidePos, side.setValue(ResearchTableBlock.PAPER, paper), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("inventory", inventory.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        inventory.deserializeNBT(tag.getCompound("inventory"));
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new ResearchTableMenu(containerId, playerInventory, inventory,
                ContainerLevelAccess.create(player.level(), worldPosition), worldPosition);
    }
}
