package io.pengudev.arcana.common.taint;

import io.pengudev.arcana.alchemy.Crucible;
import io.pengudev.arcana.aspect.AspectList;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.common.block.TaintedGooBlock;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.taint.GooForm;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.EnumMap;
import java.util.Map;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class TaintedGoo {

    public static final int POINTS_PER_BLOCK = Crucible.GOO_POINTS_PER_BLOCK;
    public static final float POINTS_PER_UNIT = (float) POINTS_PER_BLOCK / TaintedGooBlock.MAX_UNITS;
    private static final int MAX_STACK = 16;

    public static TaintedGooBlock block(GooForm form) {
        return form == GooForm.GAS ? ArcanaBlocks.TAINTED_GOO_GAS.get() : ArcanaBlocks.TAINTED_GOO_LIQUID.get();
    }

    /** Returns how many points of primal aspect the aspects count as, in each goo form. */
    public static Map<GooForm, Float> primalPoints(AspectList aspects) {
        Map<GooForm, Float> points = new EnumMap<>(GooForm.class);
        for (AspectStack stack : aspects) {
            if (stack.getAmount() > 0) {
                points.merge(stack.getAspect().gooForm(), stack.getAmount() * GooForm.primalCount(stack.getAspect()),
                        Float::sum);
            }
        }
        return points;
    }

    /**
     * Returns how many units of goo some points of primal aspect make: any amount at all makes at least 1, so 1 to
     * 6.25 points make 1 unit, as do 0.5.
     */
    public static int units(float primalPoints) {
        if (primalPoints <= 0) {
            return 0;
        }
        float exact = primalPoints * TaintedGooBlock.MAX_UNITS / POINTS_PER_BLOCK;
        return Math.max(1, (int) Math.ceil(Math.round(exact * 1000) / 1000.0));
    }

    /**
     * Releases aspects as goo at a position: gas and liquid goo for the aspects of each form, each rounded up to
     * whole units, as {@link #release(Level, BlockPos, GooForm, int)} places it.
     *
     * @return how many units of goo were placed
     */
    public static int release(Level level, BlockPos pos, AspectList aspects) {
        int placed = 0;
        for (Map.Entry<GooForm, Float> entry : primalPoints(aspects).entrySet()) {
            placed += release(level, pos, entry.getKey(), units(entry.getValue()));
        }
        return placed;
    }

    /**
     * Releases units of goo at a position: added to goo of that form there, or placed new where water could flow,
     * stacking upward when the block is full and passing goo of the other form. It stops at anything else, or after
     * {@value #MAX_STACK} blocks, and what's left is lost.
     *
     * @return how many units of goo were placed
     */
    public static int release(Level level, BlockPos pos, GooForm form, int units) {
        if (level.isClientSide || units <= 0) {
            return 0;
        }
        TaintedGooBlock block = block(form);
        int placed = 0;
        BlockPos.MutableBlockPos at = pos.mutable();
        for (int i = 0; i < MAX_STACK && units > 0; i++, at.move(0, 1, 0)) {
            int added = block.add(level, at, units);
            units -= added;
            placed += added;
            if (added == 0 && !(level.getBlockState(at).getBlock() instanceof TaintedGooBlock)) {
                break;
            }
        }
        return placed;
    }
}
