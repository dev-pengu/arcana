package io.pengudev.arcana.integration.probe;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.block.ResearchTableBlock;
import io.pengudev.arcana.common.block.TaintedGooBlock;
import io.pengudev.arcana.common.blockentity.ArcaneCraftingTableBlockEntity;
import io.pengudev.arcana.common.blockentity.ResearchTableBlockEntity;
import io.pengudev.arcana.common.item.ResearchNoteItem;
import io.pengudev.arcana.common.item.ScribingText;
import io.pengudev.arcana.common.item.ScribingToolsItem;
import io.pengudev.arcana.common.research.ResearchNotes;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** What the mod's blocks show in probe overlays (Jade, The One Probe) */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class BlockProbe {

    private static final String PREFIX = "probe." + Constants.MOD_ID + ".";

    public enum Kind {
        INFO
    }

    /**
     * A line of a probe overlay: text, after an item's icon when {@code item} isn't empty, or a progress bar when
     * {@code progress} is 0 or more.
     */
    public record Line(Kind kind, Component text, float progress, ItemStack item) {

        static Line text(Kind kind, Component text) {
            return new Line(kind, text, -1, ItemStack.EMPTY);
        }

        /** The item's icon and name. */
        static Line item(ItemStack item) {
            return new Line(Kind.INFO, item.getHoverName(), -1, item.copyWithCount(1));
        }

        public boolean hasItem() {
            return !item.isEmpty();
        }

        public boolean isProgress() {
            return progress >= 0;
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("kind", kind.name());
            tag.putString("text", Component.Serializer.toJson(text));
            tag.putFloat("progress", progress);
            if (hasItem()) {
                tag.put("item", item.save(new CompoundTag()));
            }
            return tag;
        }

        public static @Nullable Line load(CompoundTag tag) {
            Component text = Component.Serializer.fromJson(tag.getString("text"));
            if (text == null) {
                return null;
            }
            Kind kind;
            try {
                kind = Kind.valueOf(tag.getString("kind"));
            } catch (IllegalArgumentException e) {
                kind = Kind.INFO;
            }
            ItemStack item = tag.contains("item") ? ItemStack.of(tag.getCompound("item")) : ItemStack.EMPTY;
            return new Line(kind, text, tag.getFloat("progress"), item);
        }
    }

    public static ListTag save(List<Line> lines) {
        ListTag list = new ListTag();
        lines.forEach(line -> list.add(line.save()));
        return list;
    }

    public static List<Line> load(ListTag list) {
        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            Line line = Line.load(list.getCompound(i));
            if (line != null) {
                lines.add(line);
            }
        }
        return lines;
    }

    /**
     * Lines that come from the block state alone, so either side can make them: probes need no server data for these.
     */
    public static List<Line> stateLines(BlockState state) {
        List<Line> lines = new ArrayList<>();
        if (state.getBlock() instanceof TaintedGooBlock) {
            lines.add(Line.text(Kind.INFO, ProbeText.GOO_UNITS.text(state.getValue(TaintedGooBlock.UNITS),
                    TaintedGooBlock.MAX_UNITS)));
        }
        return lines;
    }

    public static @Nullable BlockHitResult gooAlong(Level level, Vec3 from, Vec3 to) {
        Direction facing = Direction.getNearest(from.x - to.x, from.y - to.y, from.z - to.z);
        return BlockGetter.traverseBlocks(from, to, level, (getter, pos) -> {
            BlockState state = getter.getBlockState(pos);
            if (!(state.getBlock() instanceof TaintedGooBlock goo)) {
                return null;
            }
            BlockPos at = pos.immutable();
            return goo.gooBox(state).move(at).clip(from, to)
                    .map(hit -> new BlockHitResult(hit, facing, at, false)).orElse(null);
        }, getter -> null);
    }

    /**
     * Lines from what a block holds, which clients don't have: make these on the server and send them (see
     * {@link #save}).
     */
    public static List<Line> lines(Level level, BlockPos pos, Direction side, Vec3 hit) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ResearchTableBlock) {
            // The research table keeps its contents in its main half.
            pos = ResearchTableBlock.mainHalf(pos, state);
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        List<Line> lines = new ArrayList<>();
        if (blockEntity instanceof ArcaneCraftingTableBlockEntity table) {
            ItemStack device = table.getInventory().getStackInSlot(ArcaneCraftingTableBlockEntity.DEVICE_SLOT);
            if (!device.isEmpty()) {
                lines.add(Line.item(device));
            }
        } else if (blockEntity instanceof ResearchTableBlockEntity table) {
            ItemStack tools = table.getInventory().getStackInSlot(ResearchTableBlockEntity.TOOLS_SLOT);
            if (!tools.isEmpty()) {
                lines.add(Line.item(tools));
                lines.add(Line.text(Kind.INFO, ScribingText.INK.get(ScribingToolsItem.ink(tools),
                        tools.getMaxDamage()).withStyle(ChatFormatting.GRAY)));
            }
            ItemStack note = table.getInventory().getStackInSlot(ResearchTableBlockEntity.NOTE_SLOT);
            if (!note.isEmpty()) {
                lines.add(Line.item(note));
                ResourceLocation id = ResearchNoteItem.knowledge(note);
                if (id != null) {
                    Component name = ResearchNotes.entryName(id, level.isClientSide);
                    lines.add(Line.text(Kind.INFO, ScribingText.NOTE_FOR.get(name != null ? name :
                            Component.literal(id.toString())).withStyle(ChatFormatting.GRAY)));
                }
            }
        }
        return lines;
    }

    private static MutableComponent translatable(String key, Object... args) {
        return Component.translatable(key, args);
    }
}
