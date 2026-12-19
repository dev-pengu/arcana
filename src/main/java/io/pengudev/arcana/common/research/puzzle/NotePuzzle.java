package io.pengudev.arcana.common.research.puzzle;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.CombinationAspect;
import io.pengudev.arcana.research.Knowledge;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The puzzle on a research note: a hex grid with the knowledge's aspects fixed around its edge,
 * which the player links by placing aspects in the cells between them. Two neighbouring aspects
 * are linked if one is made from the other. The puzzle is solved once every fixed aspect is linked
 * to every other through a chain of linked neighbours.
 *
 * <p>
 * Never changed in place: placing and clearing return a new puzzle.
 *
 * @param radius  how many cells the grid reaches from its centre
 * @param fixed   the knowledge's aspects, which can't be moved
 * @param placed  the aspects the player has placed
 * @param blocked cells that can't be used, which chains have to go around
 */
public record NotePuzzle(int radius, Map<Hex, Aspect> fixed, Map<Hex, Aspect> placed, Set<Hex> blocked) {

    public NotePuzzle {
        fixed = Collections.unmodifiableMap(new LinkedHashMap<>(fixed));
        placed = Collections.unmodifiableMap(new LinkedHashMap<>(placed));
        blocked = Set.copyOf(blocked);
    }

    public static @Nullable NotePuzzle generate(Knowledge knowledge, RandomSource random) {
        PuzzleGenerator.Generated generated = PuzzleGenerator.generate(knowledge, random);
        return generated != null ? generated.puzzle() : null;
    }

    public boolean contains(Hex hex) {
        return hex.distanceFromCentre() <= radius;
    }

    public @Nullable Aspect at(Hex hex) {
        Aspect aspect = fixed.get(hex);
        return aspect != null ? aspect : placed.get(hex);
    }

    public boolean canPlace(Hex hex) {
        return contains(hex) && !blocked.contains(hex) && at(hex) == null;
    }

    public NotePuzzle place(Hex hex, Aspect aspect) {
        Map<Hex, Aspect> next = new LinkedHashMap<>(placed);
        next.put(hex, aspect);
        return new NotePuzzle(radius, fixed, next, blocked);
    }

    public NotePuzzle clear(Hex hex) {
        Map<Hex, Aspect> next = new LinkedHashMap<>(placed);
        next.remove(hex);
        return new NotePuzzle(radius, fixed, next, blocked);
    }

    public static boolean related(Aspect a, Aspect b) {
        return madeFrom(a, b) || madeFrom(b, a);
    }

    private static boolean madeFrom(Aspect compound, Aspect part) {
        return compound instanceof CombinationAspect combination &&
                (Objects.equals(combination.parts().left().get(), part) ||
                        Objects.equals(combination.parts().right().get(), part));
    }

    public Set<Hex> linkedToFixed() {
        return reach(fixed.keySet());
    }

    public boolean isSolved() {
        if (fixed.isEmpty()) {
            return true;
        }
        return reach(Set.of(fixed.keySet().iterator().next())).containsAll(fixed.keySet());
    }

    private Set<Hex> reach(Set<Hex> from) {
        Set<Hex> reached = new HashSet<>(from);
        Deque<Hex> queue = new ArrayDeque<>(from);
        while (!queue.isEmpty()) {
            Hex hex = queue.poll();
            Aspect aspect = at(hex);
            for (Hex next : hex.neighbours()) {
                Aspect other = at(next);
                if (other != null && !reached.contains(next) && related(aspect, other)) {
                    reached.add(next);
                    queue.add(next);
                }
            }
        }
        return reached;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("radius", radius);
        tag.put("fixed", saveCells(fixed));
        tag.put("placed", saveCells(placed));
        ListTag blockedList = new ListTag();
        for (Hex hex : blocked) {
            CompoundTag cell = new CompoundTag();
            cell.putInt("q", hex.q());
            cell.putInt("r", hex.r());
            blockedList.add(cell);
        }
        tag.put("blocked", blockedList);
        return tag;
    }

    public static NotePuzzle load(CompoundTag tag) {
        Set<Hex> blocked = new HashSet<>();
        ListTag blockedList = tag.getList("blocked", Tag.TAG_COMPOUND);
        for (int i = 0; i < blockedList.size(); i++) {
            blocked.add(new Hex(blockedList.getCompound(i).getInt("q"), blockedList.getCompound(i).getInt("r")));
        }
        return new NotePuzzle(Mth.clamp(tag.getInt("radius"), 1, PuzzleGenerator.MAX_RADIUS),
                loadCells(tag.getList("fixed", Tag.TAG_COMPOUND)), loadCells(tag.getList("placed", Tag.TAG_COMPOUND)),
                blocked);
    }

    private static ListTag saveCells(Map<Hex, Aspect> cells) {
        ListTag list = new ListTag();
        cells.forEach((hex, aspect) -> {
            CompoundTag cell = new CompoundTag();
            cell.putInt("q", hex.q());
            cell.putInt("r", hex.r());
            cell.putString("aspect", String.valueOf(aspect.id()));
            list.add(cell);
        });
        return list;
    }

    private static Map<Hex, Aspect> loadCells(ListTag list) {
        Map<Hex, Aspect> cells = new LinkedHashMap<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag cell = list.getCompound(i);
            ResourceLocation id = ResourceLocation.tryParse(cell.getString("aspect"));
            Aspect aspect = id != null ? ArcanaAPI.get().aspect().get(id) : null;
            if (aspect != null) {
                cells.put(new Hex(cell.getInt("q"), cell.getInt("r")), aspect);
            }
        }
        return cells;
    }
}
