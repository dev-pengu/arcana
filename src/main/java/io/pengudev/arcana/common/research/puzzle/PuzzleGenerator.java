package io.pengudev.arcana.common.research.puzzle;

import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.AspectStack;
import io.pengudev.arcana.research.Knowledge;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import com.mojang.logging.LogUtils;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lays out research note puzzles so that every one can be solved.
 *
 * <p>
 * The knowledge's aspects are spread around the edge of a hex grid whose size grows with its
 * {@linkplain Knowledge#complexity() complexity}, and further if its aspects need longer chains to
 * link than the grid has room for. Then a solution is built: each fixed aspect in
 * turn is joined to the ones already joined, along a route of free cells, by a chain of linked
 * aspects exactly as long as the route. Only then are cells blocked, and only cells the solution
 * doesn't use, so the puzzle keeps at least that one solution however many are blocked. The
 * solution isn't stored: players find their own.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class PuzzleGenerator {

    private static final Logger LOGGER = LogUtils.getLogger();

    public static final int MIN_RADIUS = 2;
    public static final int MAX_RADIUS = 8;
    public static final double BLOCKED_PER_COMPLEXITY = 0.08;
    public static final double MAX_BLOCKED = 0.3;
    /** How many layouts to try at each grid size before trying a bigger grid. */
    private static final int ATTEMPTS = 40;
    /** How many routes to try for each fixed aspect. */
    private static final int ROUTES = 200;

    /**
     * A puzzle and the solution it was built around.
     *
     * @param puzzle   the puzzle, with nothing placed
     * @param solution aspects that, placed, solve it
     */
    public record Generated(NotePuzzle puzzle, Map<Hex, Aspect> solution) {}

    public static int radius(int complexity, int fixedAspects) {
        int needed = (int) Math.ceil(fixedAspects / 3.0);
        return Mth.clamp(Math.max(MIN_RADIUS + Math.max(0, complexity), needed), MIN_RADIUS, MAX_RADIUS);
    }

    public static @Nullable Generated generate(Knowledge knowledge, RandomSource random) {
        List<Aspect> aspects = new ArrayList<>();
        for (AspectStack stack : knowledge.aspects()) {
            if (stack.getAspect().id() != null && !aspects.contains(stack.getAspect())) {
                aspects.add(stack.getAspect());
            }
        }
        if (aspects.isEmpty()) {
            return null;
        }
        return generate(aspects, knowledge.complexity(), LinkGraph.registered(), random);
    }

    public static Generated generate(List<Aspect> aspects, int complexity, LinkGraph graph, RandomSource random) {
        List<Aspect> nodes = new ArrayList<>(aspects);
        if (nodes.size() == 1) {
            nodes.add(nodes.get(0));
        }
        int radius = radius(complexity, nodes.size());
        for (int size = radius; size <= MAX_RADIUS; size++) {
            for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
                Map<Hex, Aspect> fixed = placeFixed(nodes, size, random);
                Map<Hex, Aspect> solution = solve(fixed, size, graph, random);
                if (solution != null) {
                    Set<Hex> blocked = block(fixed, solution, size, complexity, random);
                    return new Generated(new NotePuzzle(size, fixed, Map.of(), blocked), solution);
                }
            }
        }
        LOGGER.warn("Couldn't find a way to link {} on a research note; it may not be solvable",
                aspects.stream().map(Aspect::id).toList());
        return new Generated(new NotePuzzle(radius, placeFixed(nodes, radius, random), Map.of(), Set.of()), Map.of());
    }

    private static Map<Hex, Aspect> placeFixed(List<Aspect> nodes, int radius, RandomSource random) {
        List<Hex> ring = Hex.ring(radius);
        int start = random.nextInt(ring.size());
        Map<Hex, Aspect> fixed = new LinkedHashMap<>();
        for (int i = 0; i < nodes.size(); i++) {
            int index = (start + Math.round((float) i * ring.size() / nodes.size())) % ring.size();
            while (fixed.containsKey(ring.get(index))) {
                index = (index + 1) % ring.size();
            }
            fixed.put(ring.get(index), nodes.get(i));
        }
        return fixed;
    }

    private static @Nullable Map<Hex, Aspect> solve(Map<Hex, Aspect> fixed, int radius, LinkGraph graph,
                                                    RandomSource random) {
        List<Hex> order = new ArrayList<>(fixed.keySet());
        shuffle(order, random);
        Map<Hex, Aspect> placed = new LinkedHashMap<>();
        Set<Hex> joined = new HashSet<>();
        joined.add(order.get(0));
        for (Hex node : order.subList(1, order.size())) {
            if (!join(node, fixed, placed, joined, radius, graph, random)) {
                return null;
            }
        }
        return placed;
    }

    private record Route(List<Hex> cells, Hex arrival) {}

    private record Ending(Aspect to, int length) {}

    private static boolean join(Hex node, Map<Hex, Aspect> fixed, Map<Hex, Aspect> placed, Set<Hex> joined,
                                int radius, LinkGraph graph, RandomSource random) {
        LinkGraph.Reach reach = graph.from(fixed.get(node));
        Set<Ending> failed = new HashSet<>();
        for (Route route : routes(node, fixed, placed, joined, radius, random)) {
            Aspect to = fixed.containsKey(route.arrival()) ? fixed.get(route.arrival()) : placed.get(route.arrival());
            Ending ending = new Ending(to, route.cells().size());
            if (failed.contains(ending)) {
                continue;
            }
            List<Aspect> chain = reach.chain(to, route.cells().size(), random);
            if (chain == null) {
                failed.add(ending);
            } else {
                for (int i = 0; i < chain.size(); i++) {
                    placed.put(route.cells().get(i), chain.get(i));
                }
                joined.addAll(route.cells());
                joined.add(node);
                return true;
            }
        }
        return false;
    }

    private static List<Route> routes(Hex node, Map<Hex, Aspect> fixed, Map<Hex, Aspect> placed, Set<Hex> joined,
                                      int radius, RandomSource random) {
        Map<Hex, Hex> cameFrom = new HashMap<>();
        Map<Hex, Integer> distance = new HashMap<>();
        Deque<Hex> queue = new ArrayDeque<>();
        distance.put(node, 0);
        queue.add(node);
        List<Route> routes = new ArrayList<>();
        while (!queue.isEmpty()) {
            Hex cell = queue.poll();
            List<Hex> neighbours = cell.neighbours();
            shuffle(neighbours, random);
            for (Hex next : neighbours) {
                if (joined.contains(next)) {
                    routes.add(new Route(path(cell, node, cameFrom), next));
                } else if (next.distanceFromCentre() <= radius && !fixed.containsKey(next) &&
                        !placed.containsKey(next) && !distance.containsKey(next)) {
                            distance.put(next, distance.get(cell) + 1);
                            cameFrom.put(next, cell);
                            queue.add(next);
                        }
            }
        }
        routes.sort(Comparator.comparingInt(route -> route.cells().size()));
        return routes.size() > ROUTES ? routes.subList(0, ROUTES) : routes;
    }

    private static List<Hex> path(Hex cell, Hex node, Map<Hex, Hex> cameFrom) {
        List<Hex> path = new ArrayList<>();
        for (Hex at = cell; !at.equals(node); at = cameFrom.get(at)) {
            path.add(at);
        }
        Collections.reverse(path);
        return path;
    }

    private static Set<Hex> block(Map<Hex, Aspect> fixed, Map<Hex, Aspect> solution, int radius, int complexity,
                                  RandomSource random) {
        List<Hex> grid = Hex.grid(radius);
        List<Hex> free = new ArrayList<>();
        for (Hex hex : grid) {
            if (!fixed.containsKey(hex) && !solution.containsKey(hex)) {
                free.add(hex);
            }
        }
        double share = Math.min(MAX_BLOCKED, BLOCKED_PER_COMPLEXITY * Math.max(0, complexity));
        int count = Math.min(free.size(), (int) Math.round(grid.size() * share));
        shuffle(free, random);
        return new HashSet<>(free.subList(0, count));
    }

    private static <T> void shuffle(List<T> list, RandomSource random) {
        for (int i = list.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            T swap = list.get(i);
            list.set(i, list.get(j));
            list.set(j, swap);
        }
    }
}
