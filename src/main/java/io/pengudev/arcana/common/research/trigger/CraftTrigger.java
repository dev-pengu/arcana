package io.pengudev.arcana.common.research.trigger;

import io.pengudev.arcana.Constants;
import io.pengudev.arcana.research.KnowledgeTrigger;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import org.jetbrains.annotations.Nullable;


/**
 * Met once the player has crafted a particular item, or any item in a tag:
 *
 * <pre>{@code
 * {"type": "arcana:craft", "item": "minecraft:crafting_table"}
 * {"type": "arcana:craft", "item": "#minecraft:planks"}
 * }</pre>
 *
 * Only crafting-grid crafts count (see {@link CraftProgress}), not smelting, smithing, stonecutting
 * or trading, and only ones made since Arcana started recording them.
 *
 * @param id  the item's id, or the tag's id if {@code tag} is set
 * @param tag whether {@code id} is a tag
 */
public record CraftTrigger(ResourceLocation id, boolean tag) implements KnowledgeTrigger {

    public static final ResourceLocation TYPE = Constants.resource("craft");

    public static CraftTrigger item(ItemLike item) {
        return new CraftTrigger(BuiltInRegistries.ITEM.getKey(item.asItem()), false);
    }

    public static CraftTrigger tag(ResourceLocation tag) {
        return new CraftTrigger(tag, true);
    }

    public static CraftTrigger read(ResourceLocation type, JsonObject json) {
        String value = GsonHelper.getAsString(json, "item");
        boolean tag = value.startsWith("#");
        ResourceLocation id = ResourceLocation.tryParse(tag ? value.substring(1) : value);
        if (id == null) {
            throw new JsonParseException("Invalid 'item': " + value);
        }
        return new CraftTrigger(id, tag);
    }

    @Override
    public ResourceLocation type() {
        return TYPE;
    }

    @Override
    public boolean isMet(Player player) {
        for (ResourceLocation item : CraftProgress.INSTANCE.crafted(player)) {
            if (matches(item)) {
                return true;
            }
        }
        return false;
    }

    public boolean matches(ResourceLocation item) {
        if (!tag) {
            return id.equals(item);
        }
        return BuiltInRegistries.ITEM.getHolder(ResourceKey.create(Registries.ITEM, item))
                .map(holder -> holder.is(TagKey.create(Registries.ITEM, id))).orElse(false);
    }

    @Override
    public @Nullable Component description() {
        Item item = null;
        if (!tag) {
            item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        } else {
            for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, id))) {
                item = holder.value();
                break;
            }
        }
        if (item == null) {
            return null;
        }
        return tag ? TriggerText.CRAFT_TAG.get(item.getDescription()) : TriggerText.CRAFT.get(item.getDescription());
    }

    @Override
    public JsonObject serialize() {
        JsonObject json = new JsonObject();
        json.addProperty("type", TYPE.toString());
        json.addProperty("item", (tag ? "#" : "") + id);
        return json;
    }
}
