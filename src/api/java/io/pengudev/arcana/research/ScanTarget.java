package io.pengudev.arcana.research;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Something a player can scan: an item, a block, a kind of entity, a player, or a part of an item
 * stack: a potion or an enchantment. Each player scans each target once; see
 * {@link io.pengudev.arcana.module.ScanAPI}.
 *
 * <p>
 * Each aura node is also a target of its own, {@code node:<uuid>}, so every node can be scanned once.
 *
 * <p>
 * Scanning a block that has an item form, such as stone, scans the item; only blocks with no item,
 * such as fire or a nether portal, are {@link Type#BLOCK} targets. Scanning a dropped item scans the
 * item. Each player is a target of their own, so every other player can be scanned once.
 *
 * <p>
 * Scanning an item stack scans its item and also each of its parts, the things its NBT says it
 * carries: a potion of healing scans {@code item:minecraft:potion} and {@code potion:minecraft:healing},
 * and a book of Sharpness V and Unbreaking III scans {@code item:minecraft:enchanted_book},
 * {@code enchantment:minecraft:sharpness} and {@code enchantment:minecraft:unbreaking}. An
 * enchantment's level doesn't make a different target. See
 * {@link io.pengudev.arcana.module.ScanAPI#getTargets} and {@link ScanPartProvider}. {@link #of(ItemStack)}
 * gives only the item.
 *
 * <p>
 * Written as {@code <type>:<id>}, e.g. {@code item:minecraft:diamond},
 * {@code entity:minecraft:zombie}, {@code potion:minecraft:healing} or {@code player:<uuid>}; see
 * {@link #toString()} and {@link #parse(String)}.
 *
 * @param type what kind of thing it is
 * @param id   its registry id; for a player, {@code minecraft:<uuid>}, see {@link #playerId()}
 */
public record ScanTarget(Type type, ResourceLocation id) {

    /** Reads and writes a target as its string form. */
    public static final Codec<ScanTarget> CODEC = Codec.STRING.comapFlatMap(
            string -> {
                ScanTarget target = parse(string);
                return target != null ? DataResult.success(target) :
                        DataResult.error(() -> "Invalid scan target: " + string);
            },
            ScanTarget::toString);

    /** The kinds of thing that can be scanned. */
    public enum Type {

        ITEM("item"),
        BLOCK("block"),
        ENTITY("entity"),
        PLAYER("player"),
        POTION("potion"),
        ENCHANTMENT("enchantment"),
        NODE("node");

        private final String serializedName;

        Type(String serializedName) {
            this.serializedName = serializedName;
        }

        /** Returns the name used in a target's string form and in trigger files. */
        public String serializedName() {
            return serializedName;
        }

        /** Returns the type with this name, or null if there is none. */
        public static @Nullable Type byName(String name) {
            for (Type type : values()) {
                if (type.serializedName.equals(name)) {
                    return type;
                }
            }
            return null;
        }
    }

    /** The target for an item. */
    public static ScanTarget of(Item item) {
        return new ScanTarget(Type.ITEM, BuiltInRegistries.ITEM.getKey(item));
    }

    /**
     * The target for an item stack's item. Scanning the stack also scans its parts; see
     * {@link io.pengudev.arcana.module.ScanAPI#getTargets}.
     */
    public static ScanTarget of(ItemStack stack) {
        return of(stack.getItem());
    }

    /** The target for a block: its item, if it has one, or else the block. */
    public static ScanTarget of(Block block) {
        Item item = block.asItem();
        return item != Items.AIR ? of(item) : new ScanTarget(Type.BLOCK, BuiltInRegistries.BLOCK.getKey(block));
    }

    /** The target for a block in the world; see {@link #of(Block)}. */
    public static ScanTarget of(BlockState state) {
        return of(state.getBlock());
    }

    /** The target for a potion type. */
    public static ScanTarget of(Potion potion) {
        return new ScanTarget(Type.POTION, BuiltInRegistries.POTION.getKey(potion));
    }

    /** The target for an enchantment, at any level. */
    public static ScanTarget of(Enchantment enchantment) {
        return new ScanTarget(Type.ENCHANTMENT, BuiltInRegistries.ENCHANTMENT.getKey(enchantment));
    }

    /** The target for a kind of entity. */
    public static ScanTarget of(EntityType<?> type) {
        return new ScanTarget(Type.ENTITY, BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }

    /** The target for one particular player. */
    public static ScanTarget ofPlayer(UUID player) {
        return new ScanTarget(Type.PLAYER,
                ResourceLocation.fromNamespaceAndPath(ResourceLocation.DEFAULT_NAMESPACE, player.toString()));
    }

    /**
     * The target for an entity in the world: the item, for a dropped item, the player, for a player,
     * or else its kind. Scanning a dropped item also scans its parts; see
     * {@link io.pengudev.arcana.module.ScanAPI#getTargets}.
     */
    public static ScanTarget of(Entity entity) {
        if (entity instanceof ItemEntity item) {
            return of(item.getItem());
        }
        return entity instanceof Player player ? ofPlayer(player.getUUID()) : of(entity.getType());
    }

    /**
     * The target for one particular aura node, by its {@linkplain io.pengudev.arcana.node.AuraNode#getId()
     * id}. Each node is scanned once.
     */
    public static ScanTarget ofNode(UUID node) {
        return new ScanTarget(Type.NODE, ResourceLocation.fromNamespaceAndPath("arcana", node.toString()));
    }

    /** Returns the node's id if this is a node target, or {@code null}. */
    public @Nullable UUID nodeId() {
        if (type != Type.NODE) {
            return null;
        }
        try {
            return UUID.fromString(id.getPath());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Returns the player this target is, or null if it isn't a {@link Type#PLAYER} target. */
    public @Nullable UUID playerId() {
        if (type != Type.PLAYER) {
            return null;
        }
        try {
            return UUID.fromString(id.getPath());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Reads a target from its string form, e.g. {@code item:minecraft:diamond}.
     *
     * @return the target, or null if the string isn't one
     */
    public static @Nullable ScanTarget parse(String string) {
        int colon = string.indexOf(':');
        if (colon < 0) {
            return null;
        }
        Type type = Type.byName(string.substring(0, colon));
        String rest = string.substring(colon + 1);
        if (type == Type.PLAYER || type == Type.NODE) {
            try {
                UUID uuid = UUID.fromString(rest);
                return type == Type.PLAYER ? ofPlayer(uuid) : ofNode(uuid);
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
        ResourceLocation id = ResourceLocation.tryParse(rest);
        return type != null && id != null ? new ScanTarget(type, id) : null;
    }

    /** Returns the target's string form, e.g. {@code item:minecraft:diamond} or {@code player:<uuid>}. */
    @Override
    public @NotNull String toString() {
        return type.serializedName() + ":" +
                (type == Type.PLAYER || type == Type.NODE ? id.getPath() : id.toString());
    }
}
