package io.pengudev.arcana.common.research.puzzle;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.aspect.Aspect;
import io.pengudev.arcana.aspect.CombinationAspect;

import net.minecraft.util.RandomSource;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which aspects link to which on a research note: an aspect links to the two it is made from and to
 * everything made from it. Used to find chains of linked aspects between two others.
 *
 * <p>
 * Only {@linkplain #usable usable} aspects go in the middle of a chain; its ends can be any aspect.
 *
 * <p>
 * The links are worked out once, when the graph is built: each usable aspect has an index, and the
 * usable aspects an aspect links to are kept as a {@link BitSet} of those indices, so stepping a
 * whole set of aspects one link further is a few bitwise ORs.
 */
public final class LinkGraph {

    private static volatile @Nullable LinkGraph registered;

    private final List<Aspect> usable;
    private final Map<Aspect, Integer> index = new HashMap<>();
    /** For each usable aspect, by index, the usable aspects it links to. */
    private final BitSet[] links;
    /** Links of aspects that aren't usable, which can still end a chain; filled as they're asked for. */
    private final Map<Aspect, BitSet> otherLinks = new ConcurrentHashMap<>();

    public LinkGraph(Collection<Aspect> usable) {
        this.usable = List.copyOf(new LinkedHashSet<>(usable));
        for (int i = 0; i < this.usable.size(); i++) {
            index.put(this.usable.get(i), i);
        }
        links = new BitSet[this.usable.size()];
        for (int i = 0; i < links.length; i++) {
            links[i] = scan(this.usable.get(i));
        }
    }

    public static LinkGraph registered() {
        List<Aspect> usable = new ArrayList<>();
        for (Aspect aspect : ArcanaAPI.get().aspect().getWithoutEmpty()) {
            if (aspect.id() != null && !(aspect instanceof CombinationAspect combination && combination.isSinful())) {
                usable.add(aspect);
            }
        }
        LinkGraph graph = registered;
        if (graph == null || !graph.usable.equals(usable)) {
            graph = new LinkGraph(usable);
            registered = graph;
        }
        return graph;
    }

    private BitSet scan(Aspect aspect) {
        BitSet linked = new BitSet(usable.size());
        for (int i = 0; i < usable.size(); i++) {
            if (NotePuzzle.related(aspect, usable.get(i))) {
                linked.set(i);
            }
        }
        return linked;
    }

    private BitSet links(Aspect aspect) {
        Integer i = index.get(aspect);
        return i != null ? links[i] : otherLinks.computeIfAbsent(aspect, this::scan);
    }

    /**
     * Which usable aspects can be reached from one aspect in each number of links. Layer {@code k} is
     * every usable aspect at the end of some chain of {@code k} links from it. The layers depend only
     * on where the chains start, so one {@code Reach} serves every chain from that aspect, whatever
     * its length or end. Layers are worked out as they're first needed.
     */
    public final class Reach {

        private final Aspect from;
        private final List<BitSet> layers = new ArrayList<>();

        private Reach(Aspect from) {
            this.from = from;
            BitSet start = new BitSet(usable.size());
            Integer i = index.get(from);
            if (i != null) {
                start.set(i);
            }
            layers.add(start);
        }

        private BitSet layer(int k) {
            while (layers.size() <= k) {
                BitSet last = layers.get(layers.size() - 1);
                BitSet next = new BitSet(usable.size());
                if (layers.size() == 1) {
                    next.or(links(from));
                } else {
                    for (int i = last.nextSetBit(0); i >= 0; i = last.nextSetBit(i + 1)) {
                        next.or(links[i]);
                    }
                }
                layers.add(next);
            }
            return layers.get(k);
        }

        public @Nullable List<Aspect> chain(Aspect to, int middle, RandomSource random) {
            if (middle == 0) {
                return NotePuzzle.related(from, to) ? List.of() : null;
            }
            for (int k = 1; k <= middle; k++) {
                if (layer(k).isEmpty()) {
                    return null;
                }
            }
            Aspect[] chain = new Aspect[middle];
            Aspect after = to;
            for (int k = middle; k >= 1; k--) {
                BitSet options = (BitSet) layer(k).clone();
                options.and(links(after));
                int count = options.cardinality();
                if (count == 0) {
                    return null;
                }
                int pick = options.nextSetBit(0);
                for (int skip = random.nextInt(count); skip > 0; skip--) {
                    pick = options.nextSetBit(pick + 1);
                }
                after = usable.get(pick);
                chain[k - 1] = after;
            }
            return List.of(chain);
        }
    }

    public Reach from(Aspect from) {
        return new Reach(from);
    }

    public @Nullable List<Aspect> chain(Aspect from, Aspect to, int middle, RandomSource random) {
        return from(from).chain(to, middle, random);
    }
}
