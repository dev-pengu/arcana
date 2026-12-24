package io.pengudev.arcana.common.research.trigger;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.item.ScannerText;
import io.pengudev.arcana.common.registry.ArcanaBlocks;
import io.pengudev.arcana.research.KnowledgeTrigger;
import io.pengudev.arcana.research.ScanTarget;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * Met once the player has scanned a particular item, block, kind of entity, potion type or
 * enchantment, or any one in a tag:
 *
 * <pre>{@code
 * {"type": "arcana:scan", "item": "minecraft:amethyst_shard"}
 * {"type": "arcana:scan", "block": "#minecraft:logs"}
 * {"type": "arcana:scan", "entity": "minecraft:zombie"}
 * {"type": "arcana:scan", "potion": "minecraft:healing"}
 * {"type": "arcana:scan", "enchantment": "minecraft:mending"}
 * }</pre>
 *
 * Exactly one of {@code "item"}, {@code "block"}, {@code "entity"}, {@code "potion"} and
 * {@code "enchantment"} is given; a potion or enchantment is met by scanning any stack that carries
 * it; a value starting
 * with {@code #} is a tag. A block is met by scanning it or its item, since scanning a block with an
 * item form scans the item. {@code "entity": "minecraft:player"} is met by scanning any player, and
 * {@code "block": "arcana:aura_node"} by scanning any aura node.
 *
 * @param kind what kind of thing to scan
 * @param id   the thing's id, or the tag's id if {@code tag} is set
 * @param tag  whether {@code id} is a tag
 */
public record ScanTrigger(ScanTarget.Type kind, ResourceLocation id, boolean tag) implements KnowledgeTrigger {

    public static final ResourceLocation TYPE = Constants.resource("scan");
    private static final List<ScanTarget.Type> FILE_KINDS = List.of(ScanTarget.Type.ITEM, ScanTarget.Type.BLOCK,
            ScanTarget.Type.ENTITY, ScanTarget.Type.POTION, ScanTarget.Type.ENCHANTMENT);
    private static final ResourceLocation PLAYER = BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.PLAYER);

    public static ScanTrigger item(ItemLike item) {
        return new ScanTrigger(ScanTarget.Type.ITEM, BuiltInRegistries.ITEM.getKey(item.asItem()), false);
    }

    public static ScanTrigger block(Block block) {
        return new ScanTrigger(ScanTarget.Type.BLOCK, BuiltInRegistries.BLOCK.getKey(block), false);
    }

    public static ScanTrigger entity(EntityType<?> type) {
        return new ScanTrigger(ScanTarget.Type.ENTITY, BuiltInRegistries.ENTITY_TYPE.getKey(type), false);
    }

    public static ScanTrigger potion(Potion potion) {
        return new ScanTrigger(ScanTarget.Type.POTION, BuiltInRegistries.POTION.getKey(potion), false);
    }

    public static ScanTrigger enchantment(Enchantment enchantment) {
        return new ScanTrigger(ScanTarget.Type.ENCHANTMENT, BuiltInRegistries.ENCHANTMENT.getKey(enchantment), false);
    }

    public static ScanTrigger tag(ScanTarget.Type kind, ResourceLocation tag) {
        return new ScanTrigger(kind, tag, true);
    }

    public static ScanTrigger read(ResourceLocation type, JsonObject json) {
        ScanTrigger trigger = null;
        for (ScanTarget.Type kind : FILE_KINDS) {
            if (!json.has(kind.serializedName())) {
                continue;
            }
            if (trigger != null) {
                throw new JsonParseException(
                        "A scan trigger takes only one of 'item', 'block', 'entity', 'potion' and 'enchantment'");
            }
            String value = json.get(kind.serializedName()).getAsString();
            boolean tag = value.startsWith("#");
            ResourceLocation id = ResourceLocation.tryParse(tag ? value.substring(1) : value);
            if (id == null) {
                throw new JsonParseException("Invalid '%s': %s".formatted(kind.serializedName(), value));
            }
            trigger = new ScanTrigger(kind, id, tag);
        }
        if (trigger == null) {
            throw new JsonParseException(
                    "A scan trigger needs one of 'item', 'block', 'entity', 'potion' or 'enchantment'");
        }
        return trigger;
    }

    @Override
    public ResourceLocation type() {
        return TYPE;
    }

    @Override
    public boolean isMet(Player player) {
        Set<ScanTarget> scans = ArcanaAPI.get().scanning().getScans(player);
        if (scans.isEmpty()) {
            return false;
        }
        return switch (kind) {
            case ITEM -> {
                for (Item item : members(BuiltInRegistries.ITEM, Registries.ITEM)) {
                    if (scans.contains(ScanTarget.of(item))) {
                        yield true;
                    }
                }
                yield false;
            }
            case BLOCK -> {
                for (Block block : members(BuiltInRegistries.BLOCK, Registries.BLOCK)) {
                    if (scans.contains(new ScanTarget(ScanTarget.Type.BLOCK, BuiltInRegistries.BLOCK.getKey(block))) ||
                            block.asItem() != Items.AIR && scans.contains(ScanTarget.of(block.asItem())) ||
                            block == ArcanaBlocks.AURA_NODE.get() && scans.stream().anyMatch(
                                    scanned -> scanned.type() == ScanTarget.Type.NODE)) {
                        yield true;
                    }
                }
                yield false;
            }
            case ENTITY -> {
                for (EntityType<?> type : members(BuiltInRegistries.ENTITY_TYPE, Registries.ENTITY_TYPE)) {
                    ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
                    if (scans.contains(new ScanTarget(ScanTarget.Type.ENTITY, key)) ||
                            type == EntityType.PLAYER && scans.stream().anyMatch(
                                    scanned -> scanned.type() == ScanTarget.Type.PLAYER)) {
                        yield true;
                    }
                }
                yield false;
            }
            case POTION -> anyScanned(scans, BuiltInRegistries.POTION, Registries.POTION, ScanTarget::of);
            case ENCHANTMENT -> anyScanned(scans, BuiltInRegistries.ENCHANTMENT, Registries.ENCHANTMENT,
                    ScanTarget::of);
            case PLAYER, NODE -> false;
        };
    }

    private <T> boolean anyScanned(Set<ScanTarget> scans, Registry<T> registry,
                                   ResourceKey<? extends Registry<T>> key, Function<T, ScanTarget> target) {
        for (T thing : members(registry, key)) {
            if (scans.contains(target.apply(thing))) {
                return true;
            }
        }
        return false;
    }

    /** The thing this trigger names, or everything in its tag. */
    private <T> List<T> members(Registry<T> registry, ResourceKey<? extends Registry<T>> key) {
        if (!tag) {
            return registry.getOptional(id).map(List::of).orElse(List.of());
        }
        List<T> members = new ArrayList<>();
        for (Holder<T> holder : registry.getTagOrEmpty(TagKey.create(key, id))) {
            members.add(holder.value());
        }
        return members;
    }

    public boolean matches(ScanTarget target) {
        return matches(target, tagKey());
    }

    private @Nullable TagKey<?> tagKey() {
        if (!tag) {
            return null;
        }
        return switch (kind) {
            case ITEM -> TagKey.create(Registries.ITEM, id);
            case BLOCK -> TagKey.create(Registries.BLOCK, id);
            case ENTITY -> TagKey.create(Registries.ENTITY_TYPE, id);
            case POTION -> TagKey.create(Registries.POTION, id);
            case ENCHANTMENT -> TagKey.create(Registries.ENCHANTMENT, id);
            case PLAYER, NODE -> null;
        };
    }

    @SuppressWarnings("unchecked")
    private boolean matches(ScanTarget target, @Nullable TagKey<?> tagKey) {
        return switch (kind) {
            case ITEM -> target.type() == ScanTarget.Type.ITEM &&
                    matches(BuiltInRegistries.ITEM, target.id(), (TagKey<Item>) tagKey);
            case BLOCK -> switch (target.type()) {
                case BLOCK -> matches(BuiltInRegistries.BLOCK, target.id(), (TagKey<Block>) tagKey);
                case ITEM -> matches(BuiltInRegistries.BLOCK, blockOf(target.id()), (TagKey<Block>) tagKey);
                case NODE -> matches(BuiltInRegistries.BLOCK, ArcanaBlocks.AURA_NODE.getId(), (TagKey<Block>) tagKey);
                default -> false;
            };
            case ENTITY -> target.type() == ScanTarget.Type.ENTITY ?
                    matches(BuiltInRegistries.ENTITY_TYPE, target.id(), (TagKey<EntityType<?>>) tagKey) :
                    target.type() == ScanTarget.Type.PLAYER &&
                            matches(BuiltInRegistries.ENTITY_TYPE, PLAYER, (TagKey<EntityType<?>>) tagKey);
            case POTION -> target.type() == ScanTarget.Type.POTION &&
                    matches(BuiltInRegistries.POTION, target.id(), (TagKey<Potion>) tagKey);
            case ENCHANTMENT -> target.type() == ScanTarget.Type.ENCHANTMENT &&
                    matches(BuiltInRegistries.ENCHANTMENT, target.id(), (TagKey<Enchantment>) tagKey);
            case PLAYER, NODE -> false;
        };
    }

    private <T> boolean matches(Registry<T> registry, @Nullable ResourceLocation thing, @Nullable TagKey<T> tagKey) {
        if (thing == null) {
            return false;
        }
        if (tagKey == null) {
            return id.equals(thing);
        }
        return registry.getOptional(thing).map(value -> registry.wrapAsHolder(value).is(tagKey)).orElse(false);
    }

    private static @Nullable ResourceLocation blockOf(ResourceLocation itemId) {
        Item item = BuiltInRegistries.ITEM.get(itemId);
        return item instanceof BlockItem blockItem ? BuiltInRegistries.BLOCK.getKey(blockItem.getBlock()) : null;
    }

    @Override
    public @Nullable Component description() {
        Component name = switch (kind) {
            case ITEM -> name(BuiltInRegistries.ITEM, Registries.ITEM, item -> item.getDescription());
            case BLOCK -> name(BuiltInRegistries.BLOCK, Registries.BLOCK, Block::getName);
            case ENTITY -> name(BuiltInRegistries.ENTITY_TYPE, Registries.ENTITY_TYPE, EntityType::getDescription);
            case POTION -> name(BuiltInRegistries.POTION, Registries.POTION,
                    potion -> Component.translatable(potion.getName("item.minecraft.potion.effect.")));
            case ENCHANTMENT -> name(BuiltInRegistries.ENCHANTMENT, Registries.ENCHANTMENT,
                    enchantment -> Component.translatable(enchantment.getDescriptionId()));
            case PLAYER, NODE -> null;
        };
        if (name == null) {
            return null;
        }
        return tag ? ScannerText.TRIGGER_SCAN_TAG.get(name) : ScannerText.TRIGGER_SCAN.get(name);
    }

    private <T> @Nullable Component name(Registry<T> registry, ResourceKey<? extends Registry<T>> key,
                                         Function<T, Component> name) {
        if (!tag) {
            return registry.getOptional(id).map(name).orElse(null);
        }
        for (Holder<T> holder : registry.getTagOrEmpty(TagKey.create(key, id))) {
            return name.apply(holder.value());
        }
        return null;
    }

    @Override
    public JsonObject serialize() {
        JsonObject json = new JsonObject();
        json.addProperty("type", TYPE.toString());
        json.addProperty(kind.serializedName(), (tag ? "#" : "") + id);
        return json;
    }
}
