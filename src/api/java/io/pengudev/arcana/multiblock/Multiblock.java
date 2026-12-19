package io.pengudev.arcana.multiblock;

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
import java.util.Optional;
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

    public Item activator() {
        return activator.get();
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
}
