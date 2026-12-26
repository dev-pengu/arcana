package io.pengudev.arcana.integration.probe;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.block.TaintedGooBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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

    public record Line(Kind kind, Component text, float progress) {

        static Line text(Kind kind, Component text) {
            return new Line(kind, text, -1);
        }

        public boolean isProgress() {
            return progress >= 0;
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("kind", kind.name());
            tag.putString("text", Component.Serializer.toJson(text));
            tag.putFloat("progress", progress);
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
            return new Line(kind, text, tag.getFloat("progress"));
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

    public static List<Line> lines(Level level, BlockPos pos, Direction side, Vec3 hit) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        List<Line> lines = new ArrayList<>();
        if (blockEntity == null) {
            return lines;
        }
        // add to lines here

        return lines;
    }

    private static MutableComponent translatable(String key, Object... args) {
        return Component.translatable(key, args);
    }
}
