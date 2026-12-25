package io.pengudev.arcana.multiblock;

import io.pengudev.arcana.aspect.AspectList;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * A structure the player builds from blocks and then clicks with an item to assemble, e.g. two
 * tables clicked with scribing tools to make a research table. The one definition is used both to
 * find the structure in the world, in any of the four rotations, and to draw it on an arcanum
 * multiblock page. Register one with {@link io.pengudev.arcana.event.RegisterMultiblocksEvent}.
 *
 * <p>
 * The pattern is a list of layers from the bottom up. Each layer is a list of rows from north to
 * south, and each row is a string of characters from west to east. A space matches anything; every
 * other character must be in the key.
 */
public final class Multiblock {

    /** What assembling the structure does, once it has been found. */
    @FunctionalInterface
    public interface Former {

        /**
         * Assembles the structure. Called on the server.
         *
         * @param clicked   the block the player clicked, one of the match's
         * @param activator the item stack the player clicked with
         */
        void form(Level level, MultiblockMatch match, BlockPos clicked, Player player, ItemStack activator);
    }

    private final ResourceLocation id;
    private final List<List<String>> layers;
    private final Map<Character, MultiblockKey> key;
    private final Supplier<? extends Item> activator;
    private final Predicate<ItemStack> activates;
    private final AspectList visCost;
    private final List<ResourceLocation> knowledge;
    private final Supplier<Component> name;
    private final Former former;
    private final @Nullable Supplier<Component> incomplete;

    /**
     * @param id         the multiblock's id, which arcanum pages name it by
     * @param layers     the pattern, bottom layer first
     * @param key        what each character in the pattern stands for
     * @param activator  the item to click the structure with
     * @param name       what the structure makes, e.g. the research table's name
     * @param former     assembles it
     * @param incomplete shown to a player who clicks part of an incomplete structure with the
     *                   activator; null to show nothing
     */
    public Multiblock(ResourceLocation id, List<List<String>> layers, Map<Character, MultiblockKey> key,
                      Supplier<? extends Item> activator, Supplier<Component> name, Former former,
                      @Nullable Supplier<Component> incomplete) {
        this(builder(id).layers(layers).key(key).activator(activator).name(name).former(former)
                .incomplete(incomplete));
    }

    /** Starts a multiblock with the given id, which arcanum pages name it by. */
    public static Builder builder(ResourceLocation id) {
        return new Builder(id);
    }

    private Multiblock(Builder builder) {
        ResourceLocation id = Objects.requireNonNull(builder.id, "id");
        Supplier<? extends Item> activator = Objects.requireNonNull(builder.activator, "activator");
        Predicate<ItemStack> activates = builder.activates;
        List<List<String>> layers = Objects.requireNonNull(builder.layers, "layers");
        Map<Character, MultiblockKey> key = builder.key;
        Supplier<Component> name = Objects.requireNonNull(builder.name, "name");
        Former former = Objects.requireNonNull(builder.former, "former");
        Supplier<Component> incomplete = builder.incomplete;
        this.visCost = builder.visCost;
        this.knowledge = List.copyOf(builder.knowledge);
        this.activates = activates != null ? activates : stack -> stack.is(activator.get());
        this.id = id;
        this.layers = layers.stream().map(List::copyOf).toList();
        this.key = Map.copyOf(key);
        this.activator = activator;
        this.name = name;
        this.former = former;
        this.incomplete = incomplete;
        for (List<String> layer : this.layers) {
            for (String row : layer) {
                for (char c : row.toCharArray()) {
                    if (c != ' ' && !this.key.containsKey(c)) {
                        throw new IllegalArgumentException(
                                "Multiblock %s uses '%s', which isn't in its key".formatted(id, c));
                    }
                }
            }
        }
    }

    public ResourceLocation id() {
        return id;
    }

    /** Returns the item shown as the one to click the structure with. */
    public Item activator() {
        return activator.get();
    }

    /**
     * Returns the vis assembling the structure takes from the activator, which must be a casting device
     * holding it. Empty if assembling it is free.
     */
    public AspectList visCost() {
        return visCost;
    }

    /**
     * Returns the knowledge a player needs, every piece of it, to assemble the structure. Empty if anyone can.
     */
    public List<ResourceLocation> knowledge() {
        return knowledge;
    }

    /** Returns whether clicking the structure with this stack assembles it. */
    public boolean isActivator(ItemStack stack) {
        return activates.test(stack);
    }

    public Component name() {
        return name.get();
    }

    public Former former() {
        return former;
    }

    public @Nullable Component incompleteMessage() {
        return incomplete != null ? incomplete.get() : null;
    }

    public Map<Character, MultiblockKey> key() {
        return key;
    }

    /** West to east. */
    public int width() {
        int width = 0;
        for (List<String> layer : layers) {
            for (String row : layer) {
                width = Math.max(width, row.length());
            }
        }
        return width;
    }

    /** North to south. */
    public int depth() {
        return layers.stream().mapToInt(List::size).max().orElse(0);
    }

    /** Bottom to top. */
    public int height() {
        return layers.size();
    }

    /** One cell of the pattern: its position from the pattern's bottom north-west corner, and its key. */
    public record Cell(BlockPos offset, MultiblockKey key) {}

    /** Every cell of the pattern that isn't a space, bottom layer first, each layer north to south, west to east. */
    public List<Cell> cells() {
        List<Cell> cells = new ArrayList<>();
        for (int y = 0; y < layers.size(); y++) {
            List<String> layer = layers.get(y);
            for (int z = 0; z < layer.size(); z++) {
                String row = layer.get(z);
                for (int x = 0; x < row.length(); x++) {
                    char c = row.charAt(x);
                    if (c != ' ') {
                        cells.add(new Cell(new BlockPos(x, y, z), key.get(c)));
                    }
                }
            }
        }
        return cells;
    }

    /** How many blocks of each key the structure needs, in the order they first appear. */
    public Map<MultiblockKey, Integer> counts() {
        Map<MultiblockKey, Integer> counts = new LinkedHashMap<>();
        cells().forEach(cell -> counts.merge(cell.key(), 1, Integer::sum));
        return counts;
    }

    /** Whether the block could be part of this structure. */
    public boolean uses(BlockState state) {
        return key.values().stream().anyMatch(each -> each.matches(state));
    }

    /**
     * Finds the structure in the world, built around the clicked block in any of the four rotations.
     * Empty if it isn't complete.
     */
    public Optional<MultiblockMatch> find(Level level, BlockPos clicked) {
        BlockState clickedState = level.getBlockState(clicked);
        List<Cell> cells = cells();
        for (Rotation rotation : Rotation.values()) {
            for (Cell anchor : cells) {
                if (!anchor.key().matches(clickedState)) {
                    continue;
                }
                BlockPos origin = clicked.subtract(anchor.offset().rotate(rotation));
                List<BlockPos> positions = new ArrayList<>();
                boolean complete = true;
                for (Cell cell : cells) {
                    BlockPos pos = origin.offset(cell.offset().rotate(rotation));
                    if (!cell.key().matches(level.getBlockState(pos))) {
                        complete = false;
                        break;
                    }
                    positions.add(pos);
                }
                if (complete) {
                    return Optional.of(new MultiblockMatch(this, origin, rotation, positions));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Builds a {@link Multiblock}. The layers, key, activator, name and former are required.
     *
     * <pre>{@code
     * 
     * Multiblock altar = Multiblock.builder(new ResourceLocation("mymod", "altar"))
     *         .layers(List.of(List.of("SSS", "S S", "SSS"), List.of("    ", " P ")))
     *         .key('S', MultiblockKey.block(() -> Blocks.STONE_BRICKS))
     *         .key('P', MultiblockKey.block(MyBlocks.PEDESTAL))
     *         .activator(MyItems.WAND, stack -> stack.getItem() instanceof MagicDevice)
     *         .visCost(AspectList.of(new AspectStack(ArcanaAspects.ORDER, 20)))
     *         .knowledge(new ResourceLocation("mymod", "altars"))
     *         .name(() -> Component.translatable("block.mymod.altar"))
     *         .former(MyAltar::form)
     *         .build();
     * }</pre>
     */
    public static final class Builder {

        private final ResourceLocation id;
        private @Nullable List<List<String>> layers;
        private final Map<Character, MultiblockKey> key = new LinkedHashMap<>();
        private @Nullable Supplier<? extends Item> activator;
        private @Nullable Predicate<ItemStack> activates;
        private AspectList visCost = AspectList.EMPTY;
        private final List<ResourceLocation> knowledge = new ArrayList<>();
        private @Nullable Supplier<Component> name;
        private @Nullable Former former;
        private @Nullable Supplier<Component> incomplete;

        private Builder(ResourceLocation id) {
            this.id = id;
        }

        /** The pattern, bottom layer first; see {@link Multiblock}. */
        public Builder layers(List<List<String>> layers) {
            this.layers = layers;
            return this;
        }

        /** What a character in the pattern stands for. */
        public Builder key(char character, MultiblockKey block) {
            key.put(character, block);
            return this;
        }

        /** What each character in the pattern stands for. */
        public Builder key(Map<Character, MultiblockKey> keys) {
            key.putAll(keys);
            return this;
        }

        /** The item to click the structure with, the only one that assembles it. */
        public Builder activator(Supplier<? extends Item> item) {
            return activator(item, null);
        }

        /**
         * The item shown on the arcanum page as the one to click the structure with, and which stacks
         * assemble it, e.g. any casting device that can craft.
         *
         * @param activates which stacks assemble it; null for {@code item} only
         */
        public Builder activator(Supplier<? extends Item> item, @Nullable Predicate<ItemStack> activates) {
            this.activator = item;
            this.activates = activates;
            return this;
        }

        /**
         * The vis assembling it takes from the casting device the player clicks with. A player without
         * that much vis is told so, and nothing happens. Players in creative mode pay nothing.
         */
        public Builder visCost(AspectList cost) {
            this.visCost = Objects.requireNonNull(cost, "cost");
            return this;
        }

        /**
         * Knowledge a player needs to assemble it; call again for more, all of which are needed. A player
         * without it who clicks the finished structure is told they don't know how to make it yet.
         */
        public Builder knowledge(ResourceLocation knowledge) {
            this.knowledge.add(Objects.requireNonNull(knowledge, "knowledge"));
            return this;
        }

        /** What the structure makes, e.g. the research table's name. */
        public Builder name(Supplier<Component> name) {
            this.name = name;
            return this;
        }

        /** Assembles it once it has been found. */
        public Builder former(Former former) {
            this.former = former;
            return this;
        }

        /** Shown to a player who clicks part of an incomplete structure with an activator; null for nothing. */
        public Builder incomplete(@Nullable Supplier<Component> incomplete) {
            this.incomplete = incomplete;
            return this;
        }

        public Multiblock build() {
            return new Multiblock(this);
        }
    }
}
