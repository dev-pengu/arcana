package io.pengudev.arcana.common.research.trigger;

import io.pengudev.arcana.ArcanaAPI;
import io.pengudev.arcana.Constants;
import io.pengudev.arcana.common.item.ScannerText;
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
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Function;

/**
 * Met once the player has scanned a particular item, block or kind of entity, or any one in a tag:
 *
 * <pre>{@code
 * {"type": "arcana:scan", "item": "minecraft:amethyst_shard"}
 * {"type": "arcana:scan", "block": "#minecraft:logs"}
 * {"type": "arcana:scan", "entity": "minecraft:zombie"}
 * }</pre>
 *
 * Exactly one of {@code "item"}, {@code "block"} and {@code "entity"} is given; a value starting
 * with {@code #} is a tag. A block is met by scanning it or its item, since scanning a block with an
 * item form scans the item. {@code "entity": "minecraft:player"} is met by scanning any player.
 *
 * @param kind what kind of thing to scan
 * @param id   the thing's id, or the tag's id if {@code tag} is set
 * @param tag  whether {@code id} is a tag
 */
public record ScanTrigger(ScanTarget.Type kind, ResourceLocation id, boolean tag) implements KnowledgeTrigger {

    public static final ResourceLocation TYPE = Constants.resource("scan");
    private static final List<ScanTarget.Type> FILE_KINDS = List.of(ScanTarget.Type.ITEM, ScanTarget.Type.BLOCK,
            ScanTarget.Type.ENTITY);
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
                throw new JsonParseException("A scan trigger takes only one of 'item', 'block' and 'entity'");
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
            throw new JsonParseException("A scan trigger needs one of 'item', 'block' or 'entity'");
        }
        return trigger;
    }

    @Override
    public ResourceLocation type() {
        return TYPE;
    }

    @Override
    public boolean isMet(Player player) {
        for (ScanTarget scanned : ArcanaAPI.get().scanning().getScans(player)) {
            if (matches(scanned)) {
                return true;
            }
        }
        return false;
    }

    public boolean matches(ScanTarget target) {
        return switch (kind) {
            case ITEM -> target.type() == ScanTarget.Type.ITEM && matchesItem(target.id());
            case BLOCK -> target.type() == ScanTarget.Type.BLOCK ? matchesBlock(target.id()) :
                    target.type() == ScanTarget.Type.ITEM && matchesBlock(blockOf(target.id()));
            case ENTITY -> target.type() == ScanTarget.Type.ENTITY ? matchesEntity(target.id()) :
                    target.type() == ScanTarget.Type.PLAYER && matchesEntity(PLAYER);
            case PLAYER -> false;
        };
    }

    private boolean matchesItem(ResourceLocation item) {
        if (!tag) {
            return id.equals(item);
        }
        return BuiltInRegistries.ITEM.getHolder(ResourceKey.create(Registries.ITEM, item))
                .map(holder -> holder.is(TagKey.create(Registries.ITEM, id))).orElse(false);
    }

    private boolean matchesBlock(@Nullable ResourceLocation block) {
        if (block == null) {
            return false;
        }
        if (!tag) {
            return id.equals(block);
        }
        return BuiltInRegistries.BLOCK.getHolder(ResourceKey.create(Registries.BLOCK, block))
                .map(holder -> holder.is(TagKey.create(Registries.BLOCK, id))).orElse(false);
    }

    private boolean matchesEntity(ResourceLocation entity) {
        if (!tag) {
            return id.equals(entity);
        }
        return BuiltInRegistries.ENTITY_TYPE
                .getHolder(ResourceKey.create(Registries.ENTITY_TYPE, entity))
                .map(holder -> holder.is(TagKey.create(Registries.ENTITY_TYPE, id))).orElse(false);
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
            case PLAYER -> null;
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
